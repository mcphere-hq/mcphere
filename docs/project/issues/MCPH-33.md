# [MCPH-33] Release v0.4.0 — GitHub permission claims

Ship one outcome from [MCPH-11](https://github.com/mcphere-hq/mcphere/issues/9). Readers can trace a publisher claim to the exact source revision and distinguish it from independent verification.

## Acceptance criteria

- [x] Reproduce the pinned QMD example offline, including document access, index writes and missing evidence.
- [x] Verify that claims alone never grant read-only eligibility. Cover changed revisions and unavailable sources.
- [x] Check the web, REST and MCP results, both guide languages, clean installation, upgrade from v0.3.0 and rollback.
- [ ] Review the changelog, draft notes, CI and source archives against the tested revision.
- [ ] After approval, verify the signed tag, GitHub release, UTC publication date and both live sites.

## Acceptance evidence

Local candidate based on feae836 passed 58 core, 55 demo, 23 Python and 29 Maven tests. Clean install, upgrade from v0.3.0 and restart passed 55 checks each. The restored v0.3.0 stack passed 53. Profiles and events matched. Both guide languages and version switching passed. Final release CI, tag, publication and live checks remain pending.
