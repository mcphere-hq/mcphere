package ru.mcphere.sources;

import java.net.*;
import java.time.*;
import java.util.*;
import static java.nio.charset.StandardCharsets.UTF_8;
import ru.mcphere.catalog.*;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.catalog.Release.*;

/** v0.1 projection. No README, environment values, remote headers or arbitrary URLs are fetched. */
public record RegistryPage(List<Release> releases, String next, List<Quarantined> quarantined) {
    public record Quarantined(Coordinates key, Instant updatedAt) {}

    public RegistryPage(List<Release> releases, String next) {
        this(releases, next, List.of());
    }

    static final class UnsupportedRegistrySchema extends IllegalArgumentException {
        UnsupportedRegistrySchema() { super("Unsupported registry schema"); }
    }

    private record Target(String address, Transport transport) {}
    private static final String JULY_SCHEMA =
            "https://static.modelcontextprotocol.io/schemas/2025-07-09/server.schema.json";
    private static final Set<String> SCHEMAS = Set.of(JULY_SCHEMA,
            "https://static.modelcontextprotocol.io/schemas/2025-09-16/server.schema.json",
            "https://static.modelcontextprotocol.io/schemas/2025-09-29/server.schema.json",
            "https://static.modelcontextprotocol.io/schemas/2025-10-17/server.schema.json",
            "https://static.modelcontextprotocol.io/schemas/2025-12-11/server.schema.json");
    private static final String API = "https://registry.modelcontextprotocol.io/v0.1/servers";
    public static URI uri(Instant since, String cursor) {
        return URI.create(API + "?limit=100"
                + (since == null ? "" : "&updated_since=" + encode(since.minusSeconds(300).toString()))
                + (cursor == null ? "" : "&cursor=" + encode(cursor)));
    }

    private static String encode(String raw) { return URLEncoder.encode(raw,UTF_8).replace("+","%20"); }

    public static RegistryPage parse(Map<?,?> body) {
        return parse(body, false);
    }

    static RegistryPage forSync(Map<?,?> body) {
        return parse(body, true);
    }

    private static RegistryPage parse(Map<?,?> body, boolean quarantineUnsupported) {
        var markers = new ArrayList<Quarantined>();
        var meta = map(body.get("metadata"));
        Object cursor = meta.get("nextCursor");
        if (cursor != null && (!(cursor instanceof String s) || s.length() > 4096 || s.indexOf(0) >= 0))
            throw new IllegalArgumentException("Invalid cursor");
        if (!(body.get("servers") instanceof List<?> rows) || rows.size() > 100)
            throw new IllegalArgumentException("Invalid page");
        var output = new ArrayList<Release>();
        for (var item : rows) {
            var row = map(item);
            var server = map(row.get("server"));
            boolean legacy = JULY_SCHEMA.equals(server.get("$schema"));
            var official = map(map(row.get("_meta")).get("io.modelcontextprotocol.registry/official"));
            String name = required(server,"name"), version = required(server,"version");
            if (!name.equals(name.strip()) || !version.equals(version.strip()))
                throw new IllegalArgumentException("Ambiguous registry identity");
            var status = Status.valueOf(required(official,"status").toUpperCase(Locale.ROOT));
            var stamp = Instant.parse(required(official,"updatedAt"));
            // The official withdrawal is independent of the publisher payload format.
            if (status != Status.DELETED && server.containsKey("$schema")
                    && !SCHEMAS.contains(required(server, "$schema"))) {
                if (!quarantineUnsupported) throw new UnsupportedRegistrySchema();
                markers.add(new Quarantined(new Coordinates(name, version), stamp));
                continue;
            }
            var profiles = new LinkedHashMap<String,Profile>();
            if (status != Status.DELETED) {
                String title = clean(server.get("title"),name,100);
                String desc = clean(server.get("description"),"Описание отсутствует",500);
                String ref = API + "/" + encode(name) + "/versions/" + encode(version);
                String repository = repository(server.get("repository"));
                var targets = new LinkedHashMap<Target,RegistryFacts>();
                for (var remote : array(server.get("remotes"))) {
                    var r = map(remote);
                    if (r.get("url") instanceof String url && Profile.safeUrl(url)) {
                        switch (Objects.toString(r.get("type"),"")) {
                            case "streamable-http" -> targets.merge(new Target(url,Transport.HTTP),facts(repository,r,false,legacy),RegistryFacts::merge);
                            case "sse" -> targets.merge(new Target(url,Transport.SSE),facts(repository,r,false,legacy),RegistryFacts::merge);
                            default -> { }
                        }
                    }
                }
                for (var pack : array(server.get("packages"))) {
                    var p = map(pack);
                    if (p.get("transport") instanceof Map<?,?> transport && "stdio".equals(transport.get("type"))
                            && p.get("identifier") instanceof String pkg && pkg.matches("[a-zA-Z0-9@._/:+-]{1,180}")
                            && !pkg.contains("://")) {
                        String pv = Objects.toString(p.get("version"),"");
                        targets.merge(new Target(pkg + (pv.matches("[a-zA-Z0-9._+-]{1,64}") ? "@" + pv : ""),Transport.STDIO),
                                facts(repository,p,true,legacy),RegistryFacts::merge);
                    }
                }
                if (targets.isEmpty()) targets.put(new Target("unknown",Transport.UNKNOWN),
                        facts(repository,Map.of(),false,legacy));
                targets.forEach((endpoint,details) -> {
                    var target = endpoint.address();
                    var transport = endpoint.transport();
                    String key = String.join("\n",name,version,transport.name(),target);
                    String id = "R-" + UUID.nameUUIDFromBytes(key.getBytes(UTF_8));
                    profiles.put(id,new Profile(id,title,desc,"registry",transport,target,Auth.UNKNOWN,
                        "unknown","unknown",Map.of(),List.of(),Evidence.UNKNOWN,ref,
                        LocalDate.ofInstant(stamp, ZoneOffset.UTC),null,details));
                });
            }
            output.add(new Release(Source.REGISTRY,name,version,stamp,status,List.copyOf(profiles.values())));
        }
        return new RegistryPage(List.copyOf(output), "".equals(cursor) ? null : (String)cursor, List.copyOf(markers));
    }

