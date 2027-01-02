package ru.mcphere;

import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.junit.jupiter.params.ParameterizedTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.*;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.discovery.CatalogQuery.Match;
import ru.mcphere.discovery.Query;
import ru.mcphere.identity.AccessPolicy;

import static org.junit.jupiter.api.Assertions.*;

/** Compare live cursor and offset searches against the same PostgreSQL mutations. */
@Testcontainers
@SpringBootTest(properties={"mcphere.samples=false","mcphere.registry.enabled=false"})
class PaginationIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }

    @Autowired CatalogImport writer;
    @Autowired CatalogStore store;

    private static final Instant START = Instant.parse("2027-01-02T00:00:00Z");
    private static final AccessPolicy LOCAL = new AccessPolicy(false, false);
    private static final AccessPolicy PUBLIC = new AccessPolicy(true);
    private static final int SIZE = 2;

    private CatalogQuery catalog(AccessPolicy policy) {
        return new CatalogQuery(store, policy, new ProfileResolver(Clock.fixed(START, ZoneOffset.UTC)));
    }

    static Release release(String name, long revision, String... ids) {
        var date = LocalDate.of(2027,1,1);
        var profiles = Arrays.stream(ids).map(id -> {
            boolean write = id.equals("F") && revision > 0;
            return new Profile("L-"+id,"Boundary","Synthetic entry","test",Profile.Transport.HTTP,
                    "https://example.org/mcp",Profile.Auth.NONE,"desktop","1",
                    Map.of("documents",write ? Profile.Action.WRITE : Profile.Action.READ),
                    List.of(write ? "documents.write" : "documents.read"), Profile.Evidence.PUBLISHER_DOCS,
                    "https://example.org/docs",date,date.plusDays(10));
        }).toList();
        return new Release(Release.Source.LOCAL,"test/"+name,"1",START.plusSeconds(revision),
                profiles.isEmpty() ? Release.Status.DELETED : Release.Status.ACTIVE,profiles);
    }

    private static Map<String,String> params(String group, int offset, int limit) {
        return Map.of("q","boundary","group",group,"access","read-only",
                "limit",Integer.toString(limit),"offset",Integer.toString(offset));
    }

    private static List<String> ids(List<Match> rows) {
        return rows.stream().map(Match::profileId).toList();
    }

    // One fetch provides the complete oracle for this fixture only. Fail if the fixture outgrows it.
    private Map<String,Match> current(Map<String,String> request, AccessPolicy scope) {
        var fields = new HashMap<>(request);
        fields.put("limit","50");
        var result = catalog(scope).search(Query.from(fields));
        assertEquals(result.total(),result.matches().size());
        var rows = new LinkedHashMap<String,Match>();
        for (var m : result.matches()) {
            var key = "server".equals(request.get("group")) ? m.serverId().toString() : m.profileId();
            assertNull(rows.put(key,m));
        }
        return rows;
    }

    @Transactional
    @ParameterizedTest
    @ValueSource(strings={"profile","server"})
    void compareTraversalDuringUpdates(String group) {
        for (String id : List.of("H","C","A","F","E","D","B","G","I"))
            writer.apply(List.of(release(id,0,id)));
        writer.apply(List.of(release("J",0,"J","K")));
        writer.apply(List.of(release("gone",0,"00")));
        writer.apply(List.of(release("gone",1)));
        var request = params(group,0,SIZE);
        var query = catalog(LOCAL);
        var initial = ids(List.copyOf(current(request,LOCAL).values()));
        var expected = new ArrayList<>(List.of("L-A","L-B","L-C","L-D","L-E","L-F","L-G","L-H","L-I","L-J"));
        if (group.equals("profile")) expected.add("L-K");
        assertEquals(expected,initial);
        var first = query.search(Query.from(request),"start");
        assertEquals(List.of("L-A","L-B"),ids(first.matches()));
        assertEquals(first.matches(),query.search(Query.from(request)).matches());
        assertEquals(0,catalog(PUBLIC).search(Query.from(request)).total());
        assertThrows(CatalogQuery.Missing.class,()->catalog(PUBLIC).server(release("A",0,"A").serverId().toString()));

        writer.apply(List.of(release("X",1,"X")));
        var second = query.search(Query.from(request),first.nextCursor());
        assertEquals(List.of("L-C","L-D"),ids(second.matches()));
        assertEquals(List.of("L-B","L-C"),ids(query.search(Query.from(params(group,2,SIZE))).matches()));

        // Remove two seen rows plus a pending row, revoke read-only, promote H and replace J with K.
        writer.apply(List.of(release("A",2),release("B",2),release("E",2),release("F",2,"F"),
                release("H",2,"H"),release("J",2,"K")));
        var third = query.search(Query.from(request),second.nextCursor());
        assertEquals(List.of("L-G","L-H"),ids(third.matches()));
        var last = query.search(Query.from(request),third.nextCursor());
        assertEquals(List.of("L-I","L-K"),ids(last.matches()));
        assertEquals(START.plusSeconds(2),third.matches().getLast().updatedAt());
        assertEquals(START.plusSeconds(2),last.matches().getLast().updatedAt());
        assertNull(last.nextCursor());
        var offset = new ArrayList<String>();
        for (Integer n=4; n!=null;) {
            var page = query.search(Query.from(params(group,n,SIZE)));
            offset.addAll(ids(page.matches()));
            n = page.nextOffset();
        }
        assertEquals(List.of("L-D","L-G","L-I"),offset);
        assertTrue(query.search(Query.from(Map.of("profileId","L-E"))).matches().isEmpty());
        assertTrue(query.search(Query.from(Map.of("profileId","L-F","access","read-only"))).matches().isEmpty());
        assertThrows(IllegalArgumentException.class,()->catalog(PUBLIC).search(Query.from(request),first.nextCursor()));
        assertThrows(IllegalArgumentException.class,()->query.search(Query.from(request),"broken"));
        assertThrows(IllegalArgumentException.class,()->query.search(Query.from(request),UUID.randomUUID().toString()));
        assertThrows(IllegalArgumentException.class,()->query.search(Query.from(params(group,1,SIZE)),first.nextCursor()));
        assertEquals(List.of("L-C","L-D"),ids(query.search(Query.from(request),first.nextCursor()).matches()));
        for (var field : List.of("access","q","group","limit")) {
            var changed = new HashMap<>(request);
            changed.put(field,switch(field) {
                case "access" -> "write";
                case "group" -> group.equals("server") ? "profile" : "server";
                case "limit" -> "3";
                default -> "other";
            });
            assertThrows(IllegalArgumentException.class,()->query.search(Query.from(changed),first.nextCursor()));
        }
    }

    @Transactional
    @ParameterizedTest
    @ValueSource(strings={"profile","server"})
    void withdrawalBeforeBoundarySkipsAnUnchangedRow(String group) {
        for (String id : List.of("A","B","C","D","E"))
            writer.apply(List.of(release(id,0,id)));
        var request = params(group,0,SIZE);
        var query = catalog(LOCAL);
        var first = query.search(Query.from(request),"start");
        assertEquals(List.of("L-A","L-B"),ids(first.matches()));
        writer.apply(List.of(release("A",1)));
        assertEquals(List.of("L-D","L-E"),ids(catalog(LOCAL).search(Query.from(params(group,2,SIZE))).matches()));
        assertEquals(List.of("L-C","L-D"),ids(query.search(Query.from(request),first.nextCursor()).matches()));
    }

    @Test
    @Transactional
    void continuationDoesNotSkipUnusedRowsFromARefillBatch() {
        for (String id : List.of("A","B","C","D","E","F","G"))
            writer.apply(List.of(release(id,0,id)));
        var query = catalog(LOCAL);
        var request = Query.from(params("profile",0,SIZE));
        var first = query.search(request,"start");
        writer.apply(List.of(release("C",1)));
        var second = query.search(request,first.nextCursor());
        assertEquals(List.of("L-D","L-E"),ids(second.matches()));
        assertEquals(List.of("L-F","L-G"),ids(query.search(request,second.nextCursor()).matches()));
    }

    static Release registrySeed() {
        var p = new Profile("R-seed","Boundary","Synthetic entry","test",Profile.Transport.HTTP,
                "https://example.org/mcp",Profile.Auth.NONE,"desktop","1",Map.of(),List.of(),
                Profile.Evidence.UNKNOWN,"https://example.org/docs",LocalDate.of(2027,1,1),null);
        return new Release(Release.Source.REGISTRY,"test/registry","1",START,Release.Status.ACTIVE,List.of(p));
    }

    @Transactional
    @ParameterizedTest
    @ValueSource(strings={"profile","server"})
    void compactBrowseMatchesFullSearch(String group, @Autowired JdbcTemplate db) {
        writer.apply(List.of(registrySeed(),release("A",0,"A","B"),release("F",1,"F"),
                release("gone",0,"00"),release("gone",1)));
        var request = Query.from(Map.of("group",group,"limit","2"));
        var browse = catalog(LOCAL);
        var first = browse.search(request,"start");
        assertEquals(browse.search(request).matches(),first.matches());
        assertEquals(browse.search(request).profileCounts(),first.profileCounts());
        assertEquals(group.equals("server") ? 3 : 4,first.total());
        assertEquals(List.of("R-seed"),ids(catalog(PUBLIC).search(request,"start").matches()));
        writer.apply(List.of(new Release(Release.Source.REGISTRY,"test/registry","1",
                START.plusSeconds(1),Release.Status.DELETED,List.of())));
        var second = browse.search(request,first.nextCursor());
        assertEquals(group.equals("server") ? List.of() : List.of("L-B"),ids(second.matches()));
        assertNull(second.nextCursor());
        db.execute("""
            INSERT INTO evidence_review
            SELECT gen_random_uuid(),'','L-B',observed_at,
                jsonb_build_object('environment','','tested',payload || '{"evidence":"TESTED"}'::jsonb),'ACTIVE'
            FROM profile_revision WHERE profile_id='L-B'
            """);
        for (int days : List.of(0,20)) {
            var clock = Clock.fixed(START.plus(Duration.ofDays(days)),ZoneOffset.UTC);
            var service = new CatalogQuery(store,LOCAL,new ProfileResolver(clock));
            var expected = service.search(request);
            var actual = service.search(request,"start");
            assertEquals(expected.matches(),actual.matches());
            assertEquals(expected.profileCounts(),actual.profileCounts());
            assertEquals(expected.total(),actual.total());
            assertEquals(days==0,actual.matches().getFirst().verified());
        }
    }

    /** Opt-in baseline, isolated from the correctness fixtures by transaction rollback. */
    @Test
    @Transactional
    @EnabledIfSystemProperty(named="pagination.measure",matches="true")
    void measureOffset(@Autowired JdbcTemplate db) throws Exception {
        writer.apply(List.of(release("seed",0,"seed")));
        db.execute("""
            INSERT INTO catalog_server
            SELECT md5(i::text)::uuid,'LOCAL','bench/'||i FROM generate_series(1,3000) i
            """);
        db.execute("""
            INSERT INTO catalog_release(server_id,version,updated_at,status)
            SELECT server_id,'1','2027-01-02','ACTIVE' FROM catalog_server WHERE name LIKE 'bench/%'
            """);
        db.execute("""
            INSERT INTO profile_owner(profile_id,server_id,version)
            SELECT 'L-bench-'||i,md5(((i-1)/4+1)::text)::uuid,'1' FROM generate_series(1,12000) i
            """);
        db.execute("""
            INSERT INTO profile_revision(profile_id,server_id,version,observed_at,payload,search_text)
            SELECT o.profile_id,o.server_id,o.version,'2027-01-02',
                   p.payload || jsonb_build_object('id',o.profile_id,'title',t.title),lower(t.title)
            FROM profile_owner o CROSS JOIN profile_revision p
            CROSS JOIN LATERAL (SELECT CASE WHEN split_part(o.profile_id,'-',3)::int % 100=0
                             THEN 'Needle' ELSE 'Boundary' END AS title) t
            WHERE o.profile_id LIKE 'L-bench-%' AND p.profile_id='L-seed'
            """);
        for (var table : List.of("catalog_server","catalog_release","profile_revision"))
            db.execute("ANALYZE "+table);
        var catalog = catalog(LOCAL);
        for (String term : List.of("","needle")) {
            int total = term.isEmpty() ? 12001 : 120;
            var plan = db.queryForList("""
                EXPLAIN (ANALYZE, BUFFERS) SELECT v.*,a.candidate->'tested' FROM visible_profile v
                LEFT JOIN evidence_review a ON a.profile_id=v.profile_id AND a.revision_at=v.updated_at
                    AND a.environment='' AND a.state='ACTIVE'
                WHERE source IN ('REGISTRY','LOCAL')
                """ + (term.isEmpty() ? "" : " AND search_text LIKE '%needle%'"),String.class);
            Files.write(Path.of("target/pagination-"+total+".txt"),plan);
            for (int offset : List.of(0,term.isEmpty() ? 10000 : 100)) {
                var query = Query.from(Map.of("q",term,"offset",Integer.toString(offset)));
                measure(catalog,query,null,total,offset);
                if (offset == 0) {
                    measure(catalog,query,"start",total,offset);
                    continue;
                }
                var token = catalog.search(queryForStart(term),"start").nextCursor();
                for (int n=20;n<offset;n+=20)
                    token = catalog.search(queryForStart(term),token).nextCursor();
                assertNotNull(token);
                measure(catalog,queryForStart(term),token,total,offset);
            }
        }
    }

    private static Query queryForStart(String term) {
        return Query.from(Map.of("q",term));
    }

    private static void measure(CatalogQuery catalog, Query query, String token, int total, int offset) {
        var bean = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        var nanos = new long[20];
        long bytes = 0;
        for (int i=-3;i<nanos.length;i++) {
            long allocated = bean.getCurrentThreadAllocatedBytes();
            long start = System.nanoTime();
            var result = catalog.search(query,token);
            if (i>=0) {
                nanos[i] = System.nanoTime()-start;
                bytes += bean.getCurrentThreadAllocatedBytes()-allocated;
            }
            assertEquals(total,result.total());
            assertEquals(20,result.matches().size());
        }
        Arrays.sort(nanos);
        System.out.printf(Locale.ROOT,"pagination mode=%s rows=%d offset=%d p95=%.2fms meanAllocated=%.2fMiB%n",
                token == null ? "offset" : "cursor",total,offset,nanos[18]/1e6,bytes/1048576.0/nanos.length);
    }
}
