# MCPH-05 bilingual search baseline

2027-01-02 UTC · OSS 1bcb927 · JDK 21 · dataset v1

The search returned an acceptable profile in the first three positions for **14 of 30** queries. The release target is 24. All 16 misses returned zero candidates. Changing the order of existing candidates alone cannot recover them.

| Language | Top-three hits | Empty | Nonempty misses | False read-only matches |
|---|---:|---:|---:|---:|
| Russian | 9/15 | 6 | 0 | 0/4 |
| English | 5/15 | 10 | 0 | 0/4 |

## Reproduce from the repository root

```sh
bash scripts/check-core.sh
java -cp target/demo demo.SearchBaseline
```

Run before rebuilding the demo JAR, which replaces the compiled test classes. The [runner](../../demo/SearchBaseline.java) uses [six synthetic profiles](../../src/main/java/ru/mcphere/sources/Samples.java) and the existing catalog search at a fixed UTC instant. A malformed control or an unsafe result fails the run. A score below target prints a diagnostic so the baseline remains reproducible.

The [positive labels](../../scripts/fixtures/search/v1/positive.tsv) were fixed before testing. Each row contributes two queries. A hit means at least one acceptable profile in the first three, with the indicated access filter applied separately. The [negative controls](../../scripts/fixtures/search/v1/negative.tsv) first require a matching profile and the expected reason without the filter. With read-only enabled, unknown mail permissions, task and document writes and expired document evidence must return no matches. The expiry control advances the clock from 2027-01-02 to 2037-01-02.

## All misses

Each ID refers to a positive pair. A dash means the query in that language succeeded.

| ID | Russian miss | English miss | Expected |
|---|---|---|---|
| 03 | найти страницу в документах | find a page in documents | A |
| 04 | — | edit pages | B |
| 05 | исправить документ | update document | B |
| 06 | — | application logs | C |
| 07 | — | search errors | C |
| 08 | ошибки в логах сервиса | service log errors | C |
| 10 | схема базы данных | database schema | D |
| 11 | найти строки в таблице | find rows in a table | D |
| 13 | изменить статус задачи | change task status | E |
| 15 | — | search emails by subject | F |

Two local runs produced identical output. After an isolated Compose restart, PostgreSQL-backed REST returned the same ordered top three for all 30 queries. The negative controls ran in memory. The sample descriptions are Russian and the tool names are English. This small corpus measures retrieval on known examples, not real-world ranking or latency.

[Candidate selection](../../src/main/java/ru/mcphere/catalog/CatalogStore.java) requires every retained term to match. For example, the table description contains «схемы», while query 10 uses «схема». For [MCPH-16](../project/issues/MCPH-16.md), compare normalization and retrieval methods before ranking. Freeze a separate held-out set before tuning. Keep v1 unchanged.
