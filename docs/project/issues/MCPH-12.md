# [MCPH-12] Independently verify one real distribution

Use the evidence mechanism from MCPH-04 with an independently reproducible test record.

## Acceptance criteria

- [x] Record version, transport, client, environment, actions, required permissions and expiry.
- [x] Compare decisions for the same profile in the web UI, REST and MCP.
- [x] Repeat after changing the distribution and after expiration. Confirm that verification no longer applies.

## Local verification on 2026-12-31

Registry release `io.github.modelcontextprotocol/server-time` 2026.12.25, updated 2026-12-25T23:47:51.379372Z. Profile `R-153f2179-1ada-3d89-b377-65a20ae02a04`. PyPI wheel `mcp-server-time==2026.12.25`, SHA-256 `b9b6450e3624f35adce15aaa5adb88cf0e4d3ff028f88529474928e22b0eac1c`. Environment `linux-docker-isolated-time`, Linux arm64, Python 3.12.16, MCP SDK 2.4.1, Codex CLI 0.180.0 over STDIO. No credentials. Valid through 2027-01-30 UTC.

### Reproduction

1. Build a disposable Python 3.12 slim image with the pinned wheel and verify the digest in the pip install report. Run `mcp-server-time --local-timezone=UTC` over stdin and stdout as UID/GID 65534 with no network, no host mounts, a read-only root filesystem, all capabilities dropped and no new privileges.
2. In an isolated Codex app-server thread list tools and invoke each directly. Check server version on every response. Observed all three tools below. The operator labels `clock.read` and `timezone.read` describe resource access in this test, not OAuth scopes.
   - `get_current_time` in UTC agreed with the host clock within 60 seconds.
   - `convert_time` converted 12:00 UTC to 21:00 Asia/Tokyo.
   - `get_time_ago` with hours_ago=1 in UTC returned one hour earlier within ten seconds.
3. Use the review draft for the exact revision. Record the three operations as READ, auth NONE and the environment above. Keep the operator file local. With samples off, search for `server-time` unfiltered and with access=read-only and verified=true in Chromium, REST and Codex via MCPHere.
4. Repeat with separate test copies of the observation. Change only the evidence release version to 0.0.0-test for a revision mismatch. For expiry set checkedAt to 2026-12-29 and validUntil to 2026-12-30. Do not overwrite the live record.

All three interfaces agreed. Unfiltered search always returned the same profile. Strict search returned one profile for current evidence (READ_ONLY_MATCH) and none without evidence or with a different version (INSUFFICIENT_EVIDENCE) or expired evidence (EVIDENCE_EXPIRED). These observations apply only to the tested distribution and environment. They do not establish the behavior of an unrestricted installation.
