# [MCPH-15] Test a full Registry scan and recovery

After MCPH-02, measure adapter behavior against the full catalog in an isolated test database.

## Acceptance criteria

- [x] Record page, version, profile and rejection counts, elapsed time and the final checkpoint.
- [x] Test resumption after interruption, duplicate-free replay, deletion and a subsequent incremental scan.
- [x] Verify diagnostics for incompatible pages without logging sensitive data.

## 2027-01-02 UTC

Local PostgreSQL 17 tests matched continuous and resumed imports, including rollback, event counts, deletion, stale replay and direct lookup. Incompatible input preserved the checkpoint and diagnostics excluded fixture secrets.

The baseline stopped on page 4. After adding three dated schema identifiers, the live worker restarted after page 3 and committed 109 pages (10,900 versions, 13,761 visible profiles). It stopped on an unrecognized schema path on page 110. The completed watermark remained unset. The isolated diagnostic inventory reached the 2,000-page limit in 1,407.767 seconds with a continuation. Of 200,000 rows, 199,937 versions were accepted and 63 rows were rejected for unsupported schema identifiers. Final counts were 63,437 servers, 229,540 profile revisions and 429,477 events. This separate experiment did not update the application checkpoint.

Local checks passed for 33 Maven tests, 64 core checks, 57 demo checks, 23 Python tests and 57 checks each on installation and restart. A bounded worker test resumed from the next page. These results predate quarantine. No CI run for these changes.

## Quarantine follow-up

Local Flyway V4 tests passed for migration, rollback, direct lookup, duplicate markers, recovery with newer supported data and final withdrawal even with an unsupported schema. Invalid official status still stops the page.

On 2027-01-02 the live worker committed 110 pages, then a second worker in the same process resumed for 10 pages. In 85.328 seconds the import accepted 11,998 versions across 3,634 servers, quarantined two entries and produced 15,202 visible profiles and 27,200 events. No stale profiles were visible. A continuation remains and the completed watermark is unset.

35 Maven tests, 64 core checks, 57 demo checks, 23 Python tests and 57 Compose checks before and after restart passed locally. No CI result yet. The full run below supersedes this bounded result.

## Full scan follow-up

Tested locally on 2027-01-02 UTC. Workers resumed after pages 3, 2,003 and 4,003. Full scan completed in 3,078.756 seconds with 4,326 pages, 114,665 servers, 432,468 versions, 489,800 visible profiles and 74 unsupported records quarantined. No retries.

The incremental scan took 3.164 seconds across three pages with 215 accepted records, 137 changes and no additional quarantine entries or retries. Final totals were 114,691 servers, 432,599 versions and 489,961 visible profiles. Both scans cleared cursor history and the active position. The completed watermark advanced from 07:48:54 to 08:40:13 UTC. No masked profiles were visible. Targeted Maven verification passed. [CI on 674fb3d](https://github.com/mcphere-hq/mcphere/actions/runs/53274234061) passed verification, clean installation, PostgreSQL volume reuse and both documentation builds. Deployment was skipped.
