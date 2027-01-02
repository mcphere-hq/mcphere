# MCPH-15 — Registry recovery measurements

[Task](../project/issues/MCPH-15.md) · [Plan](v0.6.0-plan.md) · [Baseline](../VERIFICATION.md)

Local work on v0.5.0 (c4b4fef) plus the working changes, 2027-01-02 UTC. JDK 21, PostgreSQL 17 in disposable Testcontainers, Flyway V3 for the baseline and V4 for quarantine. The application still disables Registry imports by default.

## Controlled comparison

Run `./mvnw -B -ntp -Dit.test=RegistrySyncIT verify`. The test uses a loopback HTTP server, two independent PostgreSQL databases, a controlled clock and [synthetic data](../../src/test/resources/fixtures/registry/page.json). No external Registry access is required.

The control receives two distinct releases and one repeat. The other database receives HTTP 429 after page one, then an exception after writing page two but before commit. A fresh worker requests the same encoded cursor. Compare release states, full visible rows, ordered logical events and the completed watermark. Database-generated sequence values and event creation times can differ.

Both paths produced four visible profiles and six events. An incremental deletion and a stale replay left two visible profiles and seven events in each. The two withdrawn IDs returned no results. Before V4, a separate unknown-schema test verified that a failing page did not move the cursor, advance the watermark or print the synthetic cursor, schema or description.

The page-budget test limits the first worker to one page and starts the next worker an hour later. The second request used the saved cursor. Only the terminal page committed the original starting time as the completed watermark.

## Strict live runs before quarantine

The following opt-in command uses the current worker, including quarantine since V4. The table records the earlier behavior. It creates a new database for each invocation. It does not resume a database from another invocation.

```sh
./mvnw -B -ntp -Dit.test=RegistryScanExperiment#measureFullScan -Dmcphere.scan.live=true verify
```

