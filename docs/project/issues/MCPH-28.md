# [MCPH-28] Release v0.3.0 — Connection Profiles

Users can prepare a connection profile for their chosen client after reviewing permissions. Track #25. This source release builds on Verified Permissions.

## Acceptance criteria

- [x] Demonstrate the same eligible revision in three supported client formats and validate each preview against its documented format.
- [x] Verify manual setup guidance, permission restrictions, changed revisions and withdrawals across the web catalog, REST and MCP.
- [x] Test clean installation and upgrade from v0.2.0, document compatibility and rollback, and reconcile the changelog with the candidate.
- [ ] Obtain publication approval and verify the signed tag, CI, notes and source archives. Record the UTC publication date.

## Local candidate verification

Based on 479dfbd with local version and documentation changes. Verified VS Code CLI import, Claude Code project discovery pending user approval and Codex CLI TOML parsing without connecting to a sample endpoint. Core 46/46, demo 53/53, Python 23/23, Maven 25/25. Clean installation and restart passed 53 checks each. Upgrade and restore passed 36/53/36 checks with six profiles and 11 events unchanged. Flyway remained at V3.

The changelog is under Unreleased. Final revision CI, publication approval, signed tag, archive checks and UTC release date remain pending. Guide preview and live checks are tracked in #16.
