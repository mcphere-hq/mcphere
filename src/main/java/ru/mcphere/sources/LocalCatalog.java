package ru.mcphere.sources;

import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.DeserializationFeature;
import ru.mcphere.catalog.*;
import ru.mcphere.catalog.Release.*;

@Component
public class LocalCatalog implements ApplicationRunner {
    private final CatalogImport writer;
    private final CatalogStore reader;
    private final ObjectMapper json;
    @Value("${mcphere.samples}") boolean samples;
    @Value("${mcphere.import-file}") String input;
    @Value("${mcphere.export-file}") String output;

    public LocalCatalog(CatalogImport writer, CatalogStore reader, ObjectMapper json) {
        this.writer = writer;
        this.reader = reader;
        this.json = json;
    }

    @Override public void run(ApplicationArguments args) throws Exception {
        if (samples) writer.apply(Samples.releases());
        if (!input.isBlank()) {
            var file = Path.of(input);
            if (Files.size(file) > 16000000) throw new IllegalArgumentException("Snapshot too large");
            var snapshot = json.readerFor(CatalogImport.Snapshot.class)
                    .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                    .<CatalogImport.Snapshot>readValue(Files.readAllBytes(file));
            if (snapshot.releases().stream().anyMatch(r -> r.source() != Source.LOCAL))
                throw new IllegalArgumentException("Only LOCAL releases may be imported from file");
            writer.apply(snapshot.releases());
        }
        if (!output.isBlank()) {
            record Key(String name, String version, Instant stamp, Status status) {}
            var grouped = new LinkedHashMap<Key,List<Profile>>();
            reader.visit(new CatalogStore.Selection(Set.of(Source.LOCAL),null,List.of(),List.of()), row ->
                grouped.computeIfAbsent(new Key(row.name(),row.version(),row.updatedAt(),row.status()), k ->
                    new ArrayList<>()).add(row.profile()));
            var releases = grouped.entrySet().stream().map(entry -> {
                var k = entry.getKey();
                return new Release(Source.LOCAL,k.name(),k.version(),k.stamp(),k.status(),entry.getValue());
            }).toList();
            // Preserve the strict LOCAL v1 wire format for older readers and the standalone demo.
            var snapshot = json.valueToTree(new CatalogImport.Snapshot(1,releases));
            for (var release : snapshot.get("releases"))
                for (var profile : release.get("profiles"))
                    ((tools.jackson.databind.node.ObjectNode)profile).remove("registry");
            var data = json.writerWithDefaultPrettyPrinter().writeValueAsBytes(snapshot);
            if (data.length > 16000000) throw new IllegalStateException("Split export into smaller snapshots");
            Files.write(Path.of(output), data, StandardOpenOption.CREATE_NEW);
        }
    }
}
