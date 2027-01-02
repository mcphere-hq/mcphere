# MCPH-17 — Page boundaries during catalog updates

Local experiment on the v0.6.0 search implementation, 2027-01-02 UTC. See the [experiment contract](v0.7.0-plan.md) and [PostgreSQL tests](../../src/test/java/ru/mcphere/PaginationIT.java). This baseline predates the local cursor implementation described below.

## Two reproducible failures

English. Start with A, B, C, D, E in order. Read A and B. Inserting X at the front makes offset 2 return B and C, repeating B. In a separate run, withdrawing A after the first page makes offset 2 return D and E, skipping C. In both runs the reference cursor returns C and D.

Русский. В каталоге по порядку идут A, B, C, D и E. Пользователь увидел A и B. Если в начало добавить X, при смещении 2 он увидит B повторно. Если вместо вставки удалить A, вторая страница начнётся с D, а доступный профиль C пропадёт из выдачи при таком обходе. В обоих случаях экспериментальный курсор вернул C и D.

## Reference traversal

The fixture uses tied scores and timestamps, reverse and mixed insertion order, a tombstone and two profiles for one server. It exercises profile and server grouping through CatalogQuery. After page two, withdraw A, B and pending E, change F to write access, promote H and replace J with K as the representative. The offset sequence is A B / B C / D G / I. The reference sequence is A B / C D / G H / I K. H and K carry their current revision. The test rejects a different source scope, changed filters, out-of-range positions and continuation at the five-minute expiry boundary.

This model stores ordered identities and recomputes eligibility from a complete result of at most 50 rows per request. It is an oracle for the small fixture. Tests interleave operations within one transaction. They do not model simultaneous sessions, process restarts, token encoding or transport behavior.

## Cost of the existing offset search

Run `./mvnw -B -ntp verify -Dpagination.measure=true` with Docker. The optional measurement uses a disposable PostgreSQL 17 container, one seed row and 3,000 synthetic servers with four profiles each. One in 100 generated titles contains the search term. The ratio approximates the profile count per server in the [Registry scan](MCPH-15-registry.md), without reproducing its size or distribution.

Each query returns 20 profiles. After three warmups per case, take the nineteenth sorted duration from 20 requests for p95. Measure mean JVM allocations on the calling thread, including JDBC and ranking. These are cumulative allocations per call. They do not establish peak heap, resident memory or production throughput.

| Query | Offset | Candidates | p95 (ms) | Mean allocated (MiB) |
| --- | ---: | ---: | ---: | ---: |
| Empty | 0 | 12,001 | 121.18 | 117.00 |
| Empty | 10,000 | 12,001 | 135.37 | 171.33 |
| needle | 0 | 120 | 4.80 | 2.77 |
| needle | 100 | 120 | 3.86 | 2.89 |

The test writes equivalent EXPLAIN ANALYZE plans with literal filters to `target/pagination-12001.txt` and `target/pagination-120.txt`. Offset and limit are applied in Java, so each pair shares one candidate query. Both plans read 12,001 profile revisions sequentially. The empty query used a hash left join (largest reported hash 334 kB, 5.473 ms execution). The narrow query discarded 11,881 rows and used a nested loop left join (largest reported hash 70 kB, 3.115 ms execution). Those node sizes exclude other database memory.

## Design question after the baseline

A token that only encodes an offset reproduces both failures. A last-ranked-key cursor alone can miss H after promotion. Evaluate a bounded ordered identity snapshot with batched eligibility checks against a database-backed alternative. Measure concurrent readers, storage, cleanup and expiry at Registry scale before selecting the public contract.

## Local implementation on 2027-01-02 UTC

The same fixture now runs against the application cursor in both grouping modes. The [cursor store](../../src/main/java/ru/mcphere/discovery/SearchCursors.java) retains ordered IDs only. The first page sorts compact ranking keys. PostgreSQL restricts continuation queries to the requested IDs before loading profiles. Batches grow up to 128 IDs after withdrawals. Each call inspects at most 1,024 identities. See [API limits](../API.md).

| Query | Position | Offset p95 (ms) | Cursor p95 (ms) | Offset allocation (MiB) | Cursor allocation (MiB) |
| --- | ---: | ---: | ---: | ---: | ---: |
| Empty | 0 | 128.90 | 85.51 | 100.04 | 99.93 |
| Empty | 10,000 | 107.69 | 0.67 | 99.61 | 0.17 |
| needle | 0 | 4.25 | 5.74 | 2.61 | 2.61 |
| needle | 100 | 3.90 | 1.47 | 2.61 | 0.44 |

The late-page test follows the cursor chain once and times repeated requests at the resulting boundary. It excludes traversal time. This is a warm local measurement with a single client. The first page still visits every candidate. See the larger concurrent experiment below for session memory and capacity. Local verification passed 43 Maven tests, 64 core checks and 61 demo checks. An isolated Compose run also passed 61 checks before and after restart and loaded the second page in Chromium at 390 and 1440 pixels.

## Concurrent readers before compact storage on 2027-01-02 UTC

