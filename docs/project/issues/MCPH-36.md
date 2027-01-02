# [MCPH-36] Release v0.6.0 — Registry Recovery

Track Registry Recovery in #13. Keep the release limited to this outcome.

- [x] Compare uninterrupted and resumed imports of the same input. Require matching visible records, no duplicate replay effects, preserved deletions and a successful incremental scan.
- [x] Document measurements, limitations, upgrade and rollback. Verify clean installation, persistence, access controls and CI on the exact candidate.
- [x] Prepare bilingual guides, preserve the preceding guide line and review the changelog and notes.
- [x] After approval verify the signed tag, GitHub Release, both source archives and live links on both sites in both languages.

## Upgrade and recovery

On 2027-01-02 UTC the signed v0.5.0 baseline and 674fb3d passed an isolated PostgreSQL 17.12 rehearsal. All 57 smoke checks passed at each stage: original samples, V3 to V4 upgrade, restart, V4 restore and V3 rollback. Restores used two fresh databases in the same disposable cluster. Catalog rows, events, sequences, the interrupted checkpoint and two seen cursors matched. The V4 backup retained quarantine and blocked direct lookup. The V3 snapshot predates that marker. Reconcile later changes before reopening access.

Synthetic data only. Review tables were empty. This baseline preceded the final candidate.

## Guide preparation

The English and Russian 0.6 guide previews passed both root and /mcphere/ builds. All six archived 0.5 topics match v0.5.0 byte for byte. Chromium passed at 390 and 1440 pixels, including fallback from Registry sync to the 0.5 index. All 55 local routes returned HTTP 200. Pages artifact checks passed. See the live results below.

## Source candidate

Local verification passed on 2027-01-02 UTC. The 0.6.0 build passed 64 core checks, 57 demo checks, 23 Python tests and 35 Maven tests with zero skips. Clean installation, restart, the upgrade from v0.5.0 and both restores passed 57 smoke checks per stage. Both guide builds passed. Local ZIP and tar.gz archives contain 248 source files each. Final checks are recorded below.

## Published on 2027-01-02 at 09:28:50 UTC

- [GitHub Latest at verification](https://github.com/mcphere-hq/mcphere/releases/tag/v0.6.0) is a public stable source release. Signed tag v0.6.0 resolves to 67bb66567e102f605b4082c2bcaf0a906152d0ca12e7b1826fbc58ba25c85cd3. GitHub verified the tag and both release commits.
- [Main CI](https://github.com/mcphere-hq/mcphere/actions/runs/53277791833) and [tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53278271285) passed both jobs. Deployment was skipped. Both GitHub archives matched all 248 files in the tagged tree. The published release notes matched the prepared text.
- [Pages deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53279218717) published the [Russian](https://docs.mcphere.ru/ru/oss/0.6/registry/) and [English](https://docs.mcphere.ru/en/oss/0.6/registry/) guides on 2027-01-02 UTC. All 55 HTTPS routes passed, including the v0.6.0 installation links and both changelogs. Chromium verified desktop search. Separate checks confirmed the Registry sync fallback to the 0.5 index at 390 and 1440 pixels in both languages.
- Verified [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages over HTTPS on 2027-01-02 UTC at 390 and 1440 pixels. Both show v0.6, link to v0.6.0 and open the matching 0.6 installation guide.
