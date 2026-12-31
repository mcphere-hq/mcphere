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
    }

    @Test void keepsOnlySafeDeclarationsPerTransport() throws IOException {
        var page = RegistryPage.parse(new ObjectMapper().readValue(getClass().getResourceAsStream(
                "/fixtures/registry/declared.json"), Map.class));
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
}
