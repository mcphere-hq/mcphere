package ru.mcphere.discovery;

import java.time.*;
import java.util.*;
import java.util.function.Consumer;
import ru.mcphere.catalog.*;
import ru.mcphere.catalog.CatalogStore.*;
import ru.mcphere.catalog.Profile.*;
import ru.mcphere.catalog.Release.*;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.compatibility.ProfileResolver.*;
import ru.mcphere.configuration.Setup;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.GitHubClaims;

public final class CatalogQuery {
    public record Match(UUID serverId, String name, String version, String profileId, String title,
                        String description, String category, String client, String clientVersion,
                        Transport transport, String target, Auth auth, List<String> tools,
                        List<String> requires, Access access, Reason reason, boolean verified,
                        Source source, Evidence evidence, String reference, LocalDate checkedAt,
                        LocalDate validUntil, Status status, Instant updatedAt, RegistryFacts registry,
                        VerificationStatus verificationStatus, List<GitHubClaims.Claim> publisherClaims) {}
    public record Results(String query, List<Match> matches, int total, Integer nextOffset,
                          Map<String,Integer> profileCounts) {}
    public record Card(UUID serverId, List<Match> profiles, boolean truncated) {}
    public record Comparison(List<Match> profiles, Map<String,List<String>> additionalPermissions) {}
    public static final class Missing extends RuntimeException {
        public Missing() { super("NOT_FOUND"); }
    }

    private final CatalogStore store;
    private final AccessPolicy policy;
    private final ProfileResolver resolver;
    private final Map<String,GitHubClaims.Binding> bindings;

    public CatalogQuery(CatalogStore store, AccessPolicy policy, ProfileResolver resolver) {
        this(store, policy, resolver, List.of());
    }

    public CatalogQuery(CatalogStore store, AccessPolicy policy, ProfileResolver resolver,
                        List<GitHubClaims.Binding> reviews) {
        var index = new HashMap<String,GitHubClaims.Binding>();
        for (var review : reviews) {
            if (index.putIfAbsent(review.profileId(), review) != null) {
                throw new IllegalArgumentException("Duplicate GitHub review");
            }
        }
        bindings = Map.copyOf(index);
        this.store = store;
        this.policy = policy;
        this.resolver = resolver;
    }

    private void visit(Selection selection, Consumer<Entry> consumer) {
        store.visit(selection, row -> {
            if (selection.accepts(row)) consumer.accept(row);
        });
    }

    public Results search(Query q) {
        var words = Text.queryWords(q.q());
        if (!q.q().isEmpty() && words.isEmpty()) return new Results(q.q(), List.of(), 0, null, Map.of());
        var order = Comparator.<Match>comparingInt(m -> score(m, q.q())).reversed()
                .thenComparing(Match::updatedAt, Comparator.reverseOrder()).thenComparing(Match::profileId);
        // Retain full profiles only for the requested window. Counts cover every matching server.
        var best = new TreeSet<>(order);
        int end = q.offset() + q.limit();
        int[] count = {0};
        boolean grouped = q.group().equals("server");
        var winners = new HashMap<UUID,Match>();
        var counts = new HashMap<UUID,Integer>();
        var server = q.serverId() == null ? null : UUID.fromString(q.serverId());
        List<String> ids = q.profileId() == null ? List.of() : List.of(q.profileId());
        visit(new Selection(policy.sources(),server,ids,words), e -> {
            if (!declared(e.profile().registry(),q.declaration())) return;
            var a = resolver.assess(e);
            var p = a.profile();
            if ((!q.client().isBlank() && !q.client().equals(p.client()))
                    || (!q.auth().isBlank() && !q.auth().equalsIgnoreCase(p.auth().name()))
                    || (!q.transport().isBlank() && !q.transport().equalsIgnoreCase(p.transport().name()))
                    || (q.verified() && !a.verified())
                    || (!q.access().isBlank() && !q.access().replace('-', '_').equalsIgnoreCase(a.access().name()))) return;
            var row = match(e,a);
            if (grouped) {
                counts.merge(row.serverId(),1,Integer::sum);
                var previous = winners.get(row.serverId());
                if (previous != null) {
                    if (order.compare(previous,row) <= 0) return;
                    best.remove(previous);
                }
                winners.put(row.serverId(),row);
            } else {
                count[0]++;
            }
            best.add(row);
            if (best.size() > end) {
                var removed = best.pollLast();
                if (grouped) winners.remove(removed.serverId());
            }
        });
        int total = grouped ? counts.size() : count[0];
        var page = best.stream().skip(q.offset()).toList();
        var pageCounts = new LinkedHashMap<String,Integer>();
        if (grouped) for (var row : page)
            pageCounts.put(row.serverId().toString(),counts.get(row.serverId()));
        return new Results(q.q(),page,total,total > end && end <= 10000 ? end : null,Map.copyOf(pageCounts));
    }

