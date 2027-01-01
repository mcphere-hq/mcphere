package ru.mcphere.compatibility;

import java.time.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Release;
import ru.mcphere.sources.RegistryPage;
import ru.mcphere.configuration.Setup;
import tools.jackson.databind.ObjectMapper;
import static org.junit.jupiter.api.Assertions.*;

class VerificationTest {
    private final ObjectMapper json = new ObjectMapper();
    private final Clock now = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"),ZoneOffset.UTC);
    private final Verification proof = json.readValue(getClass().getResourceAsStream(
            "/fixtures/verification/reviews.json"), Verification[].class)[0];
    private final ProfileResolver resolver = new ProfileResolver(now,"lab",List.of(proof));

    private void denied(ProfileResolver service, Entry entry) {
        var result = service.assess(entry);
        assertFalse(result.verified());
        for (var client : List.of("vscode","claude-code","codex")) {
            assertTrue(Setup.resolve(entry,result,client).configuration().isEmpty());
        }
    }

    @Test void requiresIndependentCurrentEvidenceForThisEnvironment() {
        var entry = proof.subject();
        var result = resolver.assess(entry);
        assertTrue(result.verified());
        assertEquals("PREVIEW",Setup.resolve(entry,result,"vscode").mode());
        denied(new ProfileResolver(now),entry);
        denied(new ProfileResolver(now,"other",List.of(proof)),entry);
        denied(new ProfileResolver(Clock.offset(now,Duration.ofDays(1800)),"lab",List.of(proof)),entry);
        assertThrows(IllegalArgumentException.class, () -> new ProfileResolver(now,"lab",List.of(proof,proof)));
    }

    @Test void codexKeepsPunctuationInOneServerName() {
        var record = json.readValue(json.writeValueAsString(proof)
                .replace("L-wiki-v1", "L-wiki.v1:local").replace("vscode", "codex"), Verification.class);
        var assessment = new ProfileResolver(now,"lab",List.of(record)).assess(record.subject());
        var setup = Setup.resolve(record.subject(), assessment, "codex");
        assertEquals("VERIFIED_TEMPLATE", setup.reason());
        assertEquals("[mcp_servers.\"mcphere-L-wiki.v1:local\"]\nurl = \"https://wiki.example.invalid/mcp\"\n", setup.toml());
        assertNull(Setup.resolve(record.subject(), assessment, "vscode").toml());
    }

    @Test void bindsEveryMaterialFieldEvenAtTheSameTimestamp() {
        var entry = proof.subject();
        String original = json.writeValueAsString(entry);
        for (String[] change : List.of(
                new String[]{"wiki.example.invalid","other.example.invalid"},
                new String[]{"wiki.read","wiki.write"},new String[]{"find_articles","read_all"},
                new String[]{"READ","UNKNOWN"},new String[]{"vscode","desktop"},
                new String[]{"\"1.0\"","\"1.1\""},new String[]{"NONE","OAUTH"},
                new String[]{"ACTIVE","DEPRECATED"},new String[]{"1.0.0","1.0.1"},
                new String[]{"2026-12-30","2026-12-31"})) {
            var changed = json.readValue(original.replace(change[0],change[1]),Entry.class);
            assertNotEquals(entry,changed);
            denied(resolver,changed);
        }
        var unknown = json.readValue(original.replace("READ","UNKNOWN"),Entry.class);
        assertEquals(ProfileResolver.Access.UNKNOWN,resolver.assess(unknown).access());
    }

    @Test void explicitReviewCanSupplyMissingRegistryFactsOnlyForOneDelivery() {
        var release = RegistryPage.parse(json.readValue(getClass().getResourceAsStream(
                "/fixtures/registry/page.json"),java.util.Map.class)).releases().getFirst();
        var p = release.profiles().getFirst();
        var revision = new Release(release.source(),release.name(),release.version(),
                release.updatedAt(),release.status(),List.of(p));
        var details = proof.tested();
        var tested = new Profile(p.id(),p.title(),p.description(),p.category(),p.transport(),p.target(),
                details.auth(),details.client(),details.clientVersion(),details.tools(),details.requires(),
                details.evidence(),details.reference(),details.checkedAt(),details.validUntil());
        var record = new Verification("lab",revision,tested);
        var service = new ProfileResolver(now,"lab",List.of(record));
        assertTrue(service.assess(record.subject()).verified());
        assertEquals(ProfileResolver.Access.READ_ONLY,service.assess(record.subject()).access());
        denied(service,Entry.of(release,release.profiles().getLast()));
    }

    @Test void packageVersionIsPartOfTheDelivery() {
        String body = json.writeValueAsString(proof).replace("https://wiki.example.invalid/mcp","@sample/wiki@1")
                .replace("\"HTTP\"","\"STDIO\"");
        var one = json.readValue(body,Verification.class);
        var two = json.readValue(body.replace("wiki@1","wiki@2"),Verification.class);
        var service = new ProfileResolver(now,"lab",List.of(one));
        assertTrue(service.assess(one.subject()).verified());
        denied(service,two.subject());
    }
}
