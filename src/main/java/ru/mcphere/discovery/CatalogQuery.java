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
                          Map<String,Integer> profileCounts, String nextCursor) {}
    public record Card(UUID serverId, List<Match> profiles, boolean truncated) {}
    public record Comparison(List<Match> profiles, Map<String,List<String>> additionalPermissions) {}
    public static final class Missing extends RuntimeException {
        public Missing() { super("NOT_FOUND"); }
    }

    private final SearchCursors cursors = new SearchCursors(Clock.systemUTC());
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

    public Results search(Map<String,String> params) {
        var fields = new HashMap<>(params);
        String cursor = fields.remove("cursor");
        if (cursor != null && fields.containsKey("offset")) throw new IllegalArgumentException("Mixed pagination");
        return search(Query.from(fields),cursor);
    }

    public Results search(Query q) { return search(q,null); }

    private record Rank(int score, Instant updatedAt, String profileId, String identity) {}
    private static final Comparator<Rank> RANKING = Comparator.comparingInt(Rank::score).reversed()
            .thenComparing(Rank::updatedAt,Comparator.reverseOrder()).thenComparing(Rank::profileId);

    private Rank rank(Match m, Query q) {
        return new Rank(score(m,q.q()),m.updatedAt(),m.profileId(),
                q.group().equals("server") ? m.serverId().toString() : m.profileId());
    }

    private void eligible(Query q, List<String> batch, Consumer<Match> consumer) {
        var server = q.serverId() == null ? null : UUID.fromString(q.serverId());
        var servers = new HashSet<UUID>();
        List<String> ids = q.profileId() == null ? List.of() : List.of(q.profileId());
        if (!batch.isEmpty()) {
            if (q.group().equals("server")) {
                for (String id : batch) servers.add(UUID.fromString(id));
            } else if (q.profileId() == null) ids = batch;
        }
        visit(new Selection(policy.sources(),server,ids,Text.queryWords(q.q()),false,servers), e -> {
            if (!declared(e.profile().registry(),q.declaration())) return;
            var a = resolver.assess(e);
            var p = a.profile();
            if ((!q.client().isBlank() && !q.client().equals(p.client()))
                    || (!q.auth().isBlank() && !q.auth().equalsIgnoreCase(p.auth().name()))
                    || (!q.transport().isBlank() && !q.transport().equalsIgnoreCase(p.transport().name()))
                    || (q.verified() && !a.verified())
                    || (!q.access().isBlank() && !q.access().replace('-', '_').equalsIgnoreCase(a.access().name()))) return;
            consumer.accept(match(e,a));
        });
    }

    public Results search(Query q, String cursor) {
        if (cursor != null) {
            if (q.offset() != 0) throw new IllegalArgumentException("Mixed pagination");
            if (!cursor.equals("start")) return resume(q,cursors.resolve(cursor,q,policy));
        }
        if (!q.q().isEmpty() && Text.queryWords(q.q()).isEmpty())
            return new Results(q.q(), List.of(), 0, null, Map.of(),null);

        if (cursor != null && q.q().isEmpty() && q.access().isEmpty() && q.client().isEmpty()
                && q.transport().isEmpty() && q.auth().isEmpty() && !q.verified()
                && q.serverId() == null && q.profileId() == null && q.declaration().isEmpty()
                && !resolver.hasFileObservations()) {
            Results first = browse(q);
            if (first != null) return first;
        }

        // Only the requested window retains complete profiles. Ordering keys are temporary.
        var best = new TreeMap<Rank,Match>(RANKING);
        int end = q.offset() + q.limit();
        int[] count = {0};
        boolean grouped = q.group().equals("server");
        var winners = new HashMap<UUID,Rank>();
        var counts = new HashMap<UUID,Integer>();
        var ranks = new ArrayList<Rank>();
        eligible(q,List.of(),row -> {
            var key = rank(row,q);
            if (grouped) {
                counts.merge(row.serverId(),1,Integer::sum);
                var previous = winners.get(row.serverId());
                if (previous != null) {
                    if (RANKING.compare(previous,key) <= 0) return;
                    best.remove(previous);
                }
                winners.put(row.serverId(),key);
            } else {
                count[0]++;
                if (cursor != null) ranks.add(key);
            }
            if (cursor != null && Math.max(count[0],counts.size()) > SearchCursors.MAX_RESULTS)
                throw new IllegalArgumentException("Narrow the search");
            best.put(key,row);
            if (best.size() > end) {
                var removed = best.pollLastEntry().getValue();
                if (grouped && cursor == null) winners.remove(removed.serverId());
            }
        });
        int total = grouped ? counts.size() : count[0];
        var page = best.values().stream().skip(q.offset()).toList();
        String next = null;
        if (cursor != null && total > end) {
            if (grouped) ranks.addAll(winners.values());
            ranks.sort(RANKING);
            next = cursors.start(q,policy,ranks.stream().map(Rank::identity).toList());
        }
        Integer offset = cursor == null && total > end && end <= 10000 ? end : null;
        return results(q,page,total,offset,counts,next);
    }

    private Results browse(Query q) {
        boolean grouped = q.group().equals("server");
        var winners = new HashMap<UUID,Rank>();
        var ranks = new ArrayList<Rank>();
        var sources = policy.sources();
        boolean supported = store.visitBrowse(sources,row -> {
            if (!sources.contains(row.source()) || row.status() == Status.DELETED) return;
            var rank = resolver.browseRank(row);
            int score = baseScore(row.status(),rank.verified(),rank.access());
            var key = new Rank(score,row.updatedAt(),row.profileId(),grouped ? row.serverId().toString() : row.profileId());
            if (grouped) winners.merge(row.serverId(),key,(a,b) -> RANKING.compare(a,b) <= 0 ? a : b);
            else ranks.add(key);
            if (Math.max(winners.size(),ranks.size()) > SearchCursors.MAX_RESULTS)
                throw new IllegalArgumentException("Narrow the search");
        });
        if (!supported) return null;
        if (grouped) ranks.addAll(winners.values());
        ranks.sort(RANKING);
        var order = ranks.stream().map(Rank::identity).toList();
        return readPage(q,order,0,index -> cursors.start(q,policy,order,index));
    }

    private Results resume(Query q, SearchCursors.Position position) {
        return readPage(q,position.session().order,position.index(),position.session()::token);
    }

    private Results readPage(Query q, List<String> order, int index, java.util.function.IntFunction<String> next) {
        var page = new ArrayList<Match>();
        var counts = new HashMap<UUID,Integer>();
        boolean grouped = q.group().equals("server");
        // Bound work even if many pending identities were just withdrawn.
        int stop = Math.min(order.size(),index + 1024);
        int batchSize = q.limit();
        while (index < stop && page.size() < q.limit()) {
            int end = Math.min(stop,index + batchSize);
            // Decode packed IDs once for both the database selection and the ordered result.
            var batch = List.copyOf(order.subList(index,end));
            var current = new HashMap<String,Match>();
            eligible(q,batch,row -> {
                if (grouped) counts.merge(row.serverId(),1,Integer::sum);
                current.merge(grouped ? row.serverId().toString() : row.profileId(),row,
                        (a,b) -> RANKING.compare(rank(a,q),rank(b,q)) <= 0 ? a : b);
            });
            for (String id : batch) {
                var match = current.get(id);
                index++;
                if (match != null) page.add(match);
                if (page.size() == q.limit()) break;
            }
            batchSize = Math.min(128,batchSize * 2);
        }
        return results(q,List.copyOf(page),order.size(),null,counts,next.apply(index));
    }

    private Results results(Query q, List<Match> page, int total, Integer offset,
                            Map<UUID,Integer> counts, String cursor) {
        var pageCounts = new LinkedHashMap<String,Integer>();
        if (q.group().equals("server")) for (var row : page)
            pageCounts.put(row.serverId().toString(),counts.get(row.serverId()));
        return new Results(q.q(),page,total,offset,Map.copyOf(pageCounts),cursor);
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
        return exact + baseScore(row.status(),row.verified(),row.access());
    }

    private static int baseScore(Status status, boolean verified, Access access) {
        return (status == Status.ACTIVE ? 10 : 0) + (verified ? 4 : 0) + (access == Access.UNKNOWN ? 0 : 1);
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
