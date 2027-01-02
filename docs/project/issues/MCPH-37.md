# [MCPH-37] Release v0.7.0 — Stable Pagination

Track Stable Pagination in #15. Keep the release limited to this outcome.

- [x] Verify traversal across concurrent updates, ties and withdrawals. Reject cursor reuse across filters or visibility scopes and check web, REST and MCP for hidden results.
- [x] Document measurements, limitations, upgrade and rollback. Verify clean installation, persistence, access controls and CI on the exact candidate.
- [x] Check that the v0.7.0 candidate includes the corrected Registry README and release records for v0.3.0 through v0.6.0. List these documentation corrections under Fixed.
- [x] Prepare bilingual guides, preserve the preceding guide line and review the changelog and notes.
- [x] After approval verify the signed tag, GitHub Release, both source archives and live links on both sites in both languages.

## Released in v0.7.0

[v0.7.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.7.0) shipped on 2027-01-02 UTC. Both GitHub source archives matched all 267 files from the signed tag. [Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53298960660) passed on ab68ced. The local suite passed all 50 Maven tests with the optional experiments enabled.

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53299987891) published ab68ced on 2027-01-02 UTC. All 65 routes passed across versions 0.1 through 0.7. Version switching passed in Chromium at 390 and 1440 pixels. Desktop search passed in [Russian](https://docs.mcphere.ru/ru/oss/0.7/) and [English](https://docs.mcphere.ru/en/oss/0.7/). Both installation guides link to v0.7.0.

The [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages showed v0.7 and linked to v0.7.0 and the matching installation guides. HTTPS and www redirects passed on 2027-01-02 UTC.
