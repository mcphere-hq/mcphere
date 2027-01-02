package ru.mcphere.sources;

import com.zaxxer.hikari.HikariDataSource;
import java.io.IOException;
import java.net.URI;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.Release;
import ru.mcphere.catalog.internal.PostgresCatalog;
import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.*;

/** Explicit Failsafe method selection only. Never connect to the application database. */
@EnabledIfSystemProperty(named = "mcphere.scan.live", matches = "true")
class RegistryScanExperiment {
    private final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");
    private final HikariDataSource pool = new HikariDataSource();
    private final ObjectMapper json = new ObjectMapper();
    private final Clock clock = Clock.systemUTC();
    private JdbcTemplate db;
    private TransactionTemplate tx;
    private PostgresCatalog writer;
    private int pages;
    private int rows;
    private int changes;
    private int unsupported;
    private int invalid;
    private long start;

    @BeforeEach void open() {
        pg.start();
        pool.setJdbcUrl(pg.getJdbcUrl());
        pool.setUsername(pg.getUsername());
        pool.setPassword(pg.getPassword());
        pool.setMaximumPoolSize(2);
        Flyway.configure().dataSource(pool).load().migrate();
        db = new JdbcTemplate(pool);
        tx = new TransactionTemplate(new DataSourceTransactionManager(pool));
        writer = new PostgresCatalog(db, json);
        start = System.nanoTime();
    }

    @AfterEach void close() {
        try {
            pool.close();
        } finally {
            pg.stop();
        }
    }