Run `./mvnw -B -ntp -Dit.test=PaginationLoadIT -Dpagination.load=true verify` with Docker. The [opt-in test](../../src/test/java/ru/mcphere/PaginationLoadIT.java) uses a dedicated PostgreSQL 17 container and synthetic LOCAL rows. The counts match the full scan in [MCPH-15](MCPH-15-registry.md) with 114,665 servers and 489,800 profiles. Payloads, ID lengths, term frequencies and server fan-out are synthetic. UTC timestamps keep all ranks tied.

Each client starts a profile search and reads 20 more pages of 20 results. The test checks the expected ID at each position. The two workloads run separately. Timings cover catalog calls including PostgreSQL, excluding HTTP, rendering and assertions.

| Query | Clients | Matches | First page per client | Continuations | Continuation p95 |
|---|---:|---:|---:|---:|---:|
| needle | 8 | 4,897 | 697 ms each (whole ms) | 160 | 3.13 ms |
| Empty | 2 | 489,800 | 3,905 and 3,942 ms | 40 | 2.22 ms |

One local run checked 4,200 ordered positions. After two full searches, used JVM heap was approximately 56.05 MiB above the baseline taken after the narrow workload. Both readings followed a GC request. The delta includes unrelated JVM activity and excludes peak allocations.

Two full searches retain 979,600 IDs. The third would require 1,469,400, exceeding the shared 1,000,000-ID budget. Both initial cursors worked before the third search. Afterwards exactly one failed and the new traversal continued. Clients must restart an evicted traversal. The five-minute lifetime is an upper bound.

These measurements cover parallel readers on a fixed dataset. They do not measure simultaneous writes, production traffic, server grouping at this size or a complete traversal. Review the first-page cost and early eviction before release.

## First-page cost (MCPH-38)

The original LOCAL scan took 642 ms in PostgreSQL with EXPLAIN ANALYZE. A separate JDBC scan including database execution, transfer and full profile decoding took 3,520 ms. These measurements overlap. To reproduce this diagnostic add `-Dpagination.profile=true` to the LOCAL load test.

For an unfiltered cursor start, PostgreSQL scans the visible revisions and their current environment reviews. Registry entries without reviews need no profile payload for ranking. Local entries still transfer JSON but only the ranking fields are decoded. The normal page reader then rechecks each selected entry. Filters, file observations, offset searches and stores without compact scans retain the full path.

Run `./mvnw -B -ntp verify -Dpagination.load=true -Dpagination.compare=true -Dpagination.measure=true` for LOCAL. Use `./mvnw -B -ntp verify -Dit.test=PaginationLoadIT -Dpagination.load=true -Dpagination.compare=true -Dpagination.registryFixture=true` for synthetic REGISTRY rows. The comparison uses the same database and JVM, first with the compact scan disabled, then with it enabled.

Local verification on 2027-01-02 UTC. Two parallel unfiltered searches of 489,800 synthetic profiles returned 20 results each. First-page times changed from 4476 and 4480 ms to 2685 and 2685 ms for LOCAL and from 3638 and 3638 ms to 863 and 863 ms for REGISTRY. Continuation p95 changed from 2.71 to 1.08 ms and 1.99 to 0.91 ms respectively. These are ordered local runs with the reference first. Warm caches may affect the comparison. The full Maven run passed 46 tests with no skips. Candidate CI is pending.

No production traffic or HTTP latency was measured. Each pair reports two first-page observations and 40 subsequent requests in profile mode. The server grouping checks use a smaller correctness fixture. This first-page optimization preceded the session storage change in MCPH-39.

## Compact cursor storage (MCPH-39)

The old per-session string lists counted every ID twice for two identical searches. Sharing lists alone would still retain every string for distinct orders. The new implementation stores ASCII bytes and integer offsets, decoding only the requested batch. It shares arrays only when both the visibility scope and the entire sequence match. Each session keeps its own query, tokens and expiry. Each page rechecks current records, visibility and filters.

The process keeps up to 64 sessions and 64 MiB of unique order arrays. This excludes temporary allocations and JVM object overhead. Each session holds at most 500,000 IDs and its last 32 tokens. Longer IDs or more distinct orders can still evict the oldest sessions. Restart the search after eviction, process restart or five minutes from creation.

Local PostgreSQL results on 2027-01-02 with 489,800 short profile IDs across 114,665 synthetic servers. Heap deltas after requesting garbage collection are estimates, not peak memory. The third search started after the first two. Both earlier tokens still worked.

| Fixture | Two before (MiB) | Two after (MiB) | Three after (MiB) |
| --- | ---: | ---: | ---: |
| LOCAL | 56.10 | 9.84 | 9.87 |
| REGISTRY | 56.09 | 9.91 | 9.92 |

A separate run within each test started three identical searches concurrently. Each reader checked 21 pages of 20 results and retried its first token. Continuation p95 across 60 requests was 1.37 ms for LOCAL and 1.40 ms for REGISTRY. A unit test also checks three distinct orders of 489,800 short IDs. These tests cover static data and do not establish production capacity.

Run from the OSS repository with Docker available.

~~~sh
./mvnw -B -ntp -Dit.test=PaginationLoadIT -Dpagination.load=true verify
./mvnw -B -ntp verify -Dpagination.load=true -Dpagination.measure=true -Dpagination.registryFixture=true
~~~