    private static boolean declared(RegistryFacts facts, String filter) {
        if (filter.isEmpty()) return true;
        if (facts == null) return false;
        return switch (filter) {
            case "secret" -> facts.secret() != RegistryFacts.Secret.UNSPECIFIED;
            case "required-secret" -> facts.secret() == RegistryFacts.Secret.REQUIRED;
            case "github" -> facts.githubRepository() != null;
            case "package" -> facts.packageRegistry() != null;
            default -> false;
        };
    }

    private int score(Match row, String text) {
        int exact = row.tools().stream().anyMatch(t -> t.equalsIgnoreCase(text))
                || row.name().equalsIgnoreCase(text) || row.target().equalsIgnoreCase(text) ? 100 : 0;
        return exact + (row.status() == Status.ACTIVE ? 10 : 0) + (row.verified() ? 4 : 0)
                + (row.access() == Access.UNKNOWN ? 0 : 1);
    }

    public Card server(String id) {
        var serverId = UUID.fromString(id);
        var matches = new ArrayList<Match>();
        visit(new Selection(policy.sources(),serverId,List.of(),List.of(),true), e -> {
            if (matches.size() < 51) matches.add(match(e, resolver.assess(e)));
        });
        if (matches.isEmpty()) throw new Missing();
        return new Card(serverId, matches.stream().limit(50).toList(), matches.size() > 50);
    }

    public Comparison compare(List<String> ids) {
        if (ids == null || ids.size() < 2 || ids.size() > 3 || new HashSet<>(ids).size() != ids.size())
            throw new IllegalArgumentException("Select 2 or 3 distinct profiles");
        var rows = profiles(ids).stream().map(e -> match(e, resolver.assess(e))).toList();
        var diff = new LinkedHashMap<String,List<String>>();
        for (var m : rows) diff.put(m.profileId(), m.requires().stream()
                .filter(p -> !rows.getFirst().requires().contains(p)).toList());
        return new Comparison(rows, diff);
    }

    public record ReviewDraft(String environment, Release revision, Profile tested) {}

    /** A draft contains only publisher data. It cannot pass Verification validation as downloaded. */
    public List<ReviewDraft> reviewDraft(String id, String updatedAt) {
        if (!Profile.identifier(id) || updatedAt == null) throw new IllegalArgumentException("Invalid revision");
        var entry = profiles(List.of(id)).getFirst();
        if (entry.source() != Source.REGISTRY || entry.status() != Status.ACTIVE
                || entry.profile().transport() == Transport.UNKNOWN
                || !entry.updatedAt().toString().equals(updatedAt)) throw new Missing();
        var revision = new Release(entry.source(),entry.name(),entry.version(),
                entry.updatedAt(),entry.status(),List.of(entry.profile()));
        return List.of(new ReviewDraft("",revision,entry.profile()));
    }

    public Setup setup(String id, String client, String updatedAt) {
        if (!Profile.identifier(client) || !Profile.identifier(id)) throw new IllegalArgumentException("Missing client or profile");
        var entry = profiles(List.of(id)).getFirst();
        if (!entry.updatedAt().toString().equals(updatedAt)) {
            return Setup.refresh(id, client);
        }
        return Setup.resolve(entry, resolver.assess(entry), client.toLowerCase(Locale.ROOT));
    }

    private List<Entry> profiles(List<String> ids) {
        if (!ids.stream().allMatch(Profile::identifier)) throw new IllegalArgumentException("Invalid profile");
        Map<String,Entry> rows = new HashMap<>();
        visit(new Selection(policy.sources(),null,ids,List.of()), e -> rows.put(e.profile().id(), e));
        if (rows.size() != ids.size()) throw new Missing();
        return ids.stream().map(rows::get).toList();
    }

    private Match match(Entry e, Assessment a) {
        var p = a.profile();
        var binding = bindings.get(p.id());
        return new Match(e.serverId(), e.name(), e.version(), p.id(), p.title(), p.description(),
                p.category(), p.client(), p.clientVersion(), p.transport(), p.target(), p.auth(),
                List.copyOf(p.tools().keySet()), p.requires(), a.access(), a.reason(), a.verified(), e.source(),
                p.evidence(), p.reference(), p.checkedAt(), p.validUntil(), e.status(), e.updatedAt(), e.profile().registry(),
                a.verificationStatus(), binding == null ? List.of() : binding.claims(e));
    }
}
