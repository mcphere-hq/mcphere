package ru.mcphere.sources;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.CatalogImport;
import ru.mcphere.catalog.CatalogStore;
import ru.mcphere.catalog.internal.PostgresCatalog;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
class RegistrySyncIT {
    @Container final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");
    private final Queue<String> pages = new ConcurrentLinkedQueue<>();
    private final Queue<String> requests = new ConcurrentLinkedQueue<>();
    private final ObjectMapper json = new ObjectMapper();
    private Clock clock = Clock.fixed(Instant.parse("2026-12-20T12:00:00Z"), ZoneOffset.UTC);
    private HttpServer server;
    private JdbcTemplate db;

    @BeforeEach void start() throws IOException {
        var ds = new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
        db = new JdbcTemplate(ds);
        server = HttpServer.create(new InetSocketAddress("127.0.0.1",0),0);
        server.createContext("/v0.1/servers", exchange -> {
            try (exchange) {
                requests.add(exchange.getRequestURI().getRawQuery());
                String page = pages.poll();
                if (page == null) {
                    exchange.sendResponseHeaders(429,-1);
                    return;
                }
                var bytes = page.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(200,bytes.length);
                exchange.getResponseBody().write(bytes);
            }
        });
        server.start();
    }

    @AfterEach void stop() { server.stop(0); }

    private RegistrySync worker(CatalogImport writer) {
        return worker(db, writer);
    }

    private RegistrySync worker(JdbcTemplate database, CatalogImport writer) {
        var tx = new TransactionTemplate(new DataSourceTransactionManager(database.getDataSource()));
        return new RegistrySync(database, tx, writer, json, clock) {
            @Override RegistryPage read(URI url) throws IOException, InterruptedException {
                return super.read(URI.create("http://127.0.0.1:" + server.getAddress().getPort()
                        + url.getRawPath() + "?" + url.getRawQuery()));
            }
        };
    }

    private int count(String table) {
        return db.queryForObject("SELECT count(*) FROM " + table, Integer.class);
    }

    private String position() {
        return db.queryForObject("SELECT page_cursor FROM registry_checkpoint",String.class);
    }

    @Test void upgradesInterruptedImportWithoutLosingPosition() throws IOException {
        var ds = db.getDataSource();
        Flyway.configure().dataSource(ds).target("1").load().migrate();
        db.update("UPDATE registry_checkpoint SET started_at=now(),page_cursor='old'");
        assertEquals(1, Flyway.configure().dataSource(ds).target("2").load().migrate().migrationsExecuted);
        assertEquals("old", position());
        assertEquals(1, Flyway.configure().dataSource(ds).target("3").load().migrate().migrationsExecuted);
        var batch = RegistryPage.parse(json.readValue(RegistryPageTest.fixture(), Map.class)).releases();
        new TransactionTemplate(new DataSourceTransactionManager(ds)).executeWithoutResult(
                tx -> new PostgresCatalog(db, json).apply(batch));
        assertEquals(2, count("visible_profile"));
        var flyway = Flyway.configure().dataSource(ds).load();
        assertEquals(1,flyway.migrate().migrationsExecuted);
        assertEquals(0, count("evidence_review"));
        assertEquals(0, count("review_event"));
        assertEquals(2, count("visible_profile"));
        assertEquals(0, count("registry_quarantine"));
        flyway.validate();
        assertEquals(0,flyway.migrate().migrationsExecuted);
        assertEquals("old",position());
        assertEquals("old",db.queryForObject("SELECT page_cursor FROM registry_seen_cursor",String.class));
    }

    @Test void resumesAfterRateLimitAndRejectsCyclesAcrossWorkers() throws IOException {
        Flyway.configure().dataSource(db.getDataSource()).load().migrate();
        var writer = new PostgresCatalog(db,json);
        String first = RegistryPageTest.fixture();
        String second = first.replace("documents","notes").replace("a/b+=&","second");
        pages.add(first);
        worker(writer).sync();
        assertEquals("limit=100",requests.remove());
        assertEquals("limit=100&cursor=a%2Fb%2B%3D%26",requests.remove());
        assertEquals(2,count("visible_profile"));
        assertEquals("a/b+=&",position());
        assertNull(db.queryForObject("SELECT completed_since FROM registry_checkpoint",Instant.class));

        var started = clock.instant();
        clock = Clock.offset(clock,Duration.ofHours(1));
        pages.add(second.replace("active","invalid"));
        worker(writer).sync();
        assertEquals("a/b+=&",position());
        pages.add(second);
        worker(batch -> {
            writer.apply(batch);
            throw new IllegalStateException("Simulated failure after catalog writes");
        }).sync();
        assertEquals(2,count("visible_profile"));
        assertEquals(3,count("catalog_event"));
        assertEquals(1,count("registry_seen_cursor"));
        assertEquals("a/b+=&",position());

        pages.add(second);
        worker(writer).sync();
        assertEquals("second",position());
        assertEquals(4,count("visible_profile"));
        pages.add(first.replace("documents","cycle"));
        worker(writer).sync();
        assertEquals("second",position());
        assertEquals(4,count("visible_profile"));
        assertNull(db.queryForObject("SELECT completed_since FROM registry_checkpoint",Instant.class));

        String last = first.replace("a/b+=&","");
        pages.add(last.replace("active","deprecated"));
        worker(writer).sync();
        assertNull(position());
        assertEquals(0,count("registry_seen_cursor"));
        assertEquals(started,db.queryForObject("SELECT completed_since FROM registry_checkpoint",
                java.sql.Timestamp.class).toInstant());
        assertEquals(6,count("catalog_event"));
        assertEquals(4,count("visible_profile WHERE status='ACTIVE'"));

        requests.clear();
        pages.add(last.replace("active","deleted"));
        worker(writer).sync();
        assertEquals("limit=100&updated_since=2026-12-20T11%3A55%3A00Z",requests.remove());
        assertEquals(2,count("visible_profile"));
        pages.add(first);
        pages.add(last);
        worker(writer).sync();
        assertNull(position());
        assertEquals(2,count("visible_profile"));
        assertEquals(4,count("profile_owner"));
        assertEquals(7,count("catalog_event"));
    }

