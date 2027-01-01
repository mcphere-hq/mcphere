package ru.mcphere.sources;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.ObjectMapper;

/** Read operator-provided snapshots at startup. No URL or filesystem path comes from a catalog record. */
public final class GitHubClaimsFile {
    private GitHubClaimsFile() {}

    private record Snapshot(String profileId, Instant updatedAt, GitHubClaims.Review review,
                            GitHubReadme.Revision revision, String etag, Boolean archived, String markdown) {
        GitHubClaims.Binding binding() {
            if (archived == null) {
                throw new IllegalArgumentException("Missing repository archive status");
            }
            return new GitHubClaims.Binding(profileId, updatedAt, review,
                    new GitHubReadme(revision, etag, archived, markdown));
        }
    }

    public static List<GitHubClaims.Binding> load(String path, ObjectMapper json) throws IOException {
        if (path.isBlank()) {
            return List.of();
        }
        var file = Path.of(path);
        if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 16_000_000) {
            throw new IllegalArgumentException("Invalid GitHub claims file");
        }
        var snapshots = json.readerFor(Snapshot[].class)
                .with(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
                .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
                .<Snapshot[]>readValue(Files.readAllBytes(file));
        return Arrays.stream(snapshots).map(Snapshot::binding).toList();
    }
}
