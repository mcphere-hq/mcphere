# [MCPH-02] Verify MCP Registry synchronization

Test the actual response format and recovery after an interrupted sync.

## Acceptance criteria

- [x] Save a sanitized page and test two pages with an opaque cursor.
- [x] Cover replay, HTTP 429, schema errors, timestamp conflicts and deletions.
- [x] Check that interrupted scans preserve the global watermark and stale pages cannot restore deleted profiles.

**Done** · GitHub Actions passed on 2026-12-31. [Verification](../../VERIFICATION.md) covered PostgreSQL 17 and an HTTP test server. A full Registry scan remains a separate task.
