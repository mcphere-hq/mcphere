# [MCPH-33] Release v0.4.0 — GitHub permission claims

Ship one outcome from [MCPH-11](https://github.com/mcphere-hq/mcphere/issues/9). Readers can trace a publisher claim to the exact source revision and distinguish it from independent verification.

## Acceptance criteria

- [x] Reproduce the pinned QMD example offline, including document access, index writes and missing evidence.
- [x] Verify that claims alone never grant read-only eligibility. Cover changed revisions and unavailable sources.
- [x] Check the web, REST and MCP results, both guide languages, clean installation, upgrade from v0.3.0 and rollback.
- [x] Review the changelog, draft notes, CI and source archives against the tested revision.
- [x] After approval, verify the signed tag, GitHub release, UTC publication date and both live sites.

## Acceptance evidence

Local candidate based on feae836 passed 58 core, 55 demo, 23 Python and 29 Maven tests. Clean install, upgrade from v0.3.0 and restart passed 55 checks each. The restored v0.3.0 stack passed 53. Profiles and events matched. Both guide languages and version switching passed.

[GitHub Latest](https://github.com/mcphere-hq/mcphere/releases/tag/v0.4.0) published the signed tag v0.4.0 at 2027-01-02T03:48:08Z. The tag resolves to 1bcb9277b078b86aa9233c5b09be1dbae8007b3c6d5e1a020858c83e367acb4f. [Main CI](https://github.com/mcphere-hq/mcphere/actions/runs/53243925524) and [tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53244152248) passed. All 216 files matched the tag in each GitHub source archive.

On 2027-01-02 UTC, verified 37 HTTPS routes after [deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53244170641), including [Russian](https://docs.mcphere.ru/ru/oss/0.4/search/) and [English](https://docs.mcphere.ru/en/oss/0.4/search/) guides. Verified the v0.4 label, exact release and installation links on the [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages at 390 and 1440 px.
