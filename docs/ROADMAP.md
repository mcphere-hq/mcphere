# MCPHere roadmap after 0.1.0

The first public release should help users choose a working MCP connection profile within their client and permission constraints.

[Public OSS board](https://github.com/orgs/mcphere-hq/projects/1/views/2) · [Task list and acceptance criteria](project/README.md)

## Progress as of 2027-01-01

- **Done** — [MCPH-03](project/issues/MCPH-03.md) enforces [review permissions](development/MCPH-03-permissions.md) and records each decision with its author and reason. [CI on 5ee29bd](https://github.com/mcphere-hq/mcphere/actions/runs/53052474491) passed.
- **In Progress** — [MCPH-14](project/issues/MCPH-14.md) binds setup requests to the profile revision displayed to the user.

- **Done** — [MCPH-12](project/issues/MCPH-12.md) verified Time 2026.12.25 in an isolated environment. The UI, REST and MCP agreed on all four evidence states. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)
- **Done** — [MCPH-22](project/issues/MCPH-22.md) automated the [isolated Time check](VERIFY-TIME.md) and candidate generation. Activation requires operator review. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)
- **Done** — [MCPH-23](project/issues/MCPH-23.md) added [isolated write checks](VERIFY-PROFILES.md) for Filesystem, Git and Memory. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)

- **Tested locally** — [MCPH-26](project/issues/MCPH-26.md) adds localized social previews to the documentation. CI and publication are pending.

- **Done** — [MCPH-01](project/issues/MCPH-01.md). GitHub Actions verified the build and restart with the same volume.
- **Done** — [Registry sync](project/issues/MCPH-02.md), [permission evidence](project/issues/MCPH-04.md), [server grouping](project/issues/MCPH-09.md) and [connection requirements](project/issues/MCPH-10.md). See the [local results](VERIFICATION.md). [MCPH-19](project/issues/MCPH-19.md) passed in GitHub Actions.
- **In Progress** — complete the [redistribution review](project/issues/MCPH-07.md) before shipping built artifacts and design [GitHub analysis](project/issues/MCPH-11.md). Only read approved public repositories. Record stable IDs, ETags, archive status and release links. Cite specific lines without copying entire documents.
- **In Progress** — [MCPH-18](project/issues/MCPH-18.md) covers bilingual documentation, Pages verification and publication approval.
- **Tested locally** — [MCPH-21](project/issues/MCPH-21.md) updates catalog and documentation branding. CI is pending for these changes.

All 24 tasks are tracked as repository issues. The [issue index](project/README.md) maps each stable MCPH key to its GitHub number. The source repository, issue tracker and project board are public.

## GitHub milestones

Milestones group planned work. They do not set release dates or publish artifacts.

| Milestone | Scope | Tasks |
|---|---|---|
| v0.1.0 | Core MVP | MCPH-01 |
| v0.2.0 | Registry & Verification | MCPH-02, MCPH-03, MCPH-04, MCPH-10, MCPH-12, MCPH-14, MCPH-15, MCPH-19, MCPH-22, MCPH-23, MCPH-26 |
| v0.3.0 | GitHub Discovery | MCPH-11 |
| v0.4.0 | Search & Client Integration | MCPH-05, MCPH-09, MCPH-13, MCPH-16, MCPH-17 |
| v1.0.0 | Public Release | MCPH-07, MCPH-18, MCPH-20, MCPH-21 |

## Next iteration

Check the [MCP server](MCP-SERVER.md) with sample data in [Codex](project/issues/MCPH-13.md) before adding tools. This check and local role development can proceed independently of Registry imports. Network imports remain disabled by default.

| Task | Acceptance criteria |
|---|---|
| [MCPH-02](project/issues/MCPH-02.md) | Cover interruption after two pages, replay, invalid cursors, HTTP 429, conflicting timestamps and deletion. Stop with a clear diagnostic on incompatible schemas. |
| [MCPH-03](project/issues/MCPH-03.md) | Enforce operator, editor and reader permissions even by direct ID. Record the author and source of every correction. |
| [MCPH-04](project/issues/MCPH-04.md) and [MCPH-12](project/issues/MCPH-12.md) | Bind evidence to the exact distribution, client and environment. Independently verify a real profile before release. Registry listings and publisher claims alone cannot establish safety. |
| [MCPH-14](project/issues/MCPH-14.md) | Withhold setup when the displayed revision has changed or been withdrawn. |
| [MCPH-05](project/issues/MCPH-05.md) | Return an acceptable profile in the top three for at least 24 of 30 search tasks. Never confirm unknown permissions on negative cases. |

## Before public launch

- [Measure a full import and recovery](project/issues/MCPH-15.md). Before bulk ingestion, replace full scans with indexed ranking and [stable cursors](project/issues/MCPH-17.md).
- [Compare substring and full-text search](project/issues/MCPH-16.md) in English and Russian on held-out queries. Measure empty results and p95 latency at the expected catalog size.
- Separate imports and public reads by process and database role. Enforce TLS, trusted hosts, rate and request limits, and redact sensitive log fields.
- Test current and older MCP clients. Add templates only for reproducible setups.
- Preview the [English and Russian guides](DOCUMENTATION-STRATEGY.md), check [version alignment](VERSIONING.md) and obtain separate approval for [portal publication](project/issues/MCPH-18.md).
- The core source license is [Apache-2.0](../LICENSE). Check third-party notices and data use terms before [release acceptance](project/issues/MCPH-20.md).
