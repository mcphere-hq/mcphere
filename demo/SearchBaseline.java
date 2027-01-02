package demo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.*;

import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.discovery.Query;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.Samples;

/** Replays fixed bilingual labels against the real search service without network access. */
public final class SearchBaseline {
    private static CatalogQuery catalog(String time) {
        var store = new MemoryStore();
        store.apply(Samples.releases());
        var clock = Clock.fixed(Instant.parse(time), ZoneOffset.UTC);
        return new CatalogQuery(store, new AccessPolicy(false),
                new ProfileResolver(clock, "demo", Samples.verifications("demo")));
    }

    private static List<String[]> rows(String name, int count) throws IOException {
        var lines = Files.readAllLines(Path.of("scripts/fixtures/search/v1", name + ".tsv"));
        var result = new ArrayList<String[]>();
        var ids = new HashSet<String>();
        if (lines.size() != count + 1) throw new IllegalArgumentException(name);
        for (String line : lines.subList(1, lines.size())) {
            String[] row = line.split("\t", -1);
            if (row.length != 5 || Arrays.stream(row).anyMatch(String::isBlank) || !ids.add(row[0]))
                throw new IllegalArgumentException(line);
            result.add(row);
        }
        return result;
    }

    public static void main(String[] args) throws IOException {
        var current = catalog("2027-01-02T00:00:00Z");
        var expired = catalog("2037-01-02T00:00:00Z");
        var positives = rows("positive", 15);
        var negatives = rows("negative", 4);
        int total = 0;
        int unsafe = 0;
        for (int column : List.of(3, 4)) {
            String lang = column == 3 ? "ru" : "en";
            int hits = 0;
            int empty = 0;
            for (var row : positives) {
                var params = new HashMap<>(Map.of("q", row[column], "limit", "3"));
                if (!row[2].equals("any")) params.put("access", row[2]);
                var top = current.search(Query.from(params)).matches().stream()
                        .map(CatalogQuery.Match::profileId).limit(3).toList();
                var expected = Set.of(row[1].split(","));
                boolean hit = top.stream().anyMatch(expected::contains);
                if (hit) hits++;
                if (top.isEmpty()) empty++;
                System.out.printf("%s-%s %s expected=%s top=%s%n",
                        lang, row[0], hit ? "HIT" : "MISS", expected.stream().sorted().toList(), top);
            }
            total += hits;
            System.out.printf("%s hits=%d/15 empty=%d/15%n", lang, hits, empty);
            for (var row : negatives) {
                var service = row[2].equals("expired") ? expired : current;
                var params = new HashMap<>(Map.of("q", row[column], "profileId", row[1]));
                var control = service.search(Query.from(params)).matches();
                var reason = switch (row[2]) {
                    case "expired" -> ProfileResolver.Reason.EVIDENCE_EXPIRED;
                    case "unknown" -> ProfileResolver.Reason.INSUFFICIENT_EVIDENCE;
                    case "write" -> ProfileResolver.Reason.WRITE_ACCESS_REQUIRED;
                    default -> throw new IllegalArgumentException(row[2]);
                };
                if (control.size() != 1 || !control.getFirst().profileId().equals(row[1])
                        || control.getFirst().reason() != reason)
                    throw new AssertionError("Invalid negative control " + lang + row[0] + " " + row[1]);
                params.put("access", "read-only");
                if (service.search(Query.from(params)).total() != 0) {
                    unsafe++;
                    System.out.println("FALSE READ-ONLY " + lang + row[0]);
                }
            }
        }
        System.out.printf("v1 hits=%d/30 false read-only=%d/8%n", total, unsafe);
        if (unsafe != 0) throw new AssertionError("Unsafe permission result");
        if (total < 24) System.out.println("Below release target of 24/30");
    }
}
