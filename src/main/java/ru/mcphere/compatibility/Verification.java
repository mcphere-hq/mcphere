package ru.mcphere.compatibility;

import java.time.ZoneOffset;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.catalog.Release;

/** Operator observation and the exact single-profile revision inspected. */
public record Verification(String environment, Release revision, Profile tested) {
    public Verification {
        if (!Profile.identifier(environment) || "unknown".equalsIgnoreCase(environment)
                || revision.status() != Release.Status.ACTIVE || revision.profiles().size() != 1)
            throw new IllegalArgumentException("Expected one active profile and a named environment");
        var p = revision.profiles().getFirst();
        if (!p.id().equals(tested.id()) || p.transport() != tested.transport()
                || !p.title().equals(tested.title()) || !p.description().equals(tested.description())
                || !p.category().equals(tested.category()) || !p.target().equals(tested.target()) || tested.transport() == Transport.UNKNOWN
                || tested.auth() == Auth.UNKNOWN || "unknown".equalsIgnoreCase(tested.client())
                || "unknown".equalsIgnoreCase(tested.clientVersion()) || (tested.evidence() != Evidence.TESTED && tested.evidence() != Evidence.MISMATCH)
                || tested.validUntil() == null || tested.checkedAt().isBefore(revision.updatedAt().atZone(ZoneOffset.UTC).toLocalDate())
                || tested.tools().isEmpty() || tested.tools().containsValue(Action.UNKNOWN)
                || tested.requires().isEmpty())
            throw new IllegalArgumentException("Incomplete verification or different delivery");
        if (revision.source() != Release.Source.REGISTRY && (p.auth() != tested.auth()
                || !p.client().equals(tested.client()) || !p.clientVersion().equals(tested.clientVersion())
                || !p.tools().equals(tested.tools()) || !p.requires().equals(tested.requires())))
            throw new IllegalArgumentException("Observation differs from the declared profile");
    }

    public Entry subject() {
        return Entry.of(revision, revision.profiles().getFirst());
    }
}
