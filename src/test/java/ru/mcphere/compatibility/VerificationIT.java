package ru.mcphere.compatibility;

import java.net.URI;
import java.net.http.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.*;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.*;
import ru.mcphere.sources.RegistryPage;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties={"mcphere.samples=false","mcphere.registry.enabled=false","mcphere.public-only=false",
            "mcphere.environment=lab","mcphere.verification-file=src/test/resources/fixtures/verification/reviews.json"})
class VerificationIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");
    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }

    @Autowired CatalogImport writer;
    @Autowired ObjectMapper json;
    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newHttpClient();

    private String request(String path, String body) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path));
        if (body != null) builder.header("Content-Type","application/json")
                .header("Accept","application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(body));
        var response = http.send(builder.build(),HttpResponse.BodyHandlers.ofString());
        assertEquals(200,response.statusCode());
        return response.body();
    }

    private void check(String id, boolean expected) throws Exception {
        String query = "?verified=true&access=read-only";
        assertEquals(expected,request("/"+query,null).contains(id));
        var rest = json.readTree(request("/api/v1/servers"+query,null)).get("matches");
        assertEquals(expected ? 1 : 0,rest.size());
        if (expected) assertEquals(id,rest.get(0).get("profileId").asString());
        var reply = request("/mcp","""
                {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{
                  "name":"search_servers","arguments":{"verified":true,"access":"read-only"}}}
                """);
        var result = json.readTree(reply).get("result");
        assertNotNull(result);
        var data = result.get("structuredContent");
        if (data == null) data = json.readTree(result.get("content").get(0).get("text").asString());
        assertEquals(rest,data.get("matches"));
    }

    @Test void sameDecisionBeforeAndAfterRevisionChange() throws Exception {
        var review = json.readValue(getClass().getResourceAsStream("/fixtures/verification/reviews.json"),
                Verification[].class)[0];
        var r = review.revision();
        assertEquals(1,writer.apply(List.of(r)));
        String id = review.tested().id();
        check(id,true);
        String setup = "/api/v1/profiles/"+id+"/setup?client=vscode";
        String pinned = setup + "&updatedAt=" + r.updatedAt();
        assertTrue(request(pinned,null).contains("VERIFIED_TEMPLATE"));
        var changed = new Release(r.source(),r.name(),r.version(),r.updatedAt().plusSeconds(1),r.status(),r.profiles());
        assertEquals(1,writer.apply(List.of(changed)));
        check(id,false);
        var stale = json.readTree(request(pinned, null));
        assertEquals("REFRESH_REQUIRED", stale.get("reason").asString());
        assertTrue(stale.get("configuration").isEmpty());
        assertTrue(request(setup + "&updatedAt=" + changed.updatedAt(),null).contains("NOT_VERIFIED"));
        assertTrue(request("/api/v1/servers",null).contains(id));
    }

    @Test void registryMetadataCannotCertifyItself() throws Exception {
        var page = RegistryPage.parse(json.readValue(getClass().getResourceAsStream(
                "/fixtures/registry/declared.json"),Map.class));
        assertTrue(writer.apply(page.releases()) > 0);
        String id = page.releases().getFirst().profiles().getFirst().id();
        assertTrue(request("/api/v1/servers?access=unknown",null).contains(id));
        check(id,false);
        var filtered = json.readTree(request("/api/v1/servers?declaration=required-secret",null));
        assertEquals(1,filtered.get("total").asInt());
        assertEquals(id,filtered.get("matches").get(0).get("profileId").asString());
        assertFalse(filtered.toString().contains("HIDDEN"));
        var route = "/api/v1/profiles/"+id+"/review-draft?updatedAt=";
        var draft = request(route+filtered.get("matches").get(0).get("updatedAt").asString(),null);
        assertFalse(draft.contains("HIDDEN"));
        var record = json.readTree(draft).get(0);
        assertEquals("",record.get("environment").asString());
        assertEquals("UNKNOWN",record.get("tested").get("evidence").asString());
        assertThrows(RuntimeException.class, () -> json.readValue(draft,Verification[].class));
        assertEquals(404,http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+route+
                "2020-01-01T00:00:00Z")).GET().build(),HttpResponse.BodyHandlers.discarding()).statusCode());
    }
}
