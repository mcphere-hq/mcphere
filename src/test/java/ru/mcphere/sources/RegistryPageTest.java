package ru.mcphere.sources;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import ru.mcphere.catalog.Profile;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class RegistryPageTest {
    static String fixture() throws IOException {
        try (var in = RegistryPageTest.class.getResourceAsStream("/fixtures/registry/page.json")) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private RegistryPage parse(String body) {
        return RegistryPage.parse(new ObjectMapper().readValue(body, Map.class));
    }

    @Test void preservesTransportsWithoutClaimingPermissions() throws IOException {
        var page = parse(fixture());
        var profiles = page.releases().getFirst().profiles();
        assertEquals(List.of(Profile.Transport.HTTP, Profile.Transport.SSE),
                profiles.stream().map(Profile::transport).toList());
        assertNotEquals(profiles.getFirst().id(), profiles.getLast().id());
        for (var profile : profiles) {
            assertEquals(Profile.Evidence.UNKNOWN, profile.evidence());
            assertTrue(profile.tools().isEmpty() && profile.requires().isEmpty());
        }
        assertEquals(page, parse(fixture().replace("2025-12-11","2025-09-29")));
        assertEquals(page, parse(fixture().replace("2025-12-11","2025-10-17")));
    }

    @Test void keepsOnlySafeDeclarationsPerTransport() throws IOException {
        String body;
        try (var in = getClass().getResourceAsStream("/fixtures/registry/declared.json")) {
            body = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        var page = parse(body);
        var july = body.replace("2025-12-11", "2025-07-09");
        assertEquals(page, parse(body.replace("2025-12-11", "2025-09-16")));
        assertEquals(page, parse(july));
        assertEquals(page, parse(july.replace("registryType", "registry_type")
                .replace("environmentVariables", "environment_variables")
                .replace("isSecret", "is_secret").replace("isRequired", "is_required")));
        var profiles = page.releases().getFirst().profiles();
        assertEquals(3, profiles.size());
        var http = profiles.getFirst();
        assertEquals("example/sample",http.registry().githubRepository());
        assertTrue(http.registry().headers());
        assertEquals("REQUIRED",http.registry().secret().name());
        assertEquals("UNSPECIFIED",profiles.get(1).registry().secret().name());
        var pkg = profiles.getLast().registry();
        assertEquals("npm",pkg.packageRegistry());
        assertTrue(pkg.environmentVariables());
        assertEquals("DECLARED",pkg.secret().name());
        assertFalse(new ObjectMapper().writeValueAsString(page).contains("HIDDEN"));
        assertEquals(Profile.Auth.UNKNOWN,http.auth());
        assertEquals(Profile.Evidence.UNKNOWN,http.evidence());
    }

    @Test void rejectsUnrecognizedSchema() {
        assertThrows(RegistryPage.UnsupportedRegistrySchema.class, () -> parse(fixture().replace("2025-12-11","2099-01-01")));
    }

    @Test void cannotQuarantineAmbiguousRecords() throws IOException {
        String unknown = fixture().replace("2025-12-11", "2099-01-01");
        for (String invalid : List.of(unknown.replace("org.example", " org.example"),
                unknown.replace("1.0.0", "latest"), unknown.replace("active", "invalid"),
                unknown.replace("updatedAt", "missing"), unknown.replace("official", "other"))) {
            assertThrows(IllegalArgumentException.class, () ->
                    RegistryPage.forSync(new ObjectMapper().readValue(invalid, Map.class)));
        }
    }
}
