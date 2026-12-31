# [MCPH-04] Bind permission evidence to the exact distribution

Distinguish verified profiles from ordinary Registry entries.

## Acceptance criteria

- [x] Bind evidence to the version, distribution, client, environment and expiration date.
- [x] Check that the web UI, REST and MCP reach the same decision for a real entry.
- [x] Invalidate evidence when the address, package, permissions or tools change. Exclude unknown permissions from read-only results.

**Done** · GitHub Actions passed on 2026-12-31. [Verification](../../VERIFICATION.md) covered a real entry with unknown permissions and a synthetic positive case. Release requires independent evidence for a real distribution.
