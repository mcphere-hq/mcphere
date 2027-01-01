# [MCPH-13] Test MCPHere in Codex

Verify all four read-only operations before adding MCP tools.

## Acceptance criteria

- [x] Connect to a local catalog with sample data and list all four tools.
- [x] Find profile A without write access, compare A and B, retrieve details and preview setup.
- [x] Confirm that read-only searches exclude profiles with unknown permissions. Save a sanitized test record.

## Local verification on 2026-12-31

Codex CLI 0.180.0 connected to a local MCPHere 0.1.0 instance over Streamable HTTP at `/mcp` with PostgreSQL 17, sample data and Registry sync disabled. The checkout was at 8ba176f. An ephemeral Codex app-server thread listed exactly four tools via `mcpServerStatus/list`. All had `readOnlyHint=true`.

Seven direct calls via `mcpServer/tool/call` passed. This checks client integration without model-driven tool selection.

- `search_servers` for “поиск по документам” with `access=read-only` returned only A.
- `get_server` with the returned server ID showed A and B. B uses OAuth.
- `compare_profiles` for A,B reported only `documents.write` as additional for B.
- `get_setup` for VS Code returned PREVIEW for A with an example.invalid URL and INSTRUCTIONS with no generated configuration for B.
- `search_servers` for “почта” returned F with unknown permissions without the filter and no results with the read-only filter.

No sample server was contacted. The client configuration was temporary.

## Model-driven check on 2026-12-31

A separate Codex CLI 0.180.0 session received a Russian request for document search without write access, a comparison and VS Code settings. The prompt named no catalog or tool.

The model called `search_servers` twice (read-only for VS Code, then unfiltered), `get_setup` for A and `compare_profiles` for A,B. It identified the write permission on B and explained why A's example.invalid endpoint cannot be used. It did not call `get_server` in this run.

The model also consulted external documentation and recommended QMD outside the sample catalog. MCPHere did not supply or verify that recommendation. This run demonstrates automatic tool selection and demo recognition. It does not establish a working third-party connection.

## Registry-only client check on 2026-12-31

With samples and scheduled imports disabled, a one-off import through RegistryPage and CatalogImport added Context7 4.9.22 and GitHub MCP Server 2.4.2. Replay changed zero releases. Both the REST API and Codex CLI returned four profiles in total, one HTTP and one STDIO per server. Codex discovered all four MCPHere tools. Search and direct server lookup agreed before and after an application restart. The read-only filter excluded all four profiles because permission evidence was unknown. No third-party server was installed or run. Independent verification remains tracked in MCPH-12.

## Local candidate verification on 2027-01-01

Codex CLI 0.180.0 discovered four read-only tools over Streamable HTTP. All nine direct calls passed against the local v0.2.0 candidate, including profile comparison, OAuth instructions, exclusion of unknown access and empty configuration for missing or stale updatedAt. This repeat did not test model-driven selection.

Released in [v0.2.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.2.0). [CI on 92bd594](https://github.com/mcphere-hq/mcphere/actions/runs/53171284143) passed.
