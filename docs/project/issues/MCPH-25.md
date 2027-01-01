# [MCPH-25] Release v0.2.0 — Verified Permissions

Users can tell which permissions were observed for a specific profile and environment before connecting. Track #3, #10, #11, #12, #20 and #21. The revision check in #12 protects the existing preview. New client formats and connection guidance belong to v0.3.0.

## Acceptance criteria

- [x] Repeat isolated read and write checks and validate the reader, editor and operator roles, denied writes and audit history.
- [x] Compare current, write-capable, unknown, expired and mismatched evidence in the UI, REST and MCP. Repeat the Codex scenario.
- [x] Verify that existing previews disclose no configuration for a missing, changed or withdrawn revision.
- [ ] Test installation and upgrade from v0.1.0, document rollback and reconcile the changelog with the tagged diff.
- [ ] Obtain publication approval, verify the signed tag, CI, notes and source archives, then record the UTC publication date.

## Local candidate verification on 2027-01-01

Local v0.2.0 candidate based on 8fdddf2 with uncommitted changes. Four isolated probes, 24 Maven tests and nine direct Codex calls passed. Chromium, REST and MCP agreed on all five profiles. Only the current read-only profile passed both filters. A V2 to V3 upgrade preserved six profiles and 11 events. Fresh install, restart and upgrade each passed 36 checks. Restoring the pre-upgrade dump separately and running v0.1.0 passed 32 checks. The application fingerprint matched the earlier upgrade and rollback tests. The repeat passed 46 core, 36 demo, 23 Python and 24 Maven tests. A clean PostgreSQL installation and restart passed 36 checks each with the same six profiles and 11 events. Both documentation builds passed. The candidate diff was reviewed against v0.1.0. Final CI and publication checks remain open.
