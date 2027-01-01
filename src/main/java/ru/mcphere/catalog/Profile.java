package ru.mcphere.catalog;

import java.net.URI;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Pattern;

/** Only public metadata. No commands, arguments, headers, token values or HTML. */
public record Profile(String id, String title, String description, String category,
                      Transport transport, String target, Auth auth, String client, String clientVersion,
                      Map<String, Action> tools, List<String> requires, Evidence evidence,
                      String reference, LocalDate checkedAt, LocalDate validUntil, RegistryFacts registry) {
    public Profile(String id, String title, String description, String category, Transport transport,
                   String target, Auth auth, String client, String clientVersion, Map<String, Action> tools,
                   List<String> requires, Evidence evidence, String reference, LocalDate checkedAt, LocalDate validUntil) {
        this(id,title,description,category,transport,target,auth,client,clientVersion,tools,requires,
                evidence,reference,checkedAt,validUntil,null);
    }


    public enum Transport { STDIO, HTTP, SSE, UNKNOWN }
    public enum Auth { NONE, OAUTH, TOKEN, UNKNOWN }
    public enum Action { READ, WRITE, UNKNOWN }
    public enum Evidence { TESTED, MISMATCH, PUBLISHER_DOCS, UNKNOWN }

    private static final Pattern IDENTIFIER = Pattern.compile("[a-zA-Z0-9._:-]{1,100}");
    private static final Pattern PACKAGE = Pattern.compile("[a-zA-Z0-9@._/:+-]{1,250}");

    public Profile {
        if (!identifier(id)) throw new IllegalArgumentException("Invalid profile id");
        title = text(title, 100);
        description = text(description, 500);
        category = text(category, 40);
        client = text(client, 50).toLowerCase(Locale.ROOT);
        if (!identifier(client)) throw new IllegalArgumentException("Invalid client");
        clientVersion = text(clientVersion, 40);
        Objects.requireNonNull(auth);
        Objects.requireNonNull(transport);
        Objects.requireNonNull(evidence);
        tools = Collections.unmodifiableMap(new TreeMap<>(tools));
        requires = List.copyOf(requires);
        if (tools.size() > 80 || requires.size() > 80 || new HashSet<>(requires).size() != requires.size()
                || tools.containsValue(null)
                || tools.keySet().stream().anyMatch(k -> !identifier(k))
                || requires.stream().anyMatch(k -> !identifier(k))) {
            throw new IllegalArgumentException("Invalid scope or tool");
        }
        if (!safeUrl(reference)) throw new IllegalArgumentException("Invalid evidence URL");
        boolean validTarget = switch (transport) {
            case HTTP, SSE -> safeUrl(target);
            case STDIO -> PACKAGE.matcher(target).matches() && !target.contains("://");
            case UNKNOWN -> "unknown".equals(target);
        };
        if (!validTarget) throw new IllegalArgumentException("Invalid target");
        if (checkedAt == null || (validUntil != null && validUntil.isBefore(checkedAt)))
            throw new IllegalArgumentException("Invalid observation dates");
    }

    public static boolean identifier(String value) {
        return value != null && IDENTIFIER.matcher(value).matches();
    }

    public static boolean safeUrl(String raw) {
        if (raw == null || raw.length() > 512 || !raw.startsWith("https://")) return false;
        try {
            var uri = URI.create(raw);
            return uri.getHost() != null && uri.getRawUserInfo() == null && uri.getRawQuery() == null
                    && uri.getRawFragment() == null && uri.getPort() == -1;
        } catch (IllegalArgumentException ex) { return false; }
    }

    static String text(String value, int length) {
        if (value == null || value.isBlank() || value.length() > length ||
                value.codePoints().anyMatch(c -> c == '<' || c == '>' || Character.isISOControl(c))) {
            throw new IllegalArgumentException("Invalid metadata");
        }
        return value.strip();
    }
}
