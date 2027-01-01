package ru.mcphere.configuration;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.RegistryFacts;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.compatibility.ProfileResolver.Reason;
import ru.mcphere.compatibility.ProfileResolver.Assessment;

/** A format conversion never extends the observation to another client. */
public record Setup(String profileId, String client, String version, String mode, String reason,
                    String reference, Map<String, ?> configuration, Transport transport,
                    String testedClient, String file, List<String> manualInputs, String nextStep, String toml) {
    private record Format(String file, String root) {}
    private static final Map<String, Format> FORMATS = Map.of(
            "vscode", new Format(".vscode/mcp.json", "servers"),
            "claude-code", new Format(".mcp.json", "mcpServers"),
            "codex", new Format(".codex/config.toml", "mcp_servers"));

    public static Setup refresh(String id, String client) {
        return new Setup(id, client, null, "INSTRUCTIONS", "REFRESH_REQUIRED", null, Map.of(),
                null, null, null, List.of(), "Reload the profile and review its permissions again.", null);
    }

    public static Setup resolve(Entry e, Assessment a, String client) {
        var p = a.profile();
        var facts = e.profile().registry();
        var inputs = new ArrayList<String>();
        if (p.auth() != Auth.NONE) inputs.add(p.auth() == Auth.UNKNOWN ? "CHECK_AUTH" : p.auth().name());
        if (facts != null) {
            if (facts.headers()) inputs.add("HEADERS");
            if (facts.environmentVariables()) inputs.add("ENVIRONMENT");
            if (facts.secret() != RegistryFacts.Secret.UNSPECIFIED) inputs.add("CHECK_SECRET");
        }
        var format = FORMATS.get(client);
        String why = switch (e.status()) {
            case DEPRECATED -> "DEPRECATED";
            case DELETED -> throw new IllegalStateException("Withdrawn");
            case ACTIVE -> a.reason() == Reason.VERIFICATION_FAILED ? "VERIFICATION_FAILED"
                    : format == null ? "UNSUPPORTED_CLIENT"
                    : !a.verified() ? a.reason() == Reason.EVIDENCE_EXPIRED ? "EVIDENCE_EXPIRED" : "NOT_VERIFIED"
                    : !FORMATS.containsKey(p.client()) ? "UNSUPPORTED_PROFILE"
                    : p.transport() != Transport.HTTP ? "UNSUPPORTED_TRANSPORT"
                    : !inputs.isEmpty() ? "MANUAL_CONFIGURATION"
                    : client.equals(p.client()) ? "VERIFIED_TEMPLATE" : "FORMAT_ONLY";
        };
        String step = switch (why) {
            case "DEPRECATED" -> "Select an active profile.";
            case "UNSUPPORTED_CLIENT" -> "Choose vscode, claude-code or codex.";
            case "UNSUPPORTED_PROFILE" -> "Choose a profile tested with VS Code, Claude Code or Codex.";
            case "UNSUPPORTED_TRANSPORT" -> "Select an HTTP profile.";
            case "VERIFICATION_FAILED" -> "Resolve the observed mismatch before configuring this profile.";
            case "NOT_VERIFIED", "EVIDENCE_EXPIRED" -> "Obtain current evidence for this revision and environment.";
            case "MANUAL_CONFIGURATION" -> "Check the publisher instructions and configure inputs locally.";
            case "FORMAT_ONLY" -> "Only the format was converted. Verify permissions in the selected client before use.";
            case "VERIFIED_TEMPLATE" -> "Review the server entry before merging it into the client file.";
            default -> throw new IllegalStateException(why);
        };
        boolean template = why.equals("VERIFIED_TEMPLATE") || why.equals("FORMAT_ONLY");
        Map<String, ?> config = Map.of();
        String toml = null;
        if (template) {
            String name = "mcphere-" + p.id();
            boolean codex = client.equals("codex");
            var connection = codex ? Map.of("url", p.target()) : Map.of("type", "http", "url", p.target());
            config = Map.of(format.root(), Map.of(name, connection));
            if (codex) {
                // Profile IDs allow dots and colons. Keep the whole name in one TOML key.
                String key = name.matches("[A-Za-z0-9_-]+") ? name : quote(name);
                toml = "[" + format.root() + "." + key + "]\nurl = " + quote(p.target()) + "\n";
            }
        }
        return new Setup(p.id(), client, e.version(), template ? "PREVIEW" : "INSTRUCTIONS", why,
                p.reference(), config, p.transport(), a.verified() ? p.client() : null,
                template ? format.file() : null, List.copyOf(inputs), step, toml);
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
