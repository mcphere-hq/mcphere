# [MCPH-35] Release v0.5.0 — Bilingual search

Prepare the bilingual search source release. Track the [baseline](https://github.com/mcphere-hq/mcphere/issues/5) and [comparison](https://github.com/mcphere-hq/mcphere/issues/14).

- [x] Verify at least 24/30 top-three hits, separate evaluation results and zero false read-only confirmations.
- [x] Check the signed candidate, CI, clean install, upgrade, restart and rollback.
- [x] Review notes and bilingual 0.5 guides, preserving the 0.4 snapshot.
- [x] Verify the signed tag, GitHub release and both source archives.
- [x] Verify the live guides and homepage links in English and Russian.

Local verification on 2027-01-02 UTC: signed candidate 00e0c19 passed 64 core, 57 demo, 23 Python and 30 Maven tests. A clean installation passed 57 checks. Upgrade and restart passed 57 each, rollback to a clean v0.4.0 source tree passed 55. Profile checksums, row versions, cluster ID and event count matched. The comparison scored 30/30 on development queries and 16/20 on separate queries with 0/8 false read-only results. Both guide builds passed and six archived topics matched the previous tag. [CI on 00e0c19](https://github.com/mcphere-hq/mcphere/actions/runs/53254639453) passed both jobs, including clean installation, PostgreSQL volume reuse and both documentation builds.

Published [v0.5.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.5.0) at 2027-01-02T06:10:40Z as Latest. GitHub verified the signed tag and [commit c4b4fef](https://github.com/mcphere-hq/mcphere/commit/c4b4fef9d667a537070c56aba4bd6f0a11fe5b67627764f113b704b2d1ba5910). [Main CI](https://github.com/mcphere-hq/mcphere/actions/runs/53255234346) and [tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53255432381) passed. Each GitHub source archive (ZIP and tar.gz) matched all 233 tracked release files byte for byte. On 2027-01-02 UTC, all 45 [documentation](https://docs.mcphere.ru/) routes passed. Both [homepages](https://mcphere.ru/) showed v0.5 and linked to v0.5.0 and the matching localized installation instructions. Verified both languages at 390 and 1440 px.
