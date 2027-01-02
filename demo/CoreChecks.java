package demo;

import java.time.*;
import java.util.*;
import ru.mcphere.catalog.*;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.*;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.*;
import static ru.mcphere.catalog.Release.*;

public final class CoreChecks {
    private static int n;
    private static final Clock NOW = Clock.fixed(Instant.parse("2026-12-31T12:00:00Z"), ZoneOffset.UTC);
    private static void test(boolean condition, String title) {
        if (!condition) throw new AssertionError(title);
        System.out.println("ok " + (++n) + " - " + title);
    }
    private static void fails(Class<? extends RuntimeException> type, Runnable action, String title) {
        try { action.run(); } catch (RuntimeException e) { test(type.isInstance(e),title); return; }
        throw new AssertionError(title);
    }
    private static List<String> ids(CatalogQuery c, Map<String,String> args) {
        return c.search(Query.from(args)).matches().stream().map(CatalogQuery.Match::profileId).toList();
    }
    private static CatalogQuery service(MemoryStore db, boolean publicOnly, Clock clock) {
        return new CatalogQuery(db,new AccessPolicy(publicOnly),new ProfileResolver(clock, "demo", Samples.verifications("demo")));
    }
    private static void publisherClaims() {
        var row = Map.of("server", Map.of("name", "org.test/docs", "version", "1.0",
                "description", "Verified read-only document search",
                "repository", Map.of("source", "github", "url", "https://github.com/example/docs"),
                "remotes", List.of(Map.of("type", "streamable-http", "url", "https://example.org/mcp"))),
                "_meta", Map.of("io.modelcontextprotocol.registry/official",
                        Map.of("status", "active", "updatedAt", "2026-12-30T00:00:00Z")));
        var releases = RegistryPage.parse(Map.of("servers", List.of(row), "metadata", Map.of())).releases();
        var db = new MemoryStore();
        db.apply(releases);
        var catalog = service(db, true, NOW);
        var profile = releases.getFirst().profiles().getFirst();
        test("example/docs".equals(profile.registry().githubRepository())
                && ids(catalog, Map.of()).equals(List.of(profile.id())), "publisher profile is discoverable");
        test(ids(catalog, Map.of("access", "read-only")).isEmpty()
                && ids(catalog, Map.of("verified", "true")).isEmpty(), "publisher text cannot grant read-only or verified");

        var pin = new GitHubReadme.Revision(12, "example/docs", "v1.0", "a".repeat(40));
        var source = new GitHubReadme(pin, "etag-1", false, "# Example\r\n\r\nRead-only search.\r\n");
        test(source.citation(pin, 3).orElseThrow().toString().equals(
                "https://github.com/example/docs/blob/" + "a".repeat(40) + "/README.md#L3"),
                "README citation preserves blank lines and pins the commit");
        var changed = new GitHubReadme.Revision(12, "example/docs", "v1.0", "b".repeat(40));
        var replaced = new GitHubReadme.Revision(13, "example/docs", "v1.0", "a".repeat(40));
        test(source.citation(changed, 3).isEmpty() && source.citation(replaced, 3).isEmpty(),
                "changed tag target or repository identity invalidates citations");
        test(source.citation(pin, 0).isEmpty() && source.citation(pin, 2).isEmpty()
                && source.citation(pin, 4).isEmpty(), "missing or blank lines cannot support a claim");
        fails(IllegalArgumentException.class,
                () -> new GitHubReadme.Revision(12, "example/docs", "v1.0", "main"), "reject mutable source ref");
    }

    private static void outcomes() {
        var record = Samples.verifications("demo").getFirst();
        var p = record.tested();
        var mismatch = new Profile(p.id(), p.title(), p.description(), p.category(), p.transport(), p.target(),
                p.auth(), p.client(), p.clientVersion(), p.tools(), p.requires(), Profile.Evidence.MISMATCH,
                p.reference(), p.checkedAt(), p.validUntil());
        var failed = new ru.mcphere.compatibility.Verification("demo", record.revision(), mismatch);
        var db = new MemoryStore();
        db.apply(Samples.releases());
        var service = new CatalogQuery(db, new AccessPolicy(false), new ProfileResolver(NOW, "demo", List.of(failed)));
        var card = service.server(record.subject().serverId().toString());
        var a = card.profiles().stream().filter(m -> m.profileId().equals(p.id())).findFirst().orElseThrow();
        test(!a.verified() && a.verificationStatus() == ProfileResolver.VerificationStatus.VERIFICATION_FAILED
                && a.access() == ProfileResolver.Access.UNKNOWN, "explicit mismatch blocks read access");
        test(!ids(service, Map.of("access", "read-only")).contains(p.id())
                && !ids(service, Map.of("verified", "true")).contains(p.id()), "failed profile excluded");
        var setup = service.setup(p.id(), "vscode", a.updatedAt().toString());
        test(setup.reason().equals("VERIFICATION_FAILED") && setup.configuration().isEmpty(), "failed setup blocked");
        test(service.compare(List.of("A","B")).profiles().getFirst().equals(a), "comparison preserves failure");
        var other = new ProfileResolver(NOW, "other", List.of(failed));
        var later = new ProfileResolver(Clock.offset(NOW, Duration.ofDays(4000)), "demo", List.of(failed));
        test(other.assess(record.subject()).verificationStatus() == ProfileResolver.VerificationStatus.NOT_VERIFIED
                && later.assess(record.subject()).verificationStatus() == ProfileResolver.VerificationStatus.NOT_VERIFIED,
                "foreign and expired observations are not failures");
        var original = record.revision();
        db.apply(List.of(new Release(original.source(), original.name(), original.version(),
                original.updatedAt().plusSeconds(1), original.status(), original.profiles())));
        test(service.server(a.serverId().toString()).profiles().getFirst().verificationStatus()
                == ProfileResolver.VerificationStatus.NOT_VERIFIED, "new revision clears failure");
    }

