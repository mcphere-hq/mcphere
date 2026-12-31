package ru.mcphere.sources;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;
import ru.mcphere.catalog.Profile;
import ru.mcphere.catalog.Release;
import ru.mcphere.compatibility.Verification;

/** Read only an explicitly configured operator file, never catalog or request input. */
public final class VerificationFile {
    private VerificationFile() {}

    public static List<Verification> load(String path, String environment, ObjectMapper json) throws IOException {
        if (path.isBlank()) return List.of();
        if (!Profile.identifier(environment) || "unknown".equalsIgnoreCase(environment))
            throw new IllegalArgumentException("Verification requires an environment");
        var file = Path.of(path);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 16000000)
            throw new IllegalArgumentException("Invalid verification file");
        var records = json.readerFor(Verification[].class)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .<Verification[]>readValue(Files.readAllBytes(file));
        for (var record : records) {
            if (record.revision().source() == Release.Source.DEMO)
                throw new IllegalArgumentException("Sample observations are built in");
        }
        return List.of(records);
    }
}
