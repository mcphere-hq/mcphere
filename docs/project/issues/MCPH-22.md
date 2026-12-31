# [MCPH-22] Automate isolated MCP profile verification

Automate the independent Time check from MCPH-12 outside the catalog application.

## Acceptance criteria

- [x] Use an explicitly approved local Docker image and an isolated Codex client. Never run commands supplied by catalog metadata.
- [x] Match the reviewed Registry revision and package, verify the tool inventory, server version and three clock operations.
- [x] Reject drift, errors and timeouts. Produce a reviewable candidate without overwriting active evidence.
- [x] Exercise failure cases and a real isolated run. Document how to repeat the check.

## Local results on 2026-12-31

The isolated Codex CLI 0.180.0 run tested mcp-server-time 2026.12.25 on Linux arm64 with Python 3.12.16 and MCP SDK 2.4.1. The local Docker image ID was sha256:e5d9c68db91105ffd6197bb6153c7d07b5ce89471f19af1558d63acc87791bba. The client saw exactly three tools. Current UTC, one hour ago and 12:00 UTC to 21:00 Asia/Tokyo passed. The candidate matched the reviewed release in #10. An isolated application accepted the candidate and showed the same single strict match in Chromium, REST and MCP. The active observation was left untouched.

Ten offline tests passed. Maven verified nine unit and seven integration tests, including PostgreSQL.
