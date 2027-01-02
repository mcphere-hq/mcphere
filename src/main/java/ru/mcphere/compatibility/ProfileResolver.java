package ru.mcphere.compatibility;

import java.time.*;
import java.util.*;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.CatalogStore.BrowseRow;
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

    public boolean hasFileObservations() { return !observations.isEmpty(); }

    private static boolean known(Evidence evidence, Map<String,Action> tools, List<String> requires) {
        return evidence != Evidence.UNKNOWN && !tools.isEmpty() && !requires.isEmpty()
                && !tools.containsValue(Action.UNKNOWN);
    }

    private static Access access(Evidence evidence, Map<String,Action> tools, List<String> requires,
                                 boolean observed, boolean fresh, boolean known) {
        boolean writes = tools.containsValue(Action.WRITE)
                || requires.stream().anyMatch(s -> s.endsWith(".write"));
        boolean reads = known && (observed || evidence == Evidence.PUBLISHER_DOCS) && requires.stream().allMatch(s -> s.endsWith(".read"));
        return writes ? Access.WRITE : reads && fresh ? Access.READ_ONLY : Access.UNKNOWN;
    }

    private boolean fresh(LocalDate checked, LocalDate until) {
        var today = LocalDate.now(clock);
        return !checked.isAfter(today) && until != null && !today.isAfter(until);
    }

    /** Ranking hints only. Reassess the complete entry before rendering it. */
    public record BrowseRank(boolean verified, Access access) {}
    private static final BrowseRank UNREVIEWED = new BrowseRank(false,Access.UNKNOWN);

    public BrowseRank browseRank(BrowseRow row) {
        if (row.approved() != null) {
            var review = assess(row.approved(),row.status(),true);
            return new BrowseRank(review.verified(),review.access());
        }
        var facts = row.facts();
        if (facts == null) return UNREVIEWED;
        boolean known = known(facts.evidence(),facts.tools(),facts.requires());
        return new BrowseRank(false,access(facts.evidence(),facts.tools(),facts.requires(),false,
                fresh(facts.checkedAt(),facts.validUntil()),known));
    }

    public Assessment assess(Entry entry) {
        Profile observed = observations.getOrDefault(entry.revision(), entry.approved());
        Profile p = observed == null ? entry.profile() : observed;
        return assess(p,entry.status(),observed != null);
    }

    private Assessment assess(Profile p, Status status, boolean observed) {
        boolean fresh = fresh(p.checkedAt(),p.validUntil());
        if (observed && p.evidence() == Evidence.MISMATCH) {
            boolean failed = fresh && status == Status.ACTIVE;
            return new Assessment(Access.UNKNOWN, failed ? Reason.VERIFICATION_FAILED
                    : fresh ? Reason.INSUFFICIENT_EVIDENCE : Reason.EVIDENCE_EXPIRED,
                    failed ? VerificationStatus.VERIFICATION_FAILED : VerificationStatus.NOT_VERIFIED, fresh, p);
        }
        boolean known = known(p.evidence(),p.tools(),p.requires());
        var access = access(p.evidence(),p.tools(),p.requires(),observed,fresh,known);
        boolean writes = access == Access.WRITE;
        boolean reads = access == Access.READ_ONLY;
        var reason = writes ? Reason.WRITE_ACCESS_REQUIRED : !fresh && known ? Reason.EVIDENCE_EXPIRED
                : reads ? Reason.READ_ONLY_MATCH : Reason.INSUFFICIENT_EVIDENCE;
        boolean verified = observed && fresh && known && access != Access.UNKNOWN && p.evidence() == Evidence.TESTED
                && status == Status.ACTIVE && p.transport() != Transport.UNKNOWN
                && p.auth() != Auth.UNKNOWN && !"unknown".equals(p.client()) && !"unknown".equals(p.clientVersion());
        return new Assessment(access, reason,
                verified ? VerificationStatus.VERIFIED : VerificationStatus.NOT_VERIFIED, fresh, p);
    }
}