    private static String repository(Object value) {
        if (!(value instanceof Map<?,?> repo) || !"github".equals(repo.get("source"))
                || !(repo.get("url") instanceof String url)) return null;
        var match = java.util.regex.Pattern.compile(
                "https://github[.]com/([a-zA-Z0-9][a-zA-Z0-9-]{0,38}/[a-zA-Z0-9_.-]{1,100}?)(?:[.]git)?/?").matcher(url);
        if (!match.matches() || match.group(1).endsWith("/.") || match.group(1).endsWith("/..")) return null;
        return match.group(1);
    }

    private static RegistryFacts facts(String repository, Map<?,?> delivery, boolean packaged, boolean legacy) {
        var headers = packaged ? List.of() : array(delivery.get("headers"));
        var env = packaged ? array(delivery.get("environmentVariables")) : List.of();
        var legacyEnv = packaged && legacy ? array(delivery.get("environment_variables")) : List.of();
        var secret = RegistryFacts.Secret.UNSPECIFIED;
        for (var inputs : List.of(headers,env,legacyEnv)) for (var input : inputs) {
            var field = map(input);
            if (!Boolean.TRUE.equals(field.get("isSecret"))
                    && !(legacy && Boolean.TRUE.equals(field.get("is_secret")))) continue;
            if (Boolean.TRUE.equals(field.get("isRequired"))
                    || legacy && Boolean.TRUE.equals(field.get("is_required"))) secret = RegistryFacts.Secret.REQUIRED;
            else if (secret == RegistryFacts.Secret.UNSPECIFIED) secret = RegistryFacts.Secret.DECLARED;
        }
        String type = packaged ? Objects.toString(delivery.get("registryType"),"") : "";
        if (legacy && packaged && type.isEmpty()) type = Objects.toString(delivery.get("registry_type"),"");
        return new RegistryFacts(repository, RegistryFacts.REGISTRIES.contains(type) ? type : null,
                !headers.isEmpty(),!env.isEmpty() || !legacyEnv.isEmpty(),secret);
    }

    private static String clean(Object value, String fallback, int max) {
        String s = value instanceof String text ? text : fallback;
        s = s.replaceAll("[\\p{Cc}\\p{Cf}<>]"," ").strip();
        if (s.isBlank()) s = fallback;
        return s.substring(0, Math.min(max,s.length()));
    }
    private static List<?> array(Object value) {
        if (value == null) return List.of();
        if (value instanceof List<?> list) return list;
        throw new IllegalArgumentException("Invalid collection");
    }
    private static String required(Map<?,?> obj, String key) {
        if (obj.get(key) instanceof String s && !s.isBlank()) return s;
        throw new IllegalArgumentException("Missing registry field");
    }
    private static Map<?,?> map(Object obj) {
        if (obj instanceof Map<?,?> m) return m;
        throw new IllegalArgumentException("Invalid registry object");
    }
}
