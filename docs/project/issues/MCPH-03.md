# [MCPH-03] Separate operator, editor and reader permissions

Allow authorized editors to add verification evidence.

## Acceptance criteria

- [x] Document the permission matrix and enforce it on the server.
- [x] Prevent readers from modifying profiles or sources, including by direct ID.
- [x] Record the author and reason for each change. Test allowed and denied operations.

## Local verification

Editors submit pending evidence. Operators inspect, approve and revoke it. The authenticated account supplies the actor. Source visibility and the exact active revision are checked on the server. Profile imports and source settings remain deployment operations. MCP tools remain read-only.

All 11 unit and 13 integration tests passed, including denial by direct ID, approval after expiry or withdrawal, revision changes and rollback on audit failure. The 45 core checks, 23 offline Python tests and 32 demo checks passed. A separate Compose installation passed 32 checks before and after restart with the same PostgreSQL volume.

[CI on 5ee29bd](https://github.com/mcphere-hq/mcphere/actions/runs/53052474491) passed, including a clean install and restart with the same database volume.