    @Test void resumesAtNextPageAfterReachingThePerRunLimit() throws IOException {
        Flyway.configure().dataSource(db.getDataSource()).load().migrate();
        var writer = new PostgresCatalog(db, json);
        String first = RegistryPageTest.fixture();
        pages.add(first);
        pages.add(first.replace("a/b+=&", "").replace("documents", "notes"));
        var started = clock.instant();
        worker(writer).syncPages(1);
        assertEquals(List.of("limit=100"), List.copyOf(requests));
        assertEquals("a/b+=&", position());
        assertNull(db.queryForObject("SELECT completed_since FROM registry_checkpoint", Instant.class));
        assertEquals(1, count("registry_seen_cursor"));
        clock = Clock.offset(clock, Duration.ofHours(1));
        worker(writer).syncPages(1);
        assertEquals(List.of("limit=100", "limit=100&cursor=a%2Fb%2B%3D%26"), List.copyOf(requests));
        var after = snapshot(db);
        assertEquals(started, after.watermark());
        assertEquals(4, after.visible().size());
        assertEquals(6, after.events().size());
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void quarantinesAtomicallyAndResumesWithoutLoggingPageData(CapturedOutput output) throws IOException {
        Flyway.configure().dataSource(db.getDataSource()).load().migrate();
        var writer = new PostgresCatalog(db, json);
        String first = RegistryPageTest.fixture();
        String last = first.replace("a/b+=&", "");
        String unknown = first.replace("2025-12-11", "PRIVATE_SCHEMA")
                .replace("Sample catalog entry", "PRIVATE_DESCRIPTION")
                .replace("a/b+=&", "PRIVATE_CURSOR");
        var bad = json.readTree(unknown).get("servers").get(0);
        var good = json.readTree(last.replace("1.0.0", "2.0.0")).get("servers").get(0);
        String mixed = json.writeValueAsString(Map.of("servers", List.of(bad, good, bad),
                "metadata", Map.of("count", 3, "nextCursor", "PRIVATE_CURSOR")));
        pages.add(first);
        pages.add(mixed);
        worker(writer).syncPages(1);
        worker(batch -> {
            writer.apply(batch);
            throw new IllegalStateException("before commit");
        }).sync();
        assertEquals("a/b+=&", position());
        assertEquals(0, count("registry_quarantine"));
        assertEquals(1, count("catalog_release"));
        assertEquals(2, count("visible_profile"));
        pages.add(mixed);
        worker(writer).syncPages(1);
        assertEquals("PRIVATE_CURSOR", position());
        assertEquals(1, count("registry_quarantine"));
        assertEquals(2, count("visible_profile WHERE version='2.0.0'"));
        assertEquals(6, count("catalog_event"));
        var release = RegistryPage.parse(json.readValue(first, Map.class)).releases().getFirst();
        writer.visit(new CatalogStore.Selection(Set.of(release.source()), null,
                release.profiles().stream().map(p -> p.id()).toList(), List.of()),
                row -> fail("Quarantined profile visible"));
        assertNull(db.queryForObject("SELECT completed_since FROM registry_checkpoint", Instant.class));
        pages.add(last);
        worker(writer).sync();
        assertEquals("limit=100&cursor=PRIVATE_CURSOR", List.copyOf(requests).getLast());
        assertEquals(2, snapshot(db).visible().size());
        assertTrue(output.getAll().contains("REGISTRY_UNSUPPORTED_SCHEMA count=2"));
        assertFalse(output.getAll().contains("PRIVATE_"));
    }

    @Test void onlyNewerSupportedDataRestoresVisibilityAndWithdrawalIsFinal() throws IOException {
        Flyway.configure().dataSource(db.getDataSource()).load().migrate();
        var writer = new PostgresCatalog(db, json);
        String valid = RegistryPageTest.fixture().replace("a/b+=&", "");
        String unknown = valid.replace("2025-12-11", "2099-01-01");
        String newer = valid.replace("10:00:00", "12:00:00");
        pages.add(valid);
        pages.add(unknown.replace("10:00:00", "11:00:00").replace("active", "deprecated"));
        pages.add(unknown.replace("10:00:00", "09:00:00"));
        for (int i = 0; i < 3; i++) worker(writer).sync();
        assertEquals(0, snapshot(db).visible().size());
        assertEquals(3, count("catalog_event"));
        pages.add(newer);
        pages.add(unknown);
        worker(writer).sync();
        worker(writer).sync();
        assertEquals(2, snapshot(db).visible().size());
        pages.add(unknown.replace("active", "deleted").replace("10:00:00", "12:00:00")
                .replace("remotes", "ignored"));
        pages.add(newer.replace("12:00:00", "13:00:00"));
        worker(writer).sync();
        worker(writer).sync();
        assertEquals(0, snapshot(db).visible().size());
        assertEquals(1, count("catalog_release WHERE status='DELETED'"));
        assertEquals(7, count("catalog_event"));
    }

    private record Snapshot(List<Map<String,Object>> releases, List<Map<String,Object>> visible,
                            List<Map<String,Object>> events, Instant watermark) {}

    private Snapshot snapshot(JdbcTemplate source) {
        assertTrue(source.queryForObject("""
                SELECT started_at IS NULL AND page_cursor IS NULL AND last_success IS NOT NULL
                AND NOT EXISTS (SELECT 1 FROM registry_seen_cursor) FROM registry_checkpoint
                """, Boolean.class));
        return new Snapshot(
                source.queryForList("SELECT * FROM catalog_release ORDER BY server_id, version"),
                source.queryForList("SELECT * FROM visible_profile ORDER BY profile_id"),
                source.queryForList("""
                        SELECT event_type, server_id, version, profile_id
                        FROM catalog_event ORDER BY sequence_id
                        """),
                source.queryForObject("SELECT completed_since FROM registry_checkpoint",
                        java.sql.Timestamp.class).toInstant());
    }

    @Test void resumedScanMatchesContinuousScanIncludingReplayAndWithdrawal() throws IOException {
        Flyway.configure().dataSource(db.getDataSource()).load().migrate();
        var writer = new PostgresCatalog(db, json);
        String first = RegistryPageTest.fixture();
        String second = first.replace("documents", "notes").replace("a/b+=&", "next");
        String last = first.replace("a/b+=&", "");
        String deleted = last.replace("active", "deleted");
        var sequence = List.of(first, second, last);
        Snapshot continuous;
        Snapshot incremental;
        try (var reference = new PostgreSQLContainer("postgres:17-alpine")) {
            reference.start();
            var ds = new DriverManagerDataSource(reference.getJdbcUrl(), reference.getUsername(), reference.getPassword());
            Flyway.configure().dataSource(ds).load().migrate();
            var other = new JdbcTemplate(ds);
            var baseline = worker(other, new PostgresCatalog(other, json));
            pages.addAll(sequence);
            baseline.sync();
            continuous = snapshot(other);
            var initial = clock;
            clock = Clock.offset(initial, Duration.ofMinutes(2));
            var delta = worker(other, new PostgresCatalog(other, json));
            pages.add(deleted);
            delta.sync();
            pages.add(last);
            delta.sync();
            clock = initial;
            incremental = snapshot(other);
        }
        assertEquals(4, continuous.visible().size());
        assertEquals(6, continuous.events().size());
        assertEquals(2, incremental.visible().size());
        assertEquals(7, incremental.events().size());

        requests.clear();
        pages.add(first);
        worker(writer).sync(); // HTTP 429 on the second request, after the first commit.
        assertEquals("a/b+=&", position());
        clock = Clock.offset(clock, Duration.ofMinutes(1));
        pages.add(second);
        worker(batch -> {
            writer.apply(batch);
            throw new IllegalStateException("before commit");
        }).sync();
        assertEquals("a/b+=&", position());
        assertEquals(3, count("catalog_event"));
        assertNull(db.queryForObject("SELECT completed_since FROM registry_checkpoint", Instant.class));
        pages.add(second);
        pages.add(last);
        worker(writer).sync();
        assertEquals(continuous, snapshot(db));
        assertEquals(List.of("limit=100", "limit=100&cursor=a%2Fb%2B%3D%26",
                "limit=100&cursor=a%2Fb%2B%3D%26", "limit=100&cursor=a%2Fb%2B%3D%26",
                "limit=100&cursor=next"), List.copyOf(requests));

        clock = Clock.offset(clock, Duration.ofMinutes(1));
        pages.add(deleted);
        worker(writer).sync();
        pages.add(last);
        worker(writer).sync();
        assertEquals(incremental, snapshot(db));
        var withdrawn = RegistryPage.parse(json.readValue(last, Map.class)).releases().getFirst();
        var ids = withdrawn.profiles().stream().map(p -> p.id()).toList();
        writer.visit(new CatalogStore.Selection(Set.of(withdrawn.source()),
                null, ids, List.of()), row -> fail("Withdrawn profile returned by direct lookup"));
    }

}
