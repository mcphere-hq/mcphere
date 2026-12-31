# [MCPH-05] Measure search quality in English and Russian

Establish a reproducible baseline before tuning ranking.

## Acceptance criteria

- [ ] Label 30 positive queries and a separate negative set before testing.
- [ ] Return an acceptable profile in the top three for at least 24 of 30 queries. Allow no false permission confirmations in negative cases.
- [ ] Record the dataset version and all misses in the report.
