# [MCPH-38] Reduce first-page latency for broad catalog searches

Part of #15 for v0.7.0 (#35). Two simultaneous unfiltered profile searches took 3,905 and 3,942 ms to return the first 20 results across 489,800 synthetic profiles.

- [x] Measure where first-page time goes and reduce it on the same fixture.
- [x] Compare the exact order, totals and access decisions with the existing search path. Include withdrawals, evidence expiry and source visibility.
- [x] Repeat the parallel-reader experiment, report first-page and continuation timings and verify the candidate in CI.

Local verification on 2027-01-02 UTC. Two parallel unfiltered searches of 489,800 synthetic profiles returned 20 results each. First-page times changed from 4476 and 4480 ms to 2685 and 2685 ms for LOCAL and from 3638 and 3638 ms to 863 and 863 ms for REGISTRY. Continuation p95 changed from 2.71 to 1.08 ms and 1.99 to 0.91 ms respectively. These are ordered local runs with the reference first. Warm caches may affect the comparison. The full Maven run passed 46 tests with no skips.

## Released in v0.7.0

[Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53298960660) passed on ab68ced. The local suite passed all 50 Maven tests with the optional experiments enabled. See [release verification](https://github.com/mcphere-hq/mcphere/issues/35).
