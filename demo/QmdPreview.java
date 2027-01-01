package demo;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.util.List;
import java.util.Map;
import ru.mcphere.catalog.CatalogStore.Entry;
import ru.mcphere.compatibility.ProfileResolver;
import ru.mcphere.discovery.CatalogQuery;
import ru.mcphere.identity.AccessPolicy;
import ru.mcphere.sources.GitHubClaims.Binding;
import ru.mcphere.sources.GitHubClaims.Kind;
import ru.mcphere.sources.GitHubClaims.Review;
import ru.mcphere.sources.GitHubClaims.Selection;
import ru.mcphere.sources.GitHubReadme;
import ru.mcphere.sources.GitHubReadme.Revision;
import ru.mcphere.sources.RegistryPage;
import ru.mcphere.sources.Samples;

/** Isolated synthetic registry. Only reads a local README, never contacts a server. */
public final class QmdPreview {
    public static void main(String[] args) throws Exception {
        var file = Path.of(args[0]);
        if (Files.size(file) > 1_048_576) {
            throw new IllegalArgumentException("Oversized snapshot");
        }
        var pin = new Revision(1112365301L, "tobi/qmd", "v2.9.0", "aa247d0ee2e5dc3b83e1270714c0f06ca94e2514");
        var source = new GitHubReadme(pin, "a6b2ffcb7d48a17274bd01ce00f599b00a154b7e064993223c9a14825393a618",
                false, Files.readString(file));
        var review = new Review("example/qmd", "2.9.0", pin,
                "4a23308a0cf56a8bd1269f41f77636f5afc120aa5bfed66d6229dd6451504ac3", List.of(
                new Selection(Kind.MCP_TOOL, "query", 94, 94),
                new Selection(Kind.MCP_TOOL, "get", 95, 95),
                new Selection(Kind.MCP_TOOL, "multi_get", 96, 96),
                new Selection(Kind.MCP_TOOL, "status", 97, 97),
                new Selection(Kind.MCP_TOOL, "metadata", 98, 98),
                new Selection(Kind.HTTP_UNAUTHENTICATED, "", 184, 185),
                new Selection(Kind.CLI_INDEX_UPDATE, "", 919, 921)));
        var server = Map.of("name", review.server(), "version", review.version(), "title", "QMD",
                "description", "Учебная карточка. Поиск по документам. Сервер не запускался.",
                "repository", Map.of("source", "github", "url", "https://github.com/" + pin.repository()),
                "remotes", List.of(Map.of("type", "streamable-http", "url", "https://example.invalid/mcp")));
        var row = Map.of("server", server, "_meta", Map.of("io.modelcontextprotocol.registry/official",
                Map.of("status", "active", "updatedAt", "2026-12-30T00:00:00Z")));
        var releases = RegistryPage.parse(Map.of("servers", List.of(row), "metadata", Map.of())).releases();
        var release = releases.getFirst();
        var item = Entry.of(release, release.profiles().getFirst());
        var binding = new Binding(item.profile().id(), item.updatedAt(), review, source);
        var store = new MemoryStore();
        store.apply(releases);
        store.apply(Samples.releases());
        var catalog = new CatalogQuery(store, new AccessPolicy(false),
                new ProfileResolver(Clock.systemUTC(), "demo", Samples.verifications("demo")), List.of(binding));
        var match = catalog.server(item.serverId().toString()).profiles().getFirst();
        if (match.publisherClaims().size() != 7 || match.verified() || match.access() != ProfileResolver.Access.UNKNOWN) {
            throw new IllegalStateException("Pinned QMD replay failed");
        }
        match.publisherClaims().forEach(System.out::println);
        System.out.println("Access: " + match.access() + ", verified: " + match.verified());
        if (args.length == 2) {
            System.out.println("/servers/" + item.serverId());
            Demo.serve(Integer.parseInt(args[1]), catalog);
        }
    }
}
