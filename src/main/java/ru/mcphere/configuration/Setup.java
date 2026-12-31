package ru.mcphere.configuration;

import java.util.Map;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.RegistryFacts;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.compatibility.ProfileResolver.Reason;
import ru.mcphere.compatibility.ProfileResolver.Assessment;

/** Only verified anonymous HTTP combinations can have a template in version 1. */
public record Setup(String profileId, String client, String version, String mode, String reason,
                    String reference, Map<String, ?> configuration) {
    public static Setup resolve(Entry e, Assessment a, String client) {
        var p = a.profile();
        var facts = e.profile().registry();
        boolean manual = facts != null && (facts.headers() || facts.environmentVariables()
                || facts.secret() != RegistryFacts.Secret.UNSPECIFIED);
        String why = switch (e.status()) {
            case DEPRECATED -> "DEPRECATED";
            case DELETED -> throw new IllegalStateException("Withdrawn");
            case ACTIVE -> !client.equals(p.client()) || !client.equals("vscode") ? "UNSUPPORTED_CLIENT"
                    : !a.verified() ? a.reason() == Reason.EVIDENCE_EXPIRED ? "EVIDENCE_EXPIRED" : "NOT_VERIFIED"
                    : p.transport() != Transport.HTTP || p.auth() != Auth.NONE || manual ? "MANUAL_CONFIGURATION"
                    : "VERIFIED_TEMPLATE";
        };
        boolean template = why.equals("VERIFIED_TEMPLATE");
        Map<String, ?> config = template ? Map.of("servers", Map.of("mcphere-" + p.id(),
                Map.of("type", "http", "url", p.target()))) : Map.of();
        return new Setup(p.id(), client, e.version(), template ? "PREVIEW" : "INSTRUCTIONS", why, p.reference(), config);
    }
}
