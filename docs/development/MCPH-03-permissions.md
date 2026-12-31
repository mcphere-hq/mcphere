# Evidence review permissions

[Issue #3](https://github.com/mcphere-hq/mcphere/issues/3) · [REST API](../API.md)

This feature is available in the Spring application under development for v0.2.0. The demo and the four MCP tools remain read-only. Catalog visibility still depends on deployment settings. An account never expands the visible source set.

| Operation | Reader or existing anonymous client | Editor | Operator |
|---|---|---|---|
| Search, inspect visible profiles and download eligible Registry drafts | Yes | Yes | Yes |
| Submit evidence for a current, visible profile | No | Yes | Yes |
| Inspect a submission and its audit trail | No | No | Yes |
| Approve pending evidence or revoke active evidence | No | No | Yes |

Profile imports, source configuration and the startup verification file remain deployment operations. No role grants an HTTP endpoint to change them. A deployment administrator controls the database and startup files outside this audit trail.

## Enable reviews locally

Keep the server on loopback. Assign each reviewer a distinct account and a random 32-byte token encoded as 64 lowercase hex characters. Generate the token privately and store it in a password manager. For example, on macOS, run these commands in a private shell with tracing off. The first output is the secret to save. The second is the digest to configure.

```sh
token=$(openssl rand -hex 32)
printf '%s\n' "$token"
printf '%s' "$token" | shasum -a 256
unset token
```

Set MCPHERE_ENVIRONMENT to a named deployment such as lab. Set MCPHERE_REVIEW_ACCOUNTS to a comma-separated list of name:ROLE:digest entries with no spaces. Replace the placeholders below with distinct lowercase SHA-256 digests of the token text, excluding any newline.

```text
MCPHERE_ENVIRONMENT=lab
MCPHERE_REVIEW_ACCOUNTS=sam:EDITOR:<digest1>,kim:OPERATOR:<digest2>
```

Names accept 1–64 ASCII letters, digits, dots, underscores or hyphens. Roles are READER, EDITOR and OPERATOR. Duplicate names or digests and malformed entries prevent startup. Empty configuration disables review API access. Rotate or remove the digest and recreate the app container to change access. Removing credentials does not revoke existing approvals.

## Review a candidate

1. Run an [isolated check](../VERIFY-PROFILES.md) and inspect the resulting single-element JSON array. Use the first object as candidate. Send the token only in the Authorization header with the Bearer scheme.
2. Submit the candidate and a reason. Give the returned review UUID to the operator. Pending records have no effect on search, comparison or setup.
3. The operator retrieves the record by UUID, compares the full revision, environment, tool observations and reference with independent evidence, then approves it with a reason. The operator can also submit and approve their own candidate. The service does not require two distinct people.
4. Only one approval per environment, profile ID and revision can be active. Revoke the active record before approving a replacement. A revoked record cannot be reactivated. Expiry disqualifies evidence from verified results. Changes and withdrawals detach it from the visible revision.

The server checks source visibility, active revision, exact profile payload and environment again under a release lock. Submission and approval also check dates and reject matching startup-file evidence. File evidence takes precedence on restart. Revoke a database approval before switching to a file if it must never reappear after removing the file.

Migration V3 adds evidence_review and review_event. Each successful transition and its audit event commit together. The event records a server-resolved actor, action, reason and timestamp. Its review UUID identifies the stored revision. Superseded records remain in PostgreSQL for audit and are inaccessible through current-profile lookups. Keep secrets and personal information out of candidates and reasons. Use a dedicated test database for [integration tests](../../src/test/java/ru/mcphere/ReviewIT.java).
