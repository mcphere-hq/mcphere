package demo;

import java.util.*;
import java.util.function.Consumer;
import ru.mcphere.catalog.*;

/** Small in-process adapter for the offline acceptance run only. */
public final class MemoryStore implements CatalogStore, CatalogImport {
    private record Key(UUID server, String version) {}
    private volatile Map<Key,Release> entries = Map.of();

    private Map<String,Key> owners = Map.of();

    public synchronized int apply(List<Release> batch) {
        var next = new LinkedHashMap<>(entries);
        var reservations = new HashMap<>(owners);
        int changed = 0;
        for (var release : batch) {
            var key = new Key(release.serverId(), release.version());
            var old = next.get(key);
            if (old != null && !release.supersedes(old.updatedAt(), old.status())) continue;
            for (var profile : release.profiles()) {
                var previous = reservations.putIfAbsent(profile.id(),key);
                if (previous != null && !previous.equals(key))
                    throw new IllegalArgumentException("Profile id collision");
            }
            next.put(key, release);
            changed++;
        }
        owners = Map.copyOf(reservations);
        entries = Collections.unmodifiableMap(next);
        return changed;
    }

    public void visit(Selection selection, Consumer<Entry> consumer) {
        entries.values().stream().sorted(Comparator.comparing(Release::updatedAt).reversed()).forEach(r -> {
            for (var p : r.profiles()) {
                var e = Entry.of(r,p);
                if (selection.accepts(e)) consumer.accept(e);
            }
        });
    }
}
