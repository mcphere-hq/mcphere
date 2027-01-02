# English and Russian search comparison

Local candidate on 1bcb927, 2027-01-02 UTC. See the [baseline](MCPH-05-search.md) and [acceptance criteria](../project/issues/MCPH-16.md).

## Results

| Candidate selection | Dataset | Top-three hits | Empty | Candidate p95 | Logical rows/query |
|---|---|---:|---:|---:|---:|
| Original substring | Development | 14/30 | 16 | 392 µs | 6 |
| PostgreSQL full text | Development | 17/30 | 13 | 326 µs | 6 |
| Bilingual alternatives | Development | 30/30 | 0 | 531 µs | 6 |
| Original substring | Held out | 9/20 | 11 | 256 µs | 6 |
| PostgreSQL full text | Held out | 10/20 | 10 | 328 µs | 6 |
| Bilingual alternatives | Held out | 16/20 | 4 | 346 µs | 6 |

The [development queries](../../scripts/fixtures/search/v1/positive.tsv) guided the vocabulary. The [final set](../../scripts/fixtures/search/v1/held-out.tsv) was fixed before editing the search code (SHA-256 cb7f543d18d6391928b65ff00fa603604e3c6ee2d6dc6b8da1f643ee2a8326f6). It uses the same six synthetic profiles. The author knew the queries. This is a small regression test, not a blind evaluation on a new catalog. Reserve fresh cases before further tuning.

Both languages scored 15/15 on development and 8/10 on the final set. Four final queries returned nothing: «уровень события», «обновить задачу», “event level” and “mail by sender”. No query returned a wrong nonempty result. All three methods excluded all eight [negative controls](../../scripts/fixtures/search/v1/negative.tsv) under the read-only filter. These checks cover write access, unknown permissions and expired evidence.

## Decision

Expand each recognized search term with a small set of English and Russian equivalents. Keep the original substring match and match alternatives as whole tokens. Every retained term must match. Ignore “by” in multi-term queries. The stored document, revision, ranking and access policy are unchanged. Existing profiles need no reindexing. A phrase in the query cannot replace an explicit permission filter.

The original misses had no candidates to reorder. Keep the existing ranking until a larger corpus can distinguish ordering quality. The expanded predicate took longer in this run. Splitting stored text into tokens may increase scan cost. Measure query plans, physical reads and latency at realistic catalog sizes before bulk ingestion. These timings do not predict production throughput.

## Reproduce

Run `./mvnw -B -ntp verify` with JDK 21 and Docker. [SearchIT](../../src/test/java/ru/mcphere/catalog/internal/SearchIT.java) uses PostgreSQL 17 and a fixed UTC clock. It compares substring matching, PostgreSQL full text with the Russian configuration on normalized input, and the production bilingual predicate. All three project a match flag for each visible sample. Each query therefore reads six logical input rows by design. The count excludes physical page reads and join work. Candidate times include local JDBC overhead and result decoding, exclude ranking and HTTP, and use nearest-rank p95 over five passes after one warm-up pass.

The comparison intersects candidate IDs with the same permission-filtered ordering. No fixture query exactly names a tool, server or target. The test checks the bilingual results against complete production queries, including public-only visibility. Run `bash scripts/check-core.sh` followed by `java -cp target/demo demo.SearchBaseline` for the current in-memory score.

## Local verification

The core suite passed 64 checks. Maven passed 15 unit tests and 15 integration tests, including PostgresIT and SearchIT. The demo passed 57 smoke checks. An isolated upgrade from v0.4.0 passed 57 checks before and after restart with identical row versions and search text for all six profiles. An initial run disabled sample visibility, so the positive sample check failed. The repeated run kept visibility enabled throughout. No shared volume was used.
