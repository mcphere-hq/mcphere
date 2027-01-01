package ru.mcphere;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.catalog.CatalogImport;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Release;
import ru.mcphere.compatibility.Verification;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.when;

@Testcontainers
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties={"mcphere.samples=false","mcphere.public-only=true","mcphere.registry.enabled=false",
                "mcphere.environment=lab","mcphere.verification-file="})
class ReviewIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");
    private static final String READER = "1".repeat(64);
    private static final String EDITOR = "2".repeat(64);
    private static final String OPERATOR = "3".repeat(64);

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry r) throws Exception {
        r.add("spring.datasource.url", pg::getJdbcUrl);
        r.add("spring.datasource.username", pg::getUsername);
        r.add("spring.datasource.password", pg::getPassword);
        String accounts = "pat:READER:" + hash(READER) + ",sam:EDITOR:" + hash(EDITOR)
                + ",kim:OPERATOR:" + hash(OPERATOR);
        r.add("mcphere.review-accounts", () -> accounts);
    }

    private static String hash(String token) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(token.getBytes(StandardCharsets.US_ASCII)));
    }

    @MockitoBean Clock clock;

    @BeforeEach
    void useUtc() {
        when(clock.getZone()).thenReturn(ZoneOffset.UTC);
        when(clock.instant()).thenReturn(Instant.now());
    }

    @Autowired ru.mcphere.mcp.CatalogTools tools;
    @Autowired CatalogImport writer;
    @Autowired JdbcTemplate db;
    @Autowired ObjectMapper json;
    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newHttpClient();

    private String request(String token, String path, Object body, int expected) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/api/v1/" + path));
        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }
        if (body != null) {
            builder.header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body)));
        }
        var result = http.send(builder.build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(expected, result.statusCode(), path + " " + result.body());
        return result.body();
    }

    private Verification fixture(String id, int days) {
        return fixture(id, days, Profile.Evidence.TESTED);
    }

    private Verification fixture(String id, int days, Profile.Evidence evidence) {
        var date = LocalDate.now(ZoneOffset.UTC).minusDays(2);
        var tested = new Profile(id, "docs", "search", "docs", Profile.Transport.STDIO, "docs",
                Profile.Auth.NONE, "codex", "1", Map.of("find", Profile.Action.READ), List.of("docs.read"),
                evidence, "https://example.invalid", date, date.plusDays(days));
        boolean local = id.startsWith("L-");
        var raw = local ? tested : new Profile(id, "docs", "search", "docs", Profile.Transport.STDIO, "docs",
                Profile.Auth.UNKNOWN, "unknown", "unknown", Map.of(), List.of(),
                Profile.Evidence.UNKNOWN, "https://example.invalid", date, null);
        var release = new Release(local ? Release.Source.LOCAL : Release.Source.REGISTRY, id, "1",
                date.atStartOfDay().toInstant(ZoneOffset.UTC), Release.Status.ACTIVE, List.of(raw));
        writer.apply(List.of(release));
        return new Verification("lab", release, tested);
    }

    private String submit(String token, Verification v) throws Exception {
        var body = Map.of("candidate", v, "reason", "observed", "actor", "forged", "role", "OPERATOR");
        String response = request(token, "profiles/" + v.tested().id() + "/reviews", body, 201);
        return "reviews/" + UUID.fromString(json.readTree(response).get("id").asString());
    }

    private int matches(String id) throws Exception {
        var body = request(null, "servers?profileId=" + id + "&verified=true&access=read-only", null, 200);
        return json.readTree(body).get("total").asInt();
    }

    @Test
    void onlyAnActiveMismatchIndicatesFailure() throws Exception {
        var candidate = fixture("R-mismatch", 5, Profile.Evidence.MISMATCH);
        var server = candidate.revision().serverId().toString();
        var path = submit(EDITOR, candidate);
        var reason = Map.of("reason", "observed a mismatch");
        assertStatus(server, "NOT_VERIFIED");
        request(OPERATOR, path + "/approve", reason, 204);
        assertStatus(server, "VERIFICATION_FAILED");
        var filtered = request(null, "servers?profileId=R-mismatch&access=read-only", null, 200);
        assertEquals(0, json.readTree(filtered).get("total").asInt());
        request(OPERATOR, path + "/revoke", reason, 204);
        assertStatus(server, "NOT_VERIFIED");
    }

    private void assertStatus(String server, String expected) throws Exception {
        var rest = json.readTree(request(null, "servers/" + server, null, 200)).get("profiles").get(0);
        assertEquals(expected, rest.get("verificationStatus").asString());
        assertFalse(rest.get("verified").asBoolean());
        var mcp = tools.server(server).profiles().getFirst();
        assertEquals(expected, mcp.verificationStatus().name());
        assertFalse(mcp.verified());
    }

    @Test
    void reviewLifecycle() throws Exception {
        var v = fixture("R-lifecycle", 5);
        var path = submit(EDITOR, v);
        var reason = Map.of("reason", "independent check");
        assertEquals(0, matches(v.tested().id()));
        request(EDITOR, path, null, 403);
        request(READER, path + "/approve", reason, 403);
        request(EDITOR, path + "/approve", reason, 403);
        request(OPERATOR, path + "/approve", Map.of("reason", " "), 400);
        assertEquals(0, matches(v.tested().id()));
        request(OPERATOR, path + "/approve", reason, 204);
        assertEquals(1, matches(v.tested().id()));
        request(OPERATOR, path + "/approve", reason, 409);
        request(OPERATOR, submit(OPERATOR, v) + "/approve", reason, 409);
        request(EDITOR, path + "/revoke", reason, 403);
        request(OPERATOR, path + "/revoke", reason, 204);
        assertEquals(0, matches(v.tested().id()));
        var details = request(OPERATOR, path, null, 200);
        assertFalse(details.contains("forged"));
        var events = json.readTree(details).get("events");
        assertEquals(3, events.size());
        assertEquals("sam", events.get(0).get("actor").asString());
        assertEquals("kim", events.get(1).get("actor").asString());
        assertEquals("independent check", events.get(1).get("reason").asString());
        assertEquals("REVOKE", events.get(2).get("action").asString());
        Instant.parse(events.get(2).get("occurredAt").asString());
    }

    @Test
    void rejectsHiddenAndInvalidSubmissions() throws Exception {
        var v = fixture("R-private", 5);
        var body = Map.of("candidate", v, "reason", "checked");
        String path = "profiles/R-private/reviews";
        request(null, path, body, 401);
        request("4".repeat(64), path, body, 401);
        request(READER, path, body, 403);
        request(EDITOR, "profiles/R-other/reviews", body, 400);
        request(OPERATOR, "profiles/L-hidden/reviews", Map.of("candidate", fixture("L-hidden", 5), "reason", "x"), 404);
        request(EDITOR, path, Map.of("candidate", new Verification("other", v.revision(), v.tested()), "reason", "x"), 404);
        request(EDITOR, "profiles/R-old/reviews", Map.of("candidate", fixture("R-old", 1), "reason", "x"), 409);
        request(EDITOR, path, Map.of("candidate", v, "reason", ""), 400);
        assertEquals(0, db.queryForObject("SELECT count(*) FROM evidence_review WHERE profile_id='R-private'", Integer.class));
    }

    @Test
    void approvedEvidenceCannotFollowAChangedRevision() throws Exception {
        var v = fixture("R-replaced", 5);
        var path = submit(EDITOR, v);
        request(OPERATOR, path + "/approve", Map.of("reason", "verified"), 204);
        assertEquals(1, matches(v.tested().id()));
        var r = v.revision();
        writer.apply(List.of(new Release(r.source(), r.name(), r.version(), r.updatedAt().plusSeconds(1),
                r.status(), r.profiles())));
        assertEquals(0, matches(v.tested().id()));
        request(OPERATOR, path, null, 404);
    }

    @Test
    void rechecksExpiryAtApproval() throws Exception {
        var v = fixture("R-expiry", 5);
        var path = submit(EDITOR, v);
        when(clock.instant()).thenReturn(v.tested().validUntil().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC));
        request(OPERATOR, path + "/approve", Map.of("reason", "too late"), 409);
        var details = json.readTree(request(OPERATOR, path, null, 200));
        assertEquals("PENDING", details.get("state").asString());
        assertEquals(1, details.get("events").size());
    }

    @Test
    void failedAuditInsertRollsBackApproval() throws Exception {
        var v = fixture("R-rollback", 5);
        var path = submit(EDITOR, v);
        db.execute("ALTER TABLE review_event ADD CONSTRAINT force_failure CHECK (reason <> 'fail-audit')");
        try {
            request(OPERATOR, path + "/approve", Map.of("reason", "fail-audit"), 500);
            assertEquals(0, matches(v.tested().id()));
            var details = json.readTree(request(OPERATOR, path, null, 200));
            assertEquals("PENDING", details.get("state").asString());
            assertEquals(1, details.get("events").size());
        } finally {
            db.execute("ALTER TABLE review_event DROP CONSTRAINT force_failure");
        }
    }

    @Test
    void rechecksRevisionAndWithdrawal() throws Exception {
        for (boolean withdraw : List.of(true, false)) {
            var v = fixture("R-change-" + withdraw, 5);
            String path = submit(EDITOR, v);
            var r = v.revision();
            writer.apply(List.of(new Release(r.source(), r.name(), r.version(), r.updatedAt().plusSeconds(1),
                    withdraw ? Release.Status.DELETED : Release.Status.ACTIVE, withdraw ? List.of() : r.profiles())));
            request(OPERATOR, path + "/approve", Map.of("reason", "verified"), 404);
            request(OPERATOR, path, null, 404);
            assertEquals(0, matches(v.tested().id()));
        }
    }
}
