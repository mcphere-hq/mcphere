package ru.mcphere.sources;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.catalog.Release;
import ru.mcphere.sources.GitHubReadme.Revision;

/** Offline review leads only. No raw README values enter the catalog or verification records. */
public final class GitHubClaims {
    public enum Kind { MCP_TOOL, HTTP_UNAUTHENTICATED, CLI_INDEX_UPDATE }

    private static final Pattern NO_HTTP_AUTH = Pattern.compile("(?:HTTP|remember the) endpoints are unauthenticated(?:[.]| — .+)");
    private static final Pattern INDEX_UPDATE = Pattern.compile("collection is re-indexed[.].*");

    public record Claim(Kind kind, String tool, URI citation) {}

    /** Only the operator can supply approved labels and line numbers. Never use registry input here. */
    public record Selection(Kind kind, String tool, int first, int last) {
        public Selection {
            if (kind == null || first < 1 || last < first || last - first > 20
                    || (kind == Kind.MCP_TOOL ? !tool.matches("[a-zA-Z0-9_.-]{1,64}") : !tool.isEmpty())) {
                throw new IllegalArgumentException("Invalid claim selection");
            }
        }
    }

    public record Review(String server, String version, Revision revision, String sha256, List<Selection> selections) {
        public Review {
            selections = List.copyOf(selections);
            if (server.isBlank() || version.isBlank() || revision == null || !sha256.matches("[a-f0-9]{64}")
                    || selections.size() > 128 || selections.stream().distinct().count() != selections.size()) {
                throw new IllegalArgumentException("Invalid source review");
            }
        }
    }

    /** Bind a reviewed snapshot to one catalog delivery and update, including its original repository. */
    public record Binding(String profileId, Instant updatedAt, Review review, GitHubReadme source) {
        public Binding {
            if (profileId == null || updatedAt == null || review == null || source == null
                    || !source.matches(review.revision(), review.sha256())) {
                throw new IllegalArgumentException("Invalid GitHub snapshot binding");
            }
        }

        public List<Claim> claims(Entry entry) {
            if (!profileId.equals(entry.profile().id()) || !updatedAt.equals(entry.updatedAt())) {
                return List.of();
            }
            return extract(review, entry, Optional.of(source));
        }
    }

    private GitHubClaims() {}

    public static List<Claim> extract(Review review, Entry entry, Optional<GitHubReadme> snapshot) {
        var registry = entry.profile().registry();
        if (entry.source() != Release.Source.REGISTRY || entry.status() != Release.Status.ACTIVE
                || !review.server().equals(entry.name()) || !review.version().equals(entry.version())
                || registry == null || !review.revision().repository().equals(registry.githubRepository())
                || snapshot.isEmpty()) {
            return List.of();
        }
        var source = snapshot.get();
        if (source.archived() || !source.matches(review.revision(), review.sha256())) {
            return List.of();
        }
        var result = new ArrayList<Claim>();
        for (Selection selection : review.selections()) {
            var start = source.citation(review.revision(), selection.first());
            if (start.isEmpty() || source.citation(review.revision(), selection.last()).isEmpty()) {
                return List.of();
            }
            boolean explicit = switch (selection.kind()) {
                case MCP_TOOL -> source.matchesLine(selection.first(),
                        Pattern.compile("^- `" + Pattern.quote(selection.tool()) + "` — \\S.*$"));
                case HTTP_UNAUTHENTICATED -> source.matchesLine(selection.first(), NO_HTTP_AUTH);
                case CLI_INDEX_UPDATE -> source.matchesLine(selection.last(), INDEX_UPDATE);
            };
            if (!explicit) {
                return List.of();
            }
            URI link = selection.first() == selection.last()
                    ? start.get() : URI.create(start.get() + "-L" + selection.last());
            result.add(new Claim(selection.kind(), selection.tool(), link));
        }
        return List.copyOf(result);
    }
}
