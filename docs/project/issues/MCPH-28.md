# [MCPH-28] Release v0.3.0 — Connection Profiles

Users can prepare a connection profile for their chosen client after reviewing permissions. Track #25. This source release builds on Verified Permissions.

## Acceptance criteria

- [x] Demonstrate the same eligible revision in three supported client formats and validate each preview against its documented format.
- [x] Verify manual setup guidance, permission restrictions, changed revisions and withdrawals across the web catalog, REST and MCP.
- [x] Test clean installation and upgrade from v0.2.0, document compatibility and rollback, and reconcile the changelog with the candidate.
- [x] Obtain publication approval and verify the signed tag, CI, notes and source archives. Record the UTC publication date.

## Local candidate verification

Based on 479dfbd with local version and documentation changes. Verified VS Code CLI import, Claude Code project discovery pending user approval and Codex CLI TOML parsing without connecting to a sample endpoint. Core 46/46, demo 53/53, Python 23/23, Maven 25/25. Clean installation and restart passed 53 checks each. Upgrade and restore passed 36/53/36 checks with six profiles and 11 events unchanged. Flyway remained at V3.

Guide preview and live checks are tracked in #16.

## Candidate CI

[CI on e5cb78d](https://github.com/mcphere-hq/mcphere/actions/runs/53194404646) passed verify and docs, including clean installation and volume reuse. Deployment was skipped.

## Published on 2027-01-01 at 20:34:40 UTC

[Connection Profiles v0.3.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.3.0) is the stable Latest release. GitHub verified the signed tag and commit `2745f5be8de49bb98c7d01cfe76457f5f4c9fe987a1cd329ee8503829143e702`. [Final CI](https://github.com/mcphere-hq/mcphere/actions/runs/53195624683) passed both jobs. Published notes matched the prepared text. Both GitHub source archives matched all 199 files of the tagged tree.

[Documentation deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53195962588) passed. On 2027-01-01 UTC all 29 documentation routes responded and both [Russian](https://docs.mcphere.ru/ru/oss/0.3/mcp/) and [English](https://docs.mcphere.ru/en/oss/0.3/mcp/) client guides passed desktop and mobile checks. Both [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages showed v0.3 and linked to this release and the matching installation instructions.

[Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53195907463) passed both jobs on the signed release revision.
