package ru.mcphere;

import java.time.*;
import java.util.*;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import ru.mcphere.catalog.*;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.discovery.Query;
import ru.mcphere.identity.AccessPolicy;

import static org.junit.jupiter.api.Assertions.*;

/** Committed fixtures in a dedicated database so each reader has an independent transaction. */
@EnabledIfSystemProperty(named="pagination.load",matches="true")
@Testcontainers
@SpringBootTest(properties={"mcphere.samples=false","mcphere.registry.enabled=false"})
class PaginationLoadIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }

    private static final boolean REGISTRY = Boolean.getBoolean("pagination.registryFixture");
    private static final String PREFIX = REGISTRY ? "R-" : "L-";
    private static final int PROFILES = 489_800;
    private static final int SERVERS = 114_665;
    private static final int READERS = 8;
    private static final int PAGES = 20;
    private static final Query ALL = Query.from(Map.of("limit","20","group","profile"));
    private static final Query NARROW = Query.from(Map.of("limit","20","q","needle"));

    private void seed(JdbcTemplate db, CatalogImport writer) {
        writer.apply(List.of(REGISTRY ? PaginationIT.registrySeed() : PaginationIT.release("seed",0,"seed")));
        db.update("""
            INSERT INTO catalog_server
            SELECT md5(i::text)::uuid,?,'load/'||i FROM generate_series(1,?) i
            """,REGISTRY ? "REGISTRY" : "LOCAL",SERVERS-1);
        db.execute("""
            INSERT INTO catalog_release(server_id,version,updated_at,status)
            SELECT server_id,'1','2027-01-02T00:00:00Z','ACTIVE' FROM catalog_server WHERE name LIKE 'load/%'
            """);
        db.update("""
            INSERT INTO profile_owner(profile_id,server_id,version)
            SELECT ?||'load-'||lpad(i::text,6,'0'),md5((((i-1) % ?)+1)::text)::uuid,'1'
            FROM generate_series(1,?) i
            """,PREFIX,SERVERS-1,PROFILES-1);
        db.update("""
            INSERT INTO profile_revision(profile_id,server_id,version,observed_at,payload,search_text)
            SELECT o.profile_id,o.server_id,o.version,'2027-01-02T00:00:00Z',
                   p.payload || jsonb_build_object('id',o.profile_id,'title',t.title),lower(t.title)
            FROM profile_owner o CROSS JOIN profile_revision p
            CROSS JOIN LATERAL (SELECT CASE WHEN right(o.profile_id,2)='00'
                             THEN 'Needle' ELSE 'Boundary' END AS title) t
            WHERE o.profile_id LIKE ? AND p.profile_id=?
            """,PREFIX+"load-%",PREFIX+"seed");
        db.execute("ANALYZE");
    }

    private static long heap() {
        System.gc();
        var runtime = Runtime.getRuntime();
        return runtime.totalMemory()-runtime.freeMemory();
    }

    private static void checkPage(CatalogQuery.Results page, int number, int stride) {
        assertEquals(stride==1 ? PROFILES : (PROFILES-1)/stride,page.total());
        assertEquals(20,page.matches().size());
        for (int i=0;i<20;i++)
            assertEquals(PREFIX+"load-"+String.format(Locale.ROOT,"%06d",(number*20+i+1)*stride),
                    page.matches().get(i).profileId());
        assertNotNull(page.nextCursor());
    }

    private static void parallel(CatalogQuery catalog, Query query, int clients, int stride,
                                 List<String> tokens) throws Exception {
        var barrier = new CyclicBarrier(clients);
        var times = new ConcurrentLinkedQueue<Long>();
        var starts = new ConcurrentLinkedQueue<Long>();
        try (var pool = Executors.newFixedThreadPool(clients)) {
            var tasks = new ArrayList<Future<String>>();
            for (int c=0;c<clients;c++) tasks.add(pool.submit(() -> {
                barrier.await(30,TimeUnit.SECONDS);
                String token = "start";
                String first = null;
                for (int page=0;page<=PAGES;page++) {
                    long start = System.nanoTime();
                    var result = catalog.search(query,token);
                    (page==0 ? starts : times).add(System.nanoTime()-start);
                    checkPage(result,page,stride);
                    token=result.nextCursor();
                    if (page==0) first=token;
                }
                return first;
            }));
            for (var task:tasks) tokens.add(task.get(4,TimeUnit.MINUTES));
        }
        assertEquals(clients,new HashSet<>(tokens).size());
        var sorted = times.stream().sorted().toList();
        System.out.printf(Locale.ROOT,"load clients=%d stride=%d startsMs=%s count=%d continuationP95Ms=%.2f%n",
                clients,stride,starts.stream().map(t->t/1_000_000).toList(),sorted.size(),
                sorted.get((int)Math.ceil(sorted.size()*0.95)-1)/1e6);
    }

    @Test void concurrentReaders(@Autowired JdbcTemplate db, @Autowired CatalogImport writer,
                                 @Autowired CatalogStore store) throws Exception {
        seed(db,writer);
        if (Boolean.getBoolean("pagination.profile")) {
            var plan = db.queryForList("""
                EXPLAIN (ANALYZE, BUFFERS, TIMING OFF) SELECT v.*,a.candidate->'tested' FROM visible_profile v
                LEFT JOIN evidence_review a ON a.profile_id=v.profile_id AND a.revision_at=v.updated_at
                    AND a.environment='' AND a.state='ACTIVE'
                WHERE source IN ('REGISTRY','LOCAL')
                """,String.class);
            System.out.println("load PostgreSQL " + plan.getLast());
            long start = System.nanoTime();
            int[] rows = {0};
            store.visit(new CatalogStore.Selection(new AccessPolicy(false,false).sources(),null,List.of(),List.of()),
                    e -> rows[0]++);
            assertEquals(PROFILES,rows[0]);
            System.out.println("load JDBC with decoding ms=" + (System.nanoTime()-start)/1_000_000);
        }
        var resolver = new ProfileResolver(Clock.fixed(Instant.parse("2027-01-02T00:00:00Z"),ZoneOffset.UTC));
        var policy = new AccessPolicy(REGISTRY,false);
        if (Boolean.getBoolean("pagination.compare")) {
            // A method reference keeps the original full scan as the comparison path.
            System.out.println("load full scan reference");
            parallel(new CatalogQuery(store::visit,policy,resolver),ALL,2,1,new ArrayList<>());
            System.out.println("load compact browse");
        }
        parallel(new CatalogQuery(store,policy,resolver),NARROW,READERS,100,new ArrayList<>());
        var catalog = new CatalogQuery(store,policy,resolver);
        long baseline=heap();
        var tokens=new ArrayList<String>();
        parallel(catalog,ALL,2,1,tokens);
        long retained=heap()-baseline;
        System.out.printf(Locale.ROOT,"load two broad sessions heap delta=%.2f MiB%n",retained/1048576.0);
        for (String token:tokens) checkPage(catalog.search(ALL,token),1,1);
        var third=catalog.search(ALL,"start");
        checkPage(third,0,1);
        checkPage(catalog.search(ALL,third.nextCursor()),1,1);
        assertFalse(tokens.contains(third.nextCursor()));
        for (String token:tokens) checkPage(catalog.search(ALL,token),1,1);
        System.out.printf(Locale.ROOT,"load three broad sessions heap delta=%.2f MiB%n",
                (heap()-baseline)/1048576.0);
        // Keep the catalog reachable across the heap reading, even after its last page check.
        java.lang.ref.Reference.reachabilityFence(catalog);

        var concurrent = new CatalogQuery(store,policy,resolver);
        var starts = new ArrayList<String>();
        parallel(concurrent,ALL,3,1,starts);
        for (String token : starts) checkPage(concurrent.search(ALL,token),1,1);
    }
}