    private int measure(List<Release> batch) {
        int changed = writer.apply(batch);
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override public void afterCommit() {
                changes += changed;
                rows += batch.size();
                if (++pages % 100 == 0) {
                    System.out.printf("Registry progress pages=%d accepted=%d%n", pages, rows);
                }
            }
        });
        return changed;
    }

    private Map<String,Object> report(String mode) {
        var result = db.queryForMap("""
                SELECT completed_since, page_cursor IS NOT NULL AS pending,
                  (SELECT count(*) FROM registry_seen_cursor) AS remaining_cursors,
                  (SELECT count(*) FROM catalog_server) AS servers,
                  (SELECT count(*) FROM catalog_release) AS versions,
                  (SELECT count(*) FROM visible_profile) AS profiles,
                  (SELECT count(*) FROM registry_quarantine) AS markers,
                  (SELECT count(*) FROM catalog_event) AS events
                FROM registry_checkpoint WHERE singleton
                """);
        System.out.printf("Registry %s elapsedMs=%d pages=%d accepted=%d changed=%d %s%n",
                mode, (System.nanoTime() - start) / 1_000_000, pages, rows, changes, result);
        return result;
    }

    @Test void resumeAcrossQuarantine() {
        new RegistrySync(db, tx, this::measure, json, clock).syncPages(110);
        assertEquals(110, pages);
        var checkpoint = db.queryForMap("SELECT started_at, page_cursor FROM registry_checkpoint");
        assertNotNull(checkpoint.get("page_cursor"));
        new RegistrySync(db, tx, this::measure, json, clock).syncPages(10);
        var result = report("bounded");
        assertEquals(120, pages);
        assertEquals(true, result.get("pending"));
        assertNull(result.get("completed_since"));
        assertEquals(120L, result.get("remaining_cursors"));
        assertEquals(checkpoint.get("started_at"), db.queryForMap(
                "SELECT started_at FROM registry_checkpoint").get("started_at"));
        assertEquals(0, db.queryForObject("""
                SELECT count(*) FROM visible_profile v JOIN registry_quarantine q USING(name, version)
                WHERE v.source='REGISTRY' AND q.updated_at >= v.updated_at
                """, Integer.class));
    }

    @Test void measureFullScan() throws InterruptedException {
        Instant full = scan("full", null);
        assertTrue(rows > 0);
        pages = rows = changes = unsupported = 0;
        start = System.nanoTime();
        assertTrue(scan("incremental", full).isAfter(full));
    }

    private Instant scan(String mode, Instant since) throws InterruptedException {
        int retries = 0;
        Instant started = null;
        System.out.printf("Registry %s start=%s%n", mode, clock.instant());
        while (pages < 100_000) {
            var cursor = db.queryForObject("SELECT page_cursor FROM registry_checkpoint", String.class);
            var expected = RegistryPage.uri(since, cursor);
            int before = pages;
            int budget = before == 0 ? 3 : RegistrySync.PAGE_LIMIT;
            var worker = new RegistrySync(db, tx, this::measure, json, clock) {
                boolean unavailable;
                boolean first = true;

                @Override RegistryPage read(URI url) throws IOException, InterruptedException {
                    if (first) {
                        assertTrue(expected.equals(url), "Unexpected Registry resume request");
                        first = false;
                    }
                    try {
                        var page = super.read(url);
                        unsupported += page.quarantined().size();
                        return page;
                    } catch (IOException e) {
                        unavailable = true;
                        throw e;
                    }
                }
            };
            worker.syncPages(budget);
            var result = report(mode);
            System.out.printf("Registry unsupported=%d retries=%d%n", unsupported, retries);
            Timestamp completed = (Timestamp) result.get("completed_since");
            Timestamp active = db.queryForObject("SELECT started_at FROM registry_checkpoint", Timestamp.class);
            if (completed != null && !completed.toInstant().equals(since)) {
                assertTrue(pages > before);
                assertNull(active);
                assertEquals(false, result.get("pending"));
                assertEquals(0L, result.get("remaining_cursors"));
                if (started != null) assertEquals(started, completed.toInstant());
                assertEquals(0, db.queryForObject("""
                        SELECT count(*) FROM visible_profile v JOIN registry_quarantine q USING(name, version)
                        WHERE v.source='REGISTRY' AND q.updated_at >= v.updated_at
                        """, Integer.class));
                return completed.toInstant();
            }
            assertEquals(since, completed == null ? null : completed.toInstant());
            if (pages > 0) {
                assertNotNull(active);
                if (started == null) started = active.toInstant();
                assertEquals(started, active.toInstant());
                assertEquals(true, result.get("pending"));
                assertEquals((long) pages, result.get("remaining_cursors"));
            }
            if (worker.unavailable && retries < 3) {
                Thread.sleep(60_000L << retries++);
            } else {
                assertEquals(budget, pages - before, "Incomplete Registry window");
            }
        }
        throw new AssertionError("Registry experiment safety limit reached");
    }

    /** Diagnostic counts only. No checkpoint and no public serving of partially accepted pages. */
    @Test void inventoryCompatibility() throws IOException, InterruptedException {
        var reader = new RegistrySync(db, tx, writer, json, clock);
        var seen = new HashSet<String>();
        String cursor = null;
        do {
            if (pages >= RegistrySync.PAGE_LIMIT) {
                inventoryReport("partial inventory");
                fail("Incomplete inventory at page limit");
            }
            var body = reader.readBody(RegistryPage.uri(null, cursor));
            var metadata = body.get("metadata");
            var items = (List<?>) body.get("servers");
            assertTrue(items.size() <= 100);
            cursor = RegistryPage.parse(Map.of("metadata", metadata, "servers", List.of())).next();
            assertTrue(cursor == null || seen.add(cursor), "Repeated cursor");
            var accepted = new ArrayList<Release>();
            for (var item : items) {
                try {
                    accepted.addAll(RegistryPage.parse(Map.of("metadata", Map.of(), "servers", List.of(item))).releases());
                } catch (RegistryPage.UnsupportedRegistrySchema e) {
                    unsupported++;
                } catch (IllegalArgumentException e) {
                    invalid++;
                }
            }
            tx.executeWithoutResult(status -> measure(accepted));
            if (cursor != null) Thread.sleep(250);
        } while (cursor != null);
        inventoryReport("complete inventory");
    }

    private void inventoryReport(String mode) {
        var result = report(mode);
        System.out.printf("Rejected unsupported=%d invalid=%d%n", unsupported, invalid);
        assertNull(result.get("completed_since"));
        assertEquals(false, result.get("pending"));
    }
}
