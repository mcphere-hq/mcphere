# [MCPH-34] Distinguish verification outcomes from GitHub publisher claims

Support [MCPH-11](https://github.com/mcphere-hq/mcphere/issues/9) in v0.4.0. Readers need to tell a missing check from a documented mismatch.

## Acceptance criteria

- [x] Return NOT_VERIFIED, VERIFIED or VERIFICATION_FAILED consistently in catalog results, REST and MCP. Preserve the verified boolean.
- [x] Require an explicit current mismatch for failure. Missing, stale or unrelated observations must never imply failure.
- [x] Keep GitHub citations separate from access decisions. Show pinned links on the profile card after visibility checks.
- [x] Demonstrate the QMD case locally without executing it. Verify strict read-only filtering, changed revisions and client parity.

## Local verification

The synthetic QMD 2.9.0 card returned the same seven pinned publisher citations over REST and MCP. Status was NOT_VERIFIED. Both verified-only and read-only searches excluded it. Chromium checked the dialog at 390 and 1280 px. No QMD code ran.

An integration test covered pending, approved and revoked mismatches through PostgreSQL, REST and the MCP adapter. Core checks covered stale or unrelated observations and blocked setup. Passed 58 core checks, 55 demo checks, 29 Maven tests and 55 checks before and after Compose restart with volume reuse. [CI on feae836](https://github.com/mcphere-hq/mcphere/actions/runs/53199748871) passed verification and documentation checks, including clean installation and PostgreSQL volume reuse. Deployment was skipped.
