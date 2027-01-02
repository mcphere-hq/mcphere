package ru.mcphere.catalog;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

/** One atomic snapshot, identified by (source, name, version). */
public record Release(Source source, String name, String version, Instant updatedAt,
                      Status status, List<Profile> profiles) {
    public enum Source { DEMO, LOCAL, REGISTRY }
    public enum Status { ACTIVE, DEPRECATED, DELETED }

    public record Coordinates(String name, String version) {
        public Coordinates {
            name = Profile.text(name, 240);
            version = Profile.text(version, 100);
            if ("latest".equalsIgnoreCase(version)) throw new IllegalArgumentException("Pin a version");
        }
    }

    public Release {
        Objects.requireNonNull(source);
        Objects.requireNonNull(status);
        var key = new Coordinates(name, version);
        name = key.name();
        version = key.version();
        updatedAt = updatedAt.truncatedTo(ChronoUnit.MICROS);
        profiles = List.copyOf(profiles);
        if (profiles.size() > 128 || (profiles.isEmpty() != (status == Status.DELETED)) ||
                profiles.stream().map(Profile::id).distinct().count() != profiles.size())
            throw new IllegalArgumentException("Expected a complete release or a tombstone");
        for (Profile p : profiles) {
            if (p.evidence() == Profile.Evidence.MISMATCH)
                throw new IllegalArgumentException("Only a separate observation can report a mismatch");
            if (source != Source.REGISTRY && p.registry() != null)
                throw new IllegalArgumentException("Registry metadata requires a Registry source");
            if (source == Source.LOCAL && (!p.id().startsWith("L-") || p.id().length() < 3)
                    || source == Source.REGISTRY && (!p.id().startsWith("R-")
                    || p.evidence() != Profile.Evidence.UNKNOWN || !p.tools().isEmpty() || !p.requires().isEmpty()))
                throw new IllegalArgumentException("Source does not support these assertions");
        }
    }

    public UUID serverId() {
        return UUID.nameUUIDFromBytes((source + "/" + name).getBytes(StandardCharsets.UTF_8));
    }

    /** At equal timestamps a withdrawal takes priority. A tombstone is final in this pilot. */
    public boolean supersedes(Instant previous, Status oldStatus) {
        if (oldStatus == Status.DELETED || updatedAt.isBefore(previous)) return false;
        return updatedAt.isAfter(previous) || status == Status.DELETED;
    }
}
