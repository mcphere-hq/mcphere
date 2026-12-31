package ru.mcphere.catalog;

import java.util.List;

public interface CatalogImport {
    /** All versions in a batch are committed together. Returns the number changed. */
    int apply(List<Release> batch);

    record Snapshot(int formatVersion, List<Release> releases) {
        public Snapshot {
            if (formatVersion != 1 || releases == null || releases.size() > 10000)
                throw new IllegalArgumentException("Invalid snapshot");
            releases = List.copyOf(releases);
        }
    }
}
