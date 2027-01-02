# [MCPH-16] Improve English and Russian search

Use the MCPH-05 baseline to compare ranking, full-text search and bilingual normalization.

## Acceptance criteria

- [x] Compare methods on a fixed dataset and reserve a separate set for final evaluation.
- [x] Measure empty results, top-three hits, p95 latency and rows read.
- [x] Ensure every search method preserves access filters.

2027-01-02 UTC: Tested locally on six synthetic profiles. Substring, full-text and bilingual methods scored 14/30, 17/30 and 30/30. On 20 separate queries they scored 9, 10 and 16 hits. Each method passed 8 negative controls. Candidate p95 on the separate queries was 256, 328 and 346 microseconds respectively, with six logical rows per query. All four bilingual misses were empty. Maven, demo, upgrade and restart checks passed. [CI on 00e0c19](https://github.com/mcphere-hq/mcphere/actions/runs/53254639453) passed both jobs, including clean installation, PostgreSQL volume reuse and both documentation builds.
