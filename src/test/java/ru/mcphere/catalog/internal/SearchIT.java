package ru.mcphere.catalog.internal;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.*;
import java.util.*;

import org.junit.jupiter.api.Test;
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
import ru.mcphere.discovery.*;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.Samples;
import static org.junit.jupiter.api.Assertions.*;

/** Compare candidate predicates on the same six visible rows, with fixed permissions and ordering. */
@Testcontainers
@SpringBootTest(properties={"mcphere.samples=true","mcphere.registry.enabled=false","mcphere.public-only=false"})
class SearchIT {
    @Container static final PostgreSQLContainer pg = new PostgreSQLContainer("postgres:17-alpine");

    @DynamicPropertySource static void database(DynamicPropertyRegistry r) {
        r.add("spring.datasource.url",pg::getJdbcUrl);
        r.add("spring.datasource.username",pg::getUsername);
        r.add("spring.datasource.password",pg::getPassword);
    }

    @Autowired JdbcTemplate db;
    @Autowired CatalogStore store;

    private CatalogQuery catalog(boolean expired, boolean publicOnly) {
        var clock = Clock.fixed(Instant.parse(expired ? "2037-01-02T00:00:00Z" : "2027-01-02T00:00:00Z"), ZoneOffset.UTC);
        return new CatalogQuery(store, new AccessPolicy(publicOnly),
                new ProfileResolver(clock, "demo", Samples.verifications("demo")));
    }

    enum Method { SUBSTRING, FULL_TEXT, BILINGUAL }

    // Project the match flag instead of filtering in WHERE to count every logical input row.
    private Set<String> candidates(Method method, String query) {
        var sql = new StringBuilder("SELECT profile_id, true");
        var args = new ArrayList<Object>();
        switch (method) {
            case SUBSTRING -> {
                for (String word : Text.words(query)) {
                    sql.append(" AND search_text LIKE ?");
                    args.add("%" + word + "%");
                }
            }
            case FULL_TEXT -> {
                sql.append(" AND to_tsvector('russian', search_text) @@ plainto_tsquery('russian', ?)");
                args.add(Text.normalize(query));
            }
            case BILINGUAL -> PostgresCatalog.appendTerms(sql, args, Text.queryWords(query));
        }
        sql.append(" AS hit FROM visible_profile WHERE source='DEMO'");
        var rows = db.query(sql.toString(), (rs, i) -> rs.getBoolean("hit") ? rs.getString(1) : "", args.toArray());
        assertEquals(6, rows.size());
        var ids = new HashSet<>(rows);
        ids.remove("");
        return ids;
    }

    private static List<String> ids(CatalogQuery catalog, Map<String,String> params) {
        return catalog.search(Query.from(params)).matches().stream().map(CatalogQuery.Match::profileId).toList();
    }

    private static List<String[]> rows(String name, int count) throws Exception {
        var lines = Files.readAllLines(Path.of("scripts/fixtures/search/v1", name + ".tsv"));
        assertEquals(count + 1, lines.size());
        return lines.stream().skip(1).map(s -> s.split("\\t")).toList();
    }

    @Test void compare() throws Exception {
        var normal = catalog(false, false);
        var expired = catalog(true, false);
        var published = catalog(false, true);
        var negative = rows("negative", 4);
        for (var method : Method.values()) {
            for (var row : negative) {
                var service = row[2].equals("expired") ? expired : normal;
                for (int col : List.of(3, 4)) {
                    var found = candidates(method, row[col]);
                    assertTrue(found.contains(row[1]), method + " missing control " + row[col]);
                    var args = new HashMap<>(Map.of("profileId", row[1]));
                    assertEquals(List.of(row[1]), ids(service, args));
                    args.put("access", "read-only");
                    assertTrue(Collections.disjoint(found, ids(service, args)));
                    args.put("q", row[col]);
                    assertTrue(ids(service, args).isEmpty());
                }
            }
            evaluate(method, normal, published, "positive", 15);
            evaluate(method, normal, published, "held-out", 10);
        }
    }

    private void evaluate(Method method, CatalogQuery service, CatalogQuery published, String name, int pairs) throws Exception {
        var cases = rows(name, pairs);
        var timings = new ArrayList<Long>();
        int hits = 0, empty = 0;
        var misses = new ArrayList<String>();
        for (int col : List.of(3, 4)) {
            for (var row : cases) {
                String q = row[col];
                var found = candidates(method, q);
                var args = new HashMap<String,String>();
                if (!row[2].equals("any")) args.put("access", row[2]);
                // None of these phrases names an exact tool, target or server.
                var top = ids(service, args).stream().filter(found::contains).limit(3).toList();
                assertTrue(Collections.disjoint(found, ids(published, args)));
                if (method == Method.BILINGUAL) {
                    args.put("q", q);
                    args.put("limit", "3");
                    assertEquals(top, ids(service, args), q);
                    assertTrue(ids(published, args).isEmpty());
                }
                if (top.isEmpty()) empty++;
                if (!Collections.disjoint(top, List.of(row[1].split(",")))) hits++;
                else misses.add((col == 3 ? "ru" : "en") + row[0]);
            }
        }
        for (int pass = 0; pass < 6; pass++) {
            for (var row : cases) {
                for (int col : List.of(3, 4)) {
                    long start = System.nanoTime();
                    candidates(method, row[col]);
                    if (pass > 0) timings.add(System.nanoTime() - start);
                }
            }
        }
        Collections.sort(timings);
        long p95 = timings.get((int)Math.ceil(timings.size() * .95) - 1) / 1000;
        System.out.printf("%s %s hits=%d/%d empty=%d rows/query=6 p95=%dus misses=%s%n",
                method, name, hits, pairs * 2, empty, p95, misses);
        if (method == Method.BILINGUAL && name.equals("positive")) assertTrue(hits >= 24);
    }
}
