package ru.mcphere.sources;

import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import org.slf4j.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.catalog.CatalogImport;

@Component
@ConditionalOnProperty(name="mcphere.registry.enabled",havingValue="true")
public class RegistrySync {
    static final int PAGE_LIMIT = 2000;
    private record Checkpoint(Instant since, Instant started, String cursor) {}
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8))
            .followRedirects(HttpClient.Redirect.NEVER).build();
    private final Logger log = LoggerFactory.getLogger(RegistrySync.class);
    private final JdbcTemplate db;
    private final TransactionTemplate tx;
    private final CatalogImport catalog;
    private final ObjectMapper json;
    private final Clock clock;
    public RegistrySync(JdbcTemplate db, TransactionTemplate tx, CatalogImport catalog, ObjectMapper json, Clock clock) {
        this.db=db; this.tx=tx; this.catalog=catalog; this.json=json; this.clock=clock;
    }

    @Scheduled(initialDelay=15000, fixedDelay=3600000)
    public void sync() {
        syncPages(PAGE_LIMIT);
    }

    void syncPages(int limit) {
        if (limit < 1 || limit > PAGE_LIMIT) throw new IllegalArgumentException("Invalid page limit");
        try {
            for (int page=0; page<limit; page++) {
                var before = state(false);
                var start = before.started() == null ? clock.instant() : before.started();
                var result = read(RegistryPage.uri(before.since(), before.cursor()));
                var more = tx.execute(status -> {
                    if (!before.equals(state(true))) return null;
                    if (result.next()!=null) {
                        if (result.next().equals(before.cursor()) || Boolean.TRUE.equals(db.queryForObject(
                                "SELECT EXISTS(SELECT 1 FROM registry_seen_cursor WHERE page_cursor=?)",
                                Boolean.class, result.next()))) {
                            log.warn("REGISTRY_CURSOR_CYCLE");
                            return null;
                        }
                        db.update("INSERT INTO registry_seen_cursor(page_cursor) VALUES (?)", result.next());
                    }
                    for (var marker : result.quarantined()) {
                        db.update("""
                                INSERT INTO registry_quarantine(name, version, updated_at) VALUES (?, ?, ?)
                                ON CONFLICT(name, version) DO UPDATE SET updated_at = excluded.updated_at
                                WHERE excluded.updated_at > registry_quarantine.updated_at
                                """, marker.key().name(), marker.key().version(),
                                Timestamp.from(marker.updatedAt().truncatedTo(java.time.temporal.ChronoUnit.MICROS)));
                    }
                    catalog.apply(result.releases());
                    if (result.next()==null) {
                        db.update("DELETE FROM registry_seen_cursor");
                        db.update("""
                            UPDATE registry_checkpoint SET completed_since=?,started_at=NULL,
                                page_cursor=NULL,last_success=current_timestamp WHERE singleton
                            """, Timestamp.from(start));
                        return false;
                    }
                    db.update("UPDATE registry_checkpoint SET started_at=?,page_cursor=? WHERE singleton",
                            Timestamp.from(start), result.next());
                    return true;
                });
                if (more == null) return;
                if (!result.quarantined().isEmpty()) {
                    log.warn("REGISTRY_UNSUPPORTED_SCHEMA count={}", result.quarantined().size());
                }
                if (!more) return;
                Thread.sleep(250);
            }
            log.warn("REGISTRY_PAGE_LIMIT_REACHED");
        } catch (InterruptedException stopped) {
            Thread.currentThread().interrupt();
        } catch (Exception failed) {
            log.warn("REGISTRY_PAGE_NOT_APPLIED cause={}", failed.getClass().getSimpleName());
        }
    }

    private Checkpoint state(boolean lock) {
        return db.queryForObject("SELECT * FROM registry_checkpoint WHERE singleton" + (lock?" FOR UPDATE":""),
                (rs,n) -> new Checkpoint(instant(rs.getTimestamp("completed_since")),
                        instant(rs.getTimestamp("started_at")), rs.getString("page_cursor")));
    }
    private static Instant instant(Timestamp value) { return value == null ? null : value.toInstant(); }

    RegistryPage read(URI url) throws IOException, InterruptedException {
        return RegistryPage.forSync(readBody(url));
    }

    Map<?,?> readBody(URI url) throws IOException, InterruptedException {
        var request = HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(30)).header("Accept","application/json")
                .header("Accept-Encoding","gzip").header("User-Agent","MCPHere/0.6.0").GET().build();
        var response = http.send(request,HttpResponse.BodyHandlers.ofInputStream());
        try (var stream=response.body()) {
            if (response.statusCode()!=200) {
                log.warn("REGISTRY_HTTP_STATUS status={}",response.statusCode());
                throw new IOException("Registry unavailable");
            }
            boolean zipped = "gzip".equalsIgnoreCase(response.headers().firstValue("Content-Encoding").orElse(""));
            try (var in=zipped ? new GZIPInputStream(stream) : stream) {
                byte[] bytes = in.readNBytes(8_000_001);
                if (bytes.length > 8_000_000) throw new IOException("Page too large");
                return json.readValue(bytes,Map.class);
            }
        }
    }
}