    public static void main(String[] args) {
        outcomes();
        publisherClaims();
        var db = new MemoryStore();
        var c = service(db,false,NOW);
        var all = Samples.releases();
        var doc = all.getFirst();
        String revision = doc.updatedAt().toString();
        test(db.apply(all)==5 && db.apply(all)==0, "idempotent import");
        test(ids(c,Map.of("q","поиск по документам")).equals(List.of("A","B")), "two profiles, one release");
        test(ids(c,Map.of("q","поиск по документам","access","read-only")).equals(List.of("A")), "Russian read-only");
        test(ids(c,Map.of("q","document search","access","read-only")).equals(List.of("A")), "English read-only");
        test(ids(c,Map.of("q","edit_document")).equals(List.of("B")), "exact tool");
        test(ids(c, Map.of("q","database schema")).equals(List.of("D")), "English synonyms");
        test(ids(c, Map.of("q","ошибки в логах сервиса")).equals(List.of("C")), "Russian inflections");
        test(ids(c, Map.of("q","edit pages","access","read-only")).isEmpty(), "expanded write blocked");
        test(ids(c, Map.of("q","search emails by subject","access","read-only")).isEmpty(), "expanded unknown blocked");
        test(ids(c, Map.of("q","application logs","client","vscode")).isEmpty(), "expanded client restriction");
        test(ids(c, Map.of("q","database unrelated")).isEmpty(), "retain unmatched term");
        test(ids(c,Map.of("q","почта","access","read-only")).isEmpty(), "unknown is not read-only");
        test(ids(c,Map.of("access","unknown")).equals(List.of("F")), "unknown displayed");
        test(ids(c,Map.of("transport","stdio","client","vscode")).equals(List.of("D")), "transport and client");
        test(ids(c,Map.of("verified","true","access","read-only")).equals(List.of("A")), "verified subset");
        test(ids(c,Map.of("q","таблицы","verified","true")).isEmpty(), "documentation is not a test");
        test(ids(c,Map.of("q","несуществующий")).isEmpty(), "no automatic broadening");
        test(ids(c,Map.of("limit","1","offset","1")).equals(List.of("B")), "stable order");
        test(c.compare(List.of("A","B")).additionalPermissions().get("B").equals(List.of("documents.write")), "extra grant");
        test(c.setup("A","vscode",revision).mode().equals("PREVIEW"), "allowlisted preview");
        test(c.setup("A","desktop",revision).configuration().isEmpty(), "unsupported client");
        test(c.setup("B","vscode",revision).configuration().isEmpty(), "no automatic OAuth template");
        fails(IllegalArgumentException.class, () -> c.compare(List.of("A","A")), "duplicate comparison");
        fails(IllegalArgumentException.class, () -> Query.from(Map.of("access","read")), "unknown filter");
        fails(IllegalArgumentException.class, () -> Query.from(Map.of("limit","500")), "page bound");
        fails(IllegalArgumentException.class, () -> Query.from(Map.of("admin","true")), "unknown parameter");
        test(!Profile.safeUrl("https://a:b@host/key") && !Profile.safeUrl("javascript:alert(1)")
                && !Profile.safeUrl("https://host/path?token=abc"), "no credentials, query strings or active links");
        var expired = service(db,false,Clock.offset(NOW,Duration.ofDays(4000)));
        test(ids(expired,Map.of("access","read-only")).isEmpty()
            && expired.setup("A","vscode",revision).configuration().isEmpty(), "expiry blocks endorsement");
        var grouped = c.search(Query.from(Map.of("group","server","limit","1")));
        var second = c.search(Query.from(Map.of("group","server","offset","1","limit","1")));
        test(grouped.total()==5 && grouped.nextOffset()==1 && second.total()==5
                && !grouped.matches().getFirst().serverId().equals(second.matches().getFirst().serverId()),
                "paginate servers after grouping");
        var filtered = c.search(Query.from(Map.of("group","server","access","write","q","document")));
        test(filtered.matches().getFirst().profileId().equals("B") && filtered.profileCounts().get(doc.serverId().toString())==1,
                "filter before selecting representative");
        var pub = service(db,true,NOW);
        test(pub.search(Query.from(Map.of("serverId",doc.serverId().toString(),"group","server"))).profileCounts().isEmpty(),
                "hidden server has no group counts");
        test(ids(pub,Map.of()).isEmpty(), "public scope excludes sample and local rows");
        fails(CatalogQuery.Missing.class, () -> pub.setup("A","vscode",revision), "direct ID respects scope");
        fails(CatalogQuery.Missing.class, () -> pub.compare(List.of("A","B")), "comparison respects scope");
        var version = new Release(Source.DEMO,doc.name(),"2.0",doc.updatedAt(),Status.ACTIVE,doc.profiles());
        fails(IllegalArgumentException.class, () -> db.apply(List.of(version)), "profile IDs cannot alias live versions");
        var deprecated = new Release(doc.source(),doc.name(),doc.version(),doc.updatedAt().plusSeconds(5),
                Status.DEPRECATED,doc.profiles());
        test(db.apply(List.of(deprecated))==1 && c.setup("A","vscode",deprecated.updatedAt().toString()).reason().equals("DEPRECATED"), "deprecation");
        var stale = c.setup("A","vscode",revision);
        test(stale.configuration().isEmpty() && stale.reason().equals("REFRESH_REQUIRED"), "revision changed");
        var gone = new Release(doc.source(),doc.name(),doc.version(),deprecated.updatedAt(),Status.DELETED,List.of());
        test(db.apply(List.of(gone))==1 && db.apply(all)==0 && db.apply(List.of(deprecated))==0,"withdrawal wins and persists");
        test(ids(c,Map.of("q","document")).isEmpty(), "withdrawn search");
        fails(CatalogQuery.Missing.class, () -> c.server(doc.serverId().toString()), "withdrawn direct lookup");
        fails(CatalogQuery.Missing.class, () -> c.setup("A","vscode",revision), "withdrawn setup");
        fails(CatalogQuery.Missing.class, () -> c.compare(List.of("A","B")), "withdrawn comparison");
        var url = RegistryPage.uri(Instant.parse("2026-12-31T00:05:00Z"),"x/y+=&");
        test(url.toString().endsWith("updated_since=2026-12-31T00%3A00%3A00Z&cursor=x%2Fy%2B%3D%26"),"stable watermark and opaque cursor");
        var row = Map.of("server",Map.of("name","org.test/server","version","v1","title","Registry demo",
                    "remotes",List.of(Map.of("type","streamable-http","url","https://example.invalid/mcp?token=secret"))),
                "_meta",Map.of("io.modelcontextprotocol.registry/official",
                    Map.of("status","active","updatedAt","2026-12-29T00:00:00Z")));
        var page = RegistryPage.parse(Map.of("servers",List.of(row),"metadata",Map.of("nextCursor","opaque==")));
        test(db.apply(page.releases())==1 && db.apply(page.releases())==0 && "opaque==".equals(page.next()),"page replay");
        var r = pub.search(Query.from(Map.of())).matches().getFirst();
        test(r.target().equals("unknown") && r.reason().name().equals("INSUFFICIENT_EVIDENCE")
             && ids(pub,Map.of("access","read-only")).isEmpty(),"registry cannot assert access or leak URL credentials");
        fails(IllegalArgumentException.class, () -> RegistryPage.parse(Map.of("servers",List.of(Map.of()),"metadata",Map.of())),
                "bad page fails closed");
        var result = DemoMcp.handle(c,"""
             {"jsonrpc":"2.0","id":1,"method":"tools/call","params":{"name":"get_setup","arguments":{"id":"A","client":"vscode"}}}
             """);
        test(WireJson.encode(result).contains("NOT_FOUND"),"MCP withdrawal");
        fails(IllegalArgumentException.class, () -> db.apply(List.of(version)), "retired ID cannot be rebound");
        try {
            var local = new MemoryStore();
            var service = service(local,false,NOW);
            var active = LocalFile.load(java.nio.file.Path.of("examples/local.json"));
            var removed = LocalFile.load(java.nio.file.Path.of("examples/withdraw.json"));
            test(local.apply(active)==1 && local.apply(active)==0,"file import and replay");
            test(ids(service,Map.of("q","знаний","access","read-only")).equals(List.of("L-wiki-v1")),"local lookup");
            test(ids(service(local,true,NOW),Map.of()).isEmpty(),"local content excluded from public mode");
            test(local.apply(removed)==1 && local.apply(active)==0 && ids(service,Map.of()).isEmpty(),"offline withdrawal");
        } catch (java.io.IOException ex) { throw new AssertionError(ex); }
        System.out.println(n + " checks passed");
    }
}
