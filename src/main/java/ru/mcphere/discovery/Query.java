package ru.mcphere.discovery;

import java.util.*;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Text;

/** Same constraints for the three transports. Unknown filter values fail closed. */
public record Query(String q, String access, String client, String transport, String auth,
                    boolean verified, int limit, int offset, String group, String serverId, String profileId, String declaration) {
    public Query {
        q = q == null ? "" : q.strip();
        if (q.length() > 160 || q.codePoints().anyMatch(Character::isISOControl)
                || Text.words(q).size() > 16 || limit < 1 || limit > 50 || offset < 0 || offset > 10000)
            throw new IllegalArgumentException("Invalid query or page");
        declaration = option(declaration,"secret","required-secret","github","package");
        group = group == null ? "profile" : group;
        if (!group.equals("server") && !group.equals("profile")) throw new IllegalArgumentException("Invalid group");
        if (serverId != null && !UUID.fromString(serverId).toString().equalsIgnoreCase(serverId))
            throw new IllegalArgumentException("Invalid server");
        if (profileId != null && !Profile.identifier(profileId)) throw new IllegalArgumentException("Invalid profile");
        access = option(access, "read-only", "write", "unknown");
        transport = option(transport, "http", "stdio", "sse", "unknown");
        auth = option(auth, "none", "oauth", "token", "unknown");
        client = client == null ? "" : client.strip().toLowerCase(Locale.ROOT);
        if (!client.isEmpty() && !Profile.identifier(client)) throw new IllegalArgumentException("Invalid client");
    }

    private static String option(String value, String... allowed) {
        if (value == null || value.isBlank()) return "";
        String s = value.strip().toLowerCase(Locale.ROOT);
        if (!List.of(allowed).contains(s)) throw new IllegalArgumentException("Invalid filter");
        return s;
    }

    public static Map<String, String> singleValues(Map<String, List<String>> params) {
        var fields = new HashMap<String, String>();
        params.forEach((name, values) -> {
            if (values.size() != 1) throw new IllegalArgumentException("Repeated parameter");
            fields.put(name, values.getFirst());
        });
        return fields;
    }

    public static Query from(Map<String, String> fields) {
        if (!Set.of("q","access","client","transport","auth","verified","limit","offset","group","serverId","profileId","declaration").containsAll(fields.keySet()))
            throw new IllegalArgumentException("Unknown filter");
        String v = fields.getOrDefault("verified","false");
        if (!v.equals("true") && !v.equals("false")) throw new IllegalArgumentException("Invalid verified");
        return new Query(fields.get("q"), fields.get("access"), fields.get("client"), fields.get("transport"),
                fields.get("auth"), Boolean.parseBoolean(v), Integer.parseInt(fields.getOrDefault("limit","20")),
                Integer.parseInt(fields.getOrDefault("offset","0")), fields.get("group"),
                fields.get("serverId"), fields.get("profileId"), fields.get("declaration"));
    }
}
