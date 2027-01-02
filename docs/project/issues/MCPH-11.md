# [MCPH-11] Extract tool and permission claims from GitHub

Use only approved public repositories. Treat README statements as leads for operator review.

## Acceptance criteria

- [x] Match the server and version to a repository and exact revision. Record the stable ID, ETag, archive status and release association.
- [x] Extract only explicit tool, authentication and permission claims. Link each claim to the source lines at that revision.
- [x] Check that a README alone cannot verify permissions. Test changed sources and unavailable repositories.
- [x] Never execute repository code or publish README contents or secrets.

## QMD case for v0.4.0

- [x] Pin one [QMD](https://github.com/tobi/qmd) release and commit. Cite exact lines for exposed search and retrieval tools, document writes and index writes. Mark missing evidence as unknown.
- [x] Compare claims with independent observations for the same profile, revision and environment where available. Separate tool capabilities from process permissions. Without current independent evidence, exclude the profile from read-only results.
- [x] Test the claims-only case and a changed revision using offline fixtures. Record reproducible results without running third-party code or adding a runtime dependency.

## Local progress — 2027-01-01

Offline root README citations require a matching repository ID, name, release tag and commit. Tests cover a moved tag, replacement repository, blank lines and a synthetic registry description claiming verified read-only access. The profile remains discoverable but fails both filters.

Passed 52 core checks, 53 demo checks and 25 Maven tests including PostgreSQL. An isolated Compose install passed 53 checks before and after restart with the same volume.

## Offline QMD review

Replayed the separately obtained README for [QMD v2.9.0](https://github.com/tobi/qmd/releases/tag/v2.9.0) at aa247d0ee2e5dc3b83e1270714c0f06ca94e2514. Operator-selected lines yielded five tool citations, an HTTP authentication warning and a CLI index update. The synthetic profile remained UNKNOWN and unverified. No third-party code ran.

Local checks passed (52 core, 53 demo, 27 Maven including PostgreSQL). Offline tests reject missing, archived, mismatched and changed sources. The [MCPH-34](MCPH-34.md) local preview shows seven source links. Independent runtime permissions remain unknown.

[Replay instructions and source review](../../development/MCPH-11-qmd.md)

## Acceptance evidence

[Implementation CI](https://github.com/mcphere-hq/mcphere/actions/runs/53199748871) passed on feae836. The [QMD replay](https://github.com/mcphere-hq/mcphere/blob/feae836/docs/development/MCPH-11-qmd.md) matched REST and MCP on seven citations. No independent QMD observation was available, so access stayed unknown and both strict filters excluded the synthetic profile. The review is offline and operator-selected.
