package ru.mcphere.compatibility;

import java.time.*;
import java.util.*;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.catalog.Release.Status;

public final class ProfileResolver {
    public enum Access { READ_ONLY, WRITE, UNKNOWN }
    public enum VerificationStatus { NOT_VERIFIED, VERIFIED, VERIFICATION_FAILED }
    public enum Reason { VERIFICATION_FAILED, READ_ONLY_MATCH, WRITE_ACCESS_REQUIRED, INSUFFICIENT_EVIDENCE, EVIDENCE_EXPIRED }
    public record Assessment(Access access, Reason reason, VerificationStatus verificationStatus,
                             boolean current, Profile profile) {
        public boolean verified() {
            return verificationStatus == VerificationStatus.VERIFIED;
        }
    }
    private final Clock clock;
    private final Map<Entry, Profile> observations;

    public ProfileResolver(Clock clock) { this(clock, "", List.of()); }

    public ProfileResolver(Clock clock, String environment, List<Verification> records) {
        this.clock = clock;
        var index = new HashMap<Entry, Profile>();
        for (var record : records) {
            if (!environment.equals(record.environment())) continue;
            if (index.putIfAbsent(record.subject(), record.tested()) != null)
                throw new IllegalArgumentException("Duplicate verification");
        }
        observations = Map.copyOf(index);
    }

    public boolean hasFileObservation(Entry entry) {
        return observations.containsKey(entry.revision());
    }

    public Assessment assess(Entry entry) {
        Profile observed = observations.getOrDefault(entry.revision(), entry.approved());
        Profile p = observed == null ? entry.profile() : observed;
        var today = LocalDate.now(clock);
        boolean fresh = !p.checkedAt().isAfter(today) && p.validUntil() != null && !today.isAfter(p.validUntil());
        if (observed != null && p.evidence() == Evidence.MISMATCH) {
            boolean failed = fresh && entry.status() == Status.ACTIVE;
            return new Assessment(Access.UNKNOWN, failed ? Reason.VERIFICATION_FAILED
                    : fresh ? Reason.INSUFFICIENT_EVIDENCE : Reason.EVIDENCE_EXPIRED,
                    failed ? VerificationStatus.VERIFICATION_FAILED : VerificationStatus.NOT_VERIFIED, fresh, p);
        }
        boolean known = p.evidence() != Evidence.UNKNOWN && !p.tools().isEmpty() && !p.requires().isEmpty()
                && !p.tools().containsValue(Action.UNKNOWN);
        boolean writes = p.tools().containsValue(Action.WRITE)
                || p.requires().stream().anyMatch(s -> s.endsWith(".write"));
        boolean reads = known && (observed != null || p.evidence() == Evidence.PUBLISHER_DOCS) && p.requires().stream().allMatch(s -> s.endsWith(".read"));
        var access = writes ? Access.WRITE : reads && fresh ? Access.READ_ONLY : Access.UNKNOWN;
        var reason = writes ? Reason.WRITE_ACCESS_REQUIRED : !fresh && known ? Reason.EVIDENCE_EXPIRED
                : reads ? Reason.READ_ONLY_MATCH : Reason.INSUFFICIENT_EVIDENCE;
        boolean verified = observed != null && fresh && known && access != Access.UNKNOWN && p.evidence() == Evidence.TESTED
                && entry.status() == Status.ACTIVE && p.transport() != Transport.UNKNOWN
                && p.auth() != Auth.UNKNOWN && !"unknown".equals(p.client()) && !"unknown".equals(p.clientVersion());
        return new Assessment(access, reason,
                verified ? VerificationStatus.VERIFIED : VerificationStatus.NOT_VERIFIED, fresh, p);
    }
}
