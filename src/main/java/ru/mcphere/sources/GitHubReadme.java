package ru.mcphere.sources;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Offline root README.md from an operator-approved source. Never expose the raw document. */
public final class GitHubReadme {
    public record Revision(long repositoryId, String repository, String tag, String commit) {
        public Revision {
            if (repositoryId <= 0 || !repository.matches("[A-Za-z0-9][A-Za-z0-9-]{0,38}/[A-Za-z0-9_.-]{1,100}")
                    || repository.endsWith("/.") || repository.endsWith("/..") || tag.isBlank()
                    || !commit.matches("[0-9a-f]{40}")) {
                throw new IllegalArgumentException("Expected a repository ID, owner/name, tag and full commit SHA");
            }
        }
    }

    private final Revision revision;
    private final String etag;
    private final boolean archived;
    private final List<String> lines;
    private final String sha256;

    public GitHubReadme(Revision revision, String etag, boolean archived, String markdown) {
        this.revision = Objects.requireNonNull(revision);
        this.etag = Objects.requireNonNull(etag);
        this.archived = archived;
        if (etag.isBlank() || markdown.length() > 1_048_576) {
            throw new IllegalArgumentException("Expected an ETag and a bounded README");
        }
        lines = markdown.lines().toList();
        try {
            var bytes = markdown.getBytes(StandardCharsets.UTF_8);
            sha256 = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    boolean matches(Revision expected, String digest) {
        return revision.equals(expected) && sha256.equals(digest);
    }

    boolean matchesLine(int number, java.util.regex.Pattern pattern) {
        return number > 0 && number <= lines.size() && pattern.matcher(lines.get(number - 1)).matches();
    }

    public String etag() {
        return etag;
    }

    public boolean archived() {
        return archived;
    }

    /** Source location only. The caller must separately review what the line claims. */
    public Optional<URI> citation(Revision expected, int line) {
        if (!revision.equals(expected) || line < 1 || line > lines.size() || lines.get(line - 1).isBlank()) {
            return Optional.empty();
        }
        return Optional.of(URI.create("https://github.com/" + revision.repository() + "/blob/"
                + revision.commit() + "/README.md#L" + line));
    }
}
