# [MCPH-05] Measure search quality in English and Russian

Establish a reproducible baseline before tuning ranking.

## Acceptance criteria

- [x] Label 30 positive queries and a separate negative set before testing.
- [x] Return an acceptable profile in the top three for at least 24 of 30 queries. Allow no false permission confirmations in negative cases.
- [x] Record the dataset version and all misses in the report.

2027-01-02 UTC: Dataset v1 on 1bcb927 scored 14/30 (RU 9/15, EN 5/15). All 16 misses were empty. No false read-only results in 8 controls. The bilingual candidate reached 30/30 on v1 and 16/20 on separate queries with 0/8 false read-only results. Local verification passed. [CI on 00e0c19](https://github.com/mcphere-hq/mcphere/actions/runs/53254639453) passed both jobs, including clean installation, PostgreSQL volume reuse and both documentation builds.
