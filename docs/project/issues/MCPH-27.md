# [MCPH-27] Prepare a connection profile for the selected client

After reviewing permissions, a user can choose a supported client and preview its configuration for the same profile revision. Build on #12.

## Acceptance criteria

- [x] Document the supported client and transport combinations and validate VS Code Local, Claude Code and Codex against fixtures.
- [x] Show the selected client, transport and required manual inputs. Return a copyable preview only for supported and eligible combinations.
- [x] Return actionable guidance without a configuration for unsupported clients or missing prerequisites. Withhold configuration on revision changes and withdrawals.
- [x] Keep permission checks consistent across the web catalog, REST and MCP. Never run servers, edit client files or request secret values.

## Local verification

VS Code Local, Claude Code and Codex fixtures cover the same anonymous HTTP revision. FORMAT_ONLY keeps the original tested client visible. OAuth, stale revisions and unsupported clients return no configuration.

Core (46) and demo (53) checks passed. Maven verified 12 unit and 13 integration tests including PostgreSQL. All 53 API checks passed before and after the Compose restart on the same volume. Chromium covered all three formats, simulated TOML clipboard writes, OAuth and a simulated stale copy at 320, 390 and 1440 px. Codex CLI 0.180.0 parsed the generated TOML as Streamable HTTP in an isolated CODEX_HOME. No connection to the sample endpoint was attempted. [CI on 479dfbd](https://github.com/mcphere-hq/mcphere/actions/runs/53192217495) passed both jobs, including clean installation and PostgreSQL volume reuse. Live client compatibility belongs to #26.
