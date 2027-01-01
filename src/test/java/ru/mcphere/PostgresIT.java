package ru.mcphere;

import io.modelcontextprotocol.server.McpStatelessSyncServer;
import java.net.*;
import java.net.http.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.*;
import org.testcontainers.junit.jupiter.*;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.*;
import ru.mcphere.discovery.*;
import ru.mcphere.sources.Samples;
import static org.junit.jupiter.api.Assertions.*;

@Testcontainers
@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT,
    properties={"mcphere.samples=true","mcphere.registry.enabled=false","mcphere.public-only=false"})
class PostgresIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");
    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }

    @Autowired CatalogImport writer;
    @Autowired CatalogQuery catalog;
    @Autowired JdbcTemplate db;
    @Autowired McpStatelessSyncServer mcp;
    @Value("${local.server.port}") int port;
    private final HttpClient http = HttpClient.newHttpClient();
    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:"+port+path)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    @Test void exposesOnlyReadOnlyCatalogTools() {
        var tools = mcp.listTools();
        assertEquals(List.of("compare_profiles", "get_server", "get_setup", "search_servers"),
                tools.stream().map(tool -> tool.name()).sorted().toList());
        for (var tool : tools) {
            assertNotNull(tool.annotations(), tool.name());
            assertEquals(Boolean.TRUE, tool.annotations().readOnlyHint(), tool.name());
        }
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void serverSearchIncludesProfilesBeyondCardLimit() {
        var p = Samples.releases().getFirst().profiles().getFirst();
        var profiles = new ArrayList<Profile>();
        for (int i=0; i<60; i++) {
            profiles.add(new Profile("L-bulk-"+(100+i),p.title(),p.description(),p.category(),
                    p.transport(),p.target(),p.auth(),p.client(),p.clientVersion(),p.tools(),p.requires(),
                    Profile.Evidence.PUBLISHER_DOCS,p.reference(),p.checkedAt(),p.validUntil()));
        }
        var release = new Release(Release.Source.LOCAL,"local/bulk","1",Instant.now(),Release.Status.ACTIVE,profiles);
        writer.apply(List.of(release));
        String id = release.serverId().toString();
        assertTrue(catalog.server(id).truncated());
        var group = catalog.search(Query.from(Map.of("group","server","serverId",id)));
        assertEquals(1,group.total());
        assertEquals(60,group.profileCounts().get(id));
        var last = catalog.search(Query.from(Map.of("serverId",id,"offset","50")));
        assertEquals(10,last.matches().size());
        assertNull(last.nextOffset());
        assertEquals(1,catalog.search(Query.from(Map.of("serverId",id,"profileId","L-bulk-159"))).total());
    }

    @Test void postgresLifecycleAndWeb() throws Exception {
        var all = Samples.releases();
        var doc = all.getFirst();
        assertEquals(0,writer.apply(all));
        assertEquals(6,db.queryForObject("SELECT count(*) FROM visible_profile",Integer.class));
        assertEquals(11,db.queryForObject("SELECT count(*) FROM catalog_event",Integer.class));
        var page = get("/?q=document&access=read-only");
        assertEquals(200,page.statusCode());
        assertTrue(page.body().contains("read_document"));
        assertFalse(page.body().contains("edit_document"));
        var result = get("/api/v1/servers?q=document&access=read-only");
        assertEquals(200,result.statusCode());
        assertTrue(result.body().contains("READ_ONLY_MATCH"));
        assertFalse(result.body().contains("documents.write"));
        assertEquals(400,get("/api/v1/servers?access=bad").statusCode());
        var changed = new Release(doc.source(), doc.name(), doc.version(),
                doc.updatedAt().plusSeconds(10), Release.Status.ACTIVE, List.of(doc.profiles().getFirst()));
        assertEquals(1,writer.apply(List.of(changed)));
        assertEquals(404,get("/api/v1/profiles/B/setup?client=vscode&updatedAt=" + doc.updatedAt()).statusCode());
        assertEquals(7,db.queryForObject("SELECT count(*) FROM profile_revision",Integer.class));
        var invalid = new Release(doc.source(),"another/server","1",doc.updatedAt(),doc.status(),doc.profiles());
        assertThrows(RuntimeException.class, () -> writer.apply(List.of(invalid)));
        assertEquals(5,db.queryForObject("SELECT count(*) FROM catalog_server",Integer.class));
        var gone = new Release(doc.source(),doc.name(),doc.version(),changed.updatedAt(),Release.Status.DELETED,List.of());
        assertEquals(1,writer.apply(List.of(gone)));
        assertEquals(0,writer.apply(all));
        assertEquals(0,catalog.search(Query.from(Map.of("q","document"))).total());
        assertEquals(404,get("/api/v1/servers/"+doc.serverId()).statusCode());
        assertEquals(404,get("/api/v1/profiles/A/setup?client=vscode&updatedAt=" + doc.updatedAt()).statusCode());
        assertEquals(404,get("/api/v1/compare?profiles=A,C").statusCode());
        assertEquals(1,db.queryForObject("SELECT count(*) FROM catalog_event WHERE event_type='ListingWithdrawn'",Integer.class));
    }
}
