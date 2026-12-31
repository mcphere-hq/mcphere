package ru.mcphere.sources;

import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.*;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.CatalogImport;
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
    private TransactionTemplate tx;

    @BeforeEach void start() throws IOException {
        var ds = new DriverManagerDataSource(pg.getJdbcUrl(), pg.getUsername(), pg.getPassword());
        db = new JdbcTemplate(ds);
        tx = new TransactionTemplate(new DataSourceTransactionManager(ds));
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
        return new RegistrySync(db,tx,writer,json,clock) {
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

    @Test void upgradesInterruptedImportWithoutLosingPosition() {
        var ds = db.getDataSource();
        Flyway.configure().dataSource(ds).target("1").load().migrate();
        db.update("UPDATE registry_checkpoint SET started_at=now(),page_cursor='old'");
        assertEquals(1, Flyway.configure().dataSource(ds).target("2").load().migrate().migrationsExecuted);
        assertEquals("old", position());
        var flyway = Flyway.configure().dataSource(ds).load();
        assertEquals(1,flyway.migrate().migrationsExecuted);
        assertEquals(0, count("evidence_review"));
        assertEquals(0, count("review_event"));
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
        pages.add(second.replace("2025-12-11","2099-01-01"));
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
}
