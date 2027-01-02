# [MCPH-36] Release v0.6.0 — Registry Recovery

Track Registry Recovery in #13. Keep the release limited to this outcome.

- [x] Compare uninterrupted and resumed imports of the same input. Require matching visible records, no duplicate replay effects, preserved deletions and a successful incremental scan.
- [ ] Document measurements, limitations, upgrade and rollback. Verify clean installation, persistence, access controls and CI on the exact candidate.
- [x] Prepare bilingual guides, preserve the preceding guide line and review the changelog and notes.
- [ ] After approval verify the signed tag, GitHub Release, both source archives and live links on both sites in both languages.

## Upgrade and recovery

On 2027-01-02 UTC the signed v0.5.0 baseline and 674fb3d passed an isolated PostgreSQL 17.12 rehearsal. All 57 smoke checks passed at each stage: original samples, V3 to V4 upgrade, restart, V4 restore and V3 rollback. Restores used two fresh databases in the same disposable cluster. Catalog rows, events, sequences, the interrupted checkpoint and two seen cursors matched. The V4 backup retained quarantine and blocked direct lookup. The V3 snapshot predates that marker. Reconcile later changes before reopening access.

Synthetic data only. Review tables were empty. Final candidate verification, bilingual guides, release and site checks remain open.

## Guide preparation

The English and Russian 0.6 guide previews passed both root and /mcphere/ builds. All six archived 0.5 topics match v0.5.0 byte for byte. Chromium passed at 390 and 1440 pixels, including fallback from Registry sync to the 0.5 index. All 55 local routes returned HTTP 200. Pages artifact checks passed. Verify source and recovery links after tagging. Final release checks and deployment remain open.

## Source candidate

Local verification passed on 2027-01-02 UTC. The 0.6.0 build passed 64 core checks, 57 demo checks, 23 Python tests and 35 Maven tests with zero skips. Clean installation, restart, the upgrade from v0.5.0 and both restores passed 57 smoke checks per stage. Both guide builds passed. Local ZIP and tar.gz archives contain 248 source files each. Final CI, signed tag, GitHub archives and live site checks remain open.
