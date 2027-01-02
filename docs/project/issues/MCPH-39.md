# [MCPH-39] Reduce cursor memory use and early eviction under concurrent searches

Part of #15 for v0.7.0 (#35). Two unfiltered traversals retained 979,600 identities with an approximate JVM heap delta of 56.05 MiB. A third search evicted an active cursor under the shared one-million-ID limit.

- [x] Compare bounded storage options and measure live heap under concurrent searches.
- [x] Reproduce three full searches of 489,800 profiles and document capacity, expiry and restart behavior.
- [x] Preserve visibility checks, filter binding and ordering across updates. Test retries, eviction and concurrent readers without retaining profile contents or permission decisions.

## Local verification on 2027-01-02

Packed IDs and offsets share a 64 MiB budget. Only identical orders in the same visibility scope share storage. Sessions retain independent tokens and expire after five minutes. Restart the search after eviction, expiry or process restart.

Both earlier cursors survived a third search over 489,800 synthetic profiles. Three simultaneous readers also passed ordering and retry checks. Approximate heap growth after requesting GC for two searches fell from 56.10 to 9.84 MiB for LOCAL and from 56.09 to 9.91 MiB for REGISTRY. Three searches used about 9.87 and 9.92 MiB respectively. These are local estimates, not peak measurements.

Maven passed 50 tests with no skips. Core and demo checks passed.

## Released in v0.7.0

[Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53298960660) passed on ab68ced. The local suite passed all 50 Maven tests with the optional experiments enabled. See [release verification](https://github.com/mcphere-hq/mcphere/issues/35).
