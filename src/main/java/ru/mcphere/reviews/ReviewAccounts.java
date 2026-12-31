package ru.mcphere.reviews;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
final class ReviewAccounts {
    enum Role { READER, EDITOR, OPERATOR }
    record Actor(String name, Role role) {}

    private final Map<String, Actor> accounts;

    ReviewAccounts(@Value("${mcphere.review-accounts:}") String config) {
        var index = new HashMap<String, Actor>();
        var names = new HashSet<String>();
        if (!config.isBlank()) {
            for (String line : config.split(",", -1)) {
                if (!line.matches("[a-zA-Z0-9._-]{1,64}:(READER|EDITOR|OPERATOR):[0-9a-f]{64}")) {
                    throw new IllegalArgumentException("Invalid review account");
                }
                String[] fields = line.split(":");
                var actor = new Actor(fields[0], Role.valueOf(fields[1]));
                if (!names.add(actor.name()) || index.putIfAbsent(fields[2], actor) != null) {
                    throw new IllegalArgumentException("Duplicate review account");
                }
            }
        }
        accounts = Map.copyOf(index);
    }

    Actor authenticate(String authorization, boolean operatorOnly) {
        if (authorization == null || !authorization.matches("Bearer [0-9a-f]{64}")) {
            throw new Reviews.Unauthorized();
        }
        byte[] token = authorization.substring(7).getBytes(StandardCharsets.US_ASCII);
        Actor actor = accounts.get(digest(token));
        if (actor == null) {
            throw new Reviews.Unauthorized();
        }
        if (actor.role() == Role.READER || (operatorOnly && actor.role() != Role.OPERATOR)) {
            throw new Reviews.Forbidden();
        }
        return actor;
    }

    private static String digest(byte[] token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
