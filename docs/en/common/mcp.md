# Connect an MCP client

The catalog listens at `http://127.0.0.1:8080/mcp` over Streamable HTTP. Adjust the port to match the running instance. For VS Code, merge this entry into the servers section of .vscode/mcp.json.

```json
{
  "servers": {
    "mcphere": {
      "type": "http",
      "url": "http://127.0.0.1:8080/mcp"
    }
  }
}
```

Look for four read-only tools. Use `search_servers` to find profiles, `get_server` for the server card, `compare_profiles` to compare permissions and `get_setup` for setup instructions.

Starting with v0.2.0, pass the exact `updatedAt` from the selected profile to `get_setup`. If the result is `REFRESH_REQUIRED`, fetch the profile again and review its permissions before requesting another preview.

Ask the client to find a document search profile without write access. Expect A on sample data. Its example.invalid address is a preview. Do not execute instructions from third-party metadata.

## Connection formats in 0.3

Open profile A and choose a format under Connection. Use `vscode` for VS Code Local (`.vscode/mcp.json`), `claude-code` for Claude Code (`.mcp.json`) or `codex` for Codex (`.codex/config.toml`). The first two use JSON. Copy TOML for Codex. The demo URL is a placeholder.

Pass that code as `client` to `get_setup`. With `FORMAT_ONLY`, evidence covers a different client listed in `testedClient`. Check permissions separately in the selected client. Templates require a verified anonymous HTTP profile without extra inputs. Profile B shows OAuth guidance. Enter secrets only in your own client.

## Inspect a profile

Use `get_server` with a server ID from `search_servers`. For each profile, inspect `verificationStatus` and `access` separately. The values are `VERIFIED`, `NOT_VERIFIED` and `VERIFICATION_FAILED`. Only the first sets `verified=true`. Each item in `publisherClaims` has a `kind`, an optional tool name in `tool` and a pinned GitHub link in `citation`. Treat these as publisher statements. If `get_setup` reports `VERIFICATION_FAILED`, resolve the mismatch before connecting.

## Next page

Call `search_servers` with `{"q":"document","limit":1,"cursor":"start"}`. Pass each returned `nextCursor` as `cursor`, even after an empty page. Stop when no token remains. Keep the other arguments unchanged and omit `offset`.

Continue in the same process. Restart the search after five minutes, a process restart or cursor eviction. The catalog checks permissions on every page.
