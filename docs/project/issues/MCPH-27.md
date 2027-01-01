# [MCPH-27] Prepare a connection profile for the selected client

After reviewing permissions, a user can choose a supported client and preview its configuration for the same profile revision. Build on #12.

## Acceptance criteria

- [ ] Document the supported client and transport combinations and validate at least two client formats against fixtures.
- [ ] Show the selected client, transport and required manual inputs. Return a copyable preview only for supported and eligible combinations.
- [ ] Return actionable guidance without a configuration for unsupported clients or missing prerequisites. Withhold configuration on revision changes and withdrawals.
- [ ] Keep permission checks consistent across the web catalog, REST and MCP. Never run servers, edit client files or request secret values.
