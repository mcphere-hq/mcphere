# [MCPH-17] Keep pagination stable during catalog updates

Use MCPH-15 measurements to evaluate pagination on large catalogs.

## Acceptance criteria

- [x] Record PostgreSQL query plans and memory use for empty and narrow searches.
- [x] Compare offset pagination with a cursor bound to filters and visibility scope.
- [x] Test updates and withdrawals between pages. Check for skipped eligible results and hidden record exposure.

## Local baseline — 2027-01-02 UTC

PostgreSQL 17.12 reproduced a duplicate after insertion and a missing unchanged result after withdrawal in both grouping modes. An experimental ordered ID cursor rechecked eligibility and passed the small fixture. Changed filters, source scope, invalid positions and expiry were rejected.

With 12,001 synthetic profiles, empty search returned 12,001 candidates for a page of 20. Mean JVM allocations rose from 117.00 MiB at offset 0 to 171.33 MiB at offset 10,000. Narrow search returned 120 candidates. Both plans scanned all profile revisions. Local checks passed (64 core, 57 demo, 40 Maven, zero skips).

## Local implementation — 2027-01-02 UTC

Web search now uses a process-local cursor. REST and MCP accept cursor=start and retain legacy offset support. Continuations recheck permissions and load candidates by ID. Tests passed for both grouping modes, scope changes, expiry, withdrawals, reranking and page refill.

A warm page at position 10,000 measured 107.69 ms p95 with offset and 0.67 ms with an existing cursor on the same 12,001-profile fixture. This excludes the initial scan and traversal. Local checks passed (43 Maven, 64 core, 61 demo). Isolated Compose passed 61 checks before and after restart. Chromium loaded page two at 390 and 1440 pixels.

## Concurrent readers on 2027-01-02 UTC

Local opt-in PostgreSQL test on 114,665 synthetic servers and 489,800 profiles. Eight filtered searches and two full searches checked 4,200 positions across two workloads. Continuation p95 was 3.13 ms filtered and 2.22 ms unfiltered. Full first pages took 3,905 and 3,942 ms. The approximate JVM heap delta after two full searches was 56.05 MiB. A third full search evicted one active cursor under the shared one-million-ID limit. This run used a static dataset.

## Released in v0.7.0

[Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53298960660) passed on ab68ced. The local suite passed all 50 Maven tests with the optional experiments enabled. See [release verification](https://github.com/mcphere-hq/mcphere/issues/35).