[Registry v0.1](https://registry.modelcontextprotocol.io/v0.1/servers?limit=100) returned up to 100 entries per page. The runs below used the application HTTP reader and transactional importer. Each run stopped before committing the first incompatible page. Counts are cumulative within one run. Do not add them across runs.

| Accepted schema dates added to baseline | Pages committed | Servers | Versions | Visible profiles | Events | Elapsed (ms) | First rejected page |
|---|---:|---:|---:|---:|---:|---:|---:|
| None | 3 | 164 | 300 | 313 | 613 | 2969 | 4 |
| October 17 | 5 | 269 | 500 | 526 | 1026 | 4600 | 6 |
| October 17 and July 9 | 48 | 1459 | 4800 | 6895 | 11695 | 33719 | 49 |
| October 17, July 9 and September 16 | 109 | 3429 | 10900 | 13761 | 24661 | 77080 | 110 |

All dates refer to 2025. The final measurement interrupted the worker before fetching page four. The local experiment now uses the same three-page boundary through a reduced page budget. A second worker continued in the same process using the persisted position. The checkpoint still contained a continuation and 109 cursor history entries when the scan stopped. No completed watermark was set. This does not demonstrate a complete live import or recovery across a host crash.

The [July schema](https://static.modelcontextprotocol.io/schemas/2025-07-09/server.schema.json) uses snake case for package metadata and secret flags. The [September 16](https://static.modelcontextprotocol.io/schemas/2025-09-16/server.schema.json) and [October 17](https://static.modelcontextprotocol.io/schemas/2025-10-17/server.schema.json) fields used here match the existing projection. Keep the explicit allowlist. An additional path containing /mcp/registry/ for the September 29 identifier returned HTTP 404. A matching date alone does not establish compatibility.

## Diagnostic inventory

```sh
./mvnw -B -ntp -Dit.test=RegistryScanExperiment#inventoryCompatibility -Dmcphere.scan.live=true verify
```

This separate experiment parses rows individually, counts rejections and writes only accepted rows to a disposable database. It cannot certify completeness, publish results or advance the application checkpoint. Treat the two live scans as different observations of a changing source. Keep diagnostics aggregate-only. Never execute commands in records or resolve their endpoints.

## Measurement boundaries

The live probes used the same parser and PostgreSQL writer as the opt-in commands. The diagnostic run used a separate local harness before these commands were finalized. It stopped at the 2,000-page budget. Run the commands above to repeat the procedure, not to reproduce a fixed count from the live service.

A separate read-only inventory counted the following schema identifiers on the first 200,000 rows. The September 16 parser support landed locally during that observation.

| Schema | Rows |
|---|---:|
| 2025-07-09 | 1,192 |
| 2025-09-16 | 299 |
| 2025-09-29 | 5,146 |
| 2025-10-17 | 1,840 |
| 2025-12-11 | 191,460 |
| Unrecognized identifiers | 63 |

The isolated PostgreSQL inventory reached 2,000 pages in 1,407.767 seconds. Of 200,000 inputs, 199,937 produced changes and 63 were rejected for unsupported schema identifiers. The final database snapshot contained 63,437 servers, 199,937 versions, 229,540 profile revisions, 429,477 events and zero tombstones. Deletion behavior was exercised with controlled data. This run received a continuation at the limit. The diagnostic database held no import checkpoint. These are partial counts, not a catalog total or a successful production import.

## Quarantine and continuation on Flyway V4

The worker validates the server name, pinned version, official status and update time before handling an unknown schema. Invalid identity or official metadata stops the page. Official deletions use the normal final withdrawal path without parsing connection details. For unsupported active or deprecated entries, retain only the newest timestamp per name and version. Commit these markers with compatible records, cursor history and the checkpoint. Log the count after commit.

The [V4 view](../../src/main/resources/db/migration/V4__registry_quarantine.sql) hides Registry revisions at or before that timestamp, including direct ID reads. A strictly newer supported revision restores visibility unless withdrawn. Historical markers remain, so the marker count can exceed the number currently hidden. Other versions and sources are unaffected. Restore a pre-upgrade backup for rollback. Dropping markers could expose old profiles.

Run the bounded experiment explicitly with Docker and network access.

```sh
./mvnw -B -ntp '-Dit.test=RegistryScanExperiment#resumeAcrossQuarantine' -Dmcphere.scan.live=true verify
```

On 2027-01-02 the worker committed 110 pages, including two unsupported records, then a fresh worker continued for ten more pages in the same disposable database. In 85.328 seconds the two workers accepted 11,998 versions across 3,634 servers with 15,202 visible profiles and 27,200 events. Neither of the two markers matched a visible profile at or below its timestamp. The original start time remained unchanged. The database had 120 cursor entries, a pending continuation and no completed watermark. This proves bounded continuation only.

## Full scan and incremental verification

Run the opt-in `measureFullScan` command above. Each invocation starts a disposable database. Keep the process running across windows. After three committed pages the test replaces the worker and processes up to 2,000 pages per subsequent window. It checks the first request against the saved position, the original start time and cursor history. An I/O failure allows up to three retries per phase after 60, 120 and 240 seconds. An incomplete window without an I/O failure fails the test.

The terminal page must clear the active position and cursor history and commit the original start time. Only then does a fresh worker request updates from five minutes before that time. The incremental watermark must advance even if the source returns no changes. Both phases check for stale visible profiles. Aggregate counters reset between phases. Database totals include both phases.

## Verification and outstanding work

Local checks passed for 16 unit and 19 integration tests, 64 core checks, 57 demo checks and 23 Python tests. The upgrade test preserved profiles, an interrupted position and cursor history through V4. The mixed-page test rolled back both markers and writes on failure, then verified duplicate handling and direct ID filtering. A separate replay test confirmed recovery on newer supported data and final deletion with an unsupported schema. The isolated Compose installation passed 57 checks before and after restart. An earlier wrapper reused a stale random port after restart. Rediscovering the binding fixed the check. No CI result is available for these local changes.

## Completed live run on 2027-01-02 UTC

The full scan started at 07:48:54 UTC. Fresh workers resumed after pages 3, 2,003 and 4,003 within the same JVM and database. Each retained the original start time. The incremental scan began at 08:40:13 UTC and requested updates since 07:43:54 UTC (times shown to whole seconds).

| Phase | Pages | Accepted | Applied | Unsupported | Retries | Elapsed (ms) |
|---|---:|---:|---:|---:|---:|---:|
| Full | 4,326 | 432,468 | 432,468 | 74 | 0 | 3,078,756 |
| Incremental | 3 | 215 | 137 | 0 | 0 | 3,164 |

| Snapshot | Servers | Versions | Visible profiles | Markers | Events |
|---|---:|---:|---:|---:|---:|
| Full | 114,665 | 432,468 | 489,800 | 74 | 922,268 |
| After updates | 114,691 | 432,599 | 489,961 | 74 | 922,572 |

Both terminal commits cleared the cursor, active start and cursor history. The completed watermark advanced from the full scan start to the incremental start. Neither snapshot exposed profiles masked by quarantine. Of the 215 accepted updates, 78 caused no change. The source can change during traversal. These observations establish completion of the returned page sequence, not a point-in-time census or recovery from a host crash.

The targeted build passed 16 unit tests and the live experiment. The disposable database was separate from all serving installations. [CI on 674fb3d](https://github.com/mcphere-hq/mcphere/actions/runs/53274234061) passed the offline suite and both documentation builds. The live experiment ran locally.
