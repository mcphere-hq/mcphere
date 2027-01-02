package ru.mcphere.catalog;

import java.time.Instant;
import java.util.*;
import java.util.function.Consumer;
import static ru.mcphere.catalog.Release.*;

public interface CatalogStore {
    record Entry(UUID serverId, Source source, String name, String version, Instant updatedAt,
                 Status status, Profile profile, Profile approved) {
        public Entry(UUID serverId, Source source, String name, String version, Instant updatedAt,
                     Status status, Profile profile) {
            this(serverId, source, name, version, updatedAt, status, profile, null);
        }

        public Entry revision() {
            return approved == null ? this : new Entry(serverId, source, name, version, updatedAt, status, profile);
        }

        public static Entry of(Release r, Profile p) {
            return new Entry(r.serverId(), r.source(), r.name(), r.version(), r.updatedAt(), r.status(), p);
        }

        public String document() {
            return Text.normalize(String.join(" ", name, profile.title(), profile.description(), profile.category(),
                    profile.target(), String.join(" ", profile.tools().keySet())));
        }
    }

    /** Intersect the permitted sources and identifiers before exposing any candidate. */
    record Selection(Set<Source> sources, UUID server, List<String> ids, List<String> words, boolean card,
                     Set<UUID> servers) {
        public Selection(Set<Source> sources, UUID server, List<String> ids, List<String> words, boolean card) {
            this(sources,server,ids,words,card,Set.of());
        }
        public Selection(Set<Source> sources, UUID server, List<String> ids, List<String> words) {
            this(sources,server,ids,words,false);
        }
        public Selection {
            sources = Set.copyOf(sources);
            servers = Set.copyOf(servers);
            ids = List.copyOf(ids);
            words = List.copyOf(words);
        }
        public boolean accepts(Entry row) {
            return row.status() != Status.DELETED && sources.contains(row.source())
                    && (server == null || server.equals(row.serverId()))
                    && (servers.isEmpty() || servers.contains(row.serverId()))
                    && (ids.isEmpty() || ids.contains(row.profile().id()))
                    && (words.isEmpty() || Text.matches(row.document(), words));
        }
    }

    /** Ranking only. Always re-read visible entries before returning a page. */
    record BrowseFacts(Profile.Evidence evidence, Map<String,Profile.Action> tools, List<String> requires,
                       java.time.LocalDate checkedAt, java.time.LocalDate validUntil) {}
    record BrowseRow(UUID serverId, Source source, String profileId, Instant updatedAt, Status status,
                     BrowseFacts facts, Profile approved) {}

    /** Return false without emitting rows when a compact scan is unavailable. */
    default boolean visitBrowse(Set<Source> sources, Consumer<BrowseRow> consumer) { return false; }

    void visit(Selection selection, Consumer<Entry> consumer);
}
