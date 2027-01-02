# MCPHere roadmap after 0.6.0

[v0.6.0](releases/v0.6.0.md) shipped on 2027-01-02 UTC. [GitHub Release](https://github.com/mcphere-hq/mcphere/releases/tag/v0.6.0) · [Verification report](development/v0.6.0-review.md) · [Previous release](releases/v0.5.0.md)

**Done** — [MCPH-27](project/issues/MCPH-27.md) covers VS Code Local, Claude Code and Codex HTTP previews. [CI on 479dfbd](https://github.com/mcphere-hq/mcphere/actions/runs/53192217495) passed both jobs, including clean installation and PostgreSQL volume reuse.

**Done** — [MCPH-28](project/issues/MCPH-28.md) verified the signed tag, both source archives and both sites. [Final CI](https://github.com/mcphere-hq/mcphere/actions/runs/53195624683) passed on 2745f5b.

[Public OSS board](https://github.com/orgs/mcphere-hq/projects/1/views/2) · [Task list and acceptance criteria](project/README.md)

## Progress as of 2027-01-02

- **In Progress** — [MCPH-37](project/issues/MCPH-37.md) tracks v0.7.0. [Local upgrade and rollback](development/v0.7.0-review.md) passed. [PR #38](https://github.com/mcphere-hq/mcphere/pull/38) passed [main CI](https://github.com/mcphere-hq/mcphere/actions/runs/53296857649). See the [release notes](releases/v0.7.0.md) and [release issue](https://github.com/mcphere-hq/mcphere/issues/35) for final checks.

- **Tested locally** — [MCPH-17](project/issues/MCPH-17.md) uses cursors for web, REST and MCP. Parallel readers passed ordering checks on 489,800 synthetic profiles. Three concurrent searches retained independent cursors. [First-page latency](project/issues/MCPH-38.md) improved in local tests. [Cursor capacity](project/issues/MCPH-39.md) passed local checks. [PostgreSQL baseline](development/MCPH-17-pagination.md) · [Plan](development/v0.7.0-plan.md)

- **Done** — [MCPH-36](project/issues/MCPH-36.md) passed the [local upgrade and restore rehearsal](development/v0.6.0-review.md) on 674fb3d. The 0.6 source candidate passed the same rehearsal, a clean installation and both guide builds. [Tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53278271285) passed and v0.6.0 was published. The 0.6 guides are live. Both mcphere.ru homepages link to v0.6.0 and the matching installation guides.

- **Done** — [MCPH-15](project/issues/MCPH-15.md) matched interrupted and uninterrupted imports in controlled tests. [Live verification](development/MCPH-15-registry.md) completed 4,326 pages with 74 quarantined entries. The incremental scan applied 137 changes and advanced the checkpoint. [CI on 674fb3d](https://github.com/mcphere-hq/mcphere/actions/runs/53274234061) passed.

- **Done** — [MCPH-05](project/issues/MCPH-05.md) and [MCPH-16](project/issues/MCPH-16.md) improved [baseline search](development/MCPH-05-search.md) from 14/30 to 30/30. The [comparison](development/MCPH-16-search.md) recorded 16/20 on separate queries and no false read-only matches in eight controls. [CI on 00e0c19](https://github.com/mcphere-hq/mcphere/actions/runs/53254639453) passed both jobs, including clean installation, PostgreSQL volume reuse and both documentation builds.

- **Done** — [MCPH-35](project/issues/MCPH-35.md) published v0.5.0 after [tag CI](https://github.com/mcphere-hq/mcphere/actions/runs/53255432381) passed. Both source archives matched the signed tag. Both sites passed live checks in English and Russian.

- **Done** — [MCPH-25](project/issues/MCPH-25.md) passed [local acceptance and rollback checks](development/v0.2.0-review.md). The signed tag and both source archives were verified.

- **Done** — [MCPH-03](project/issues/MCPH-03.md) enforces [review permissions](development/MCPH-03-permissions.md) and records each decision with its author and reason. [CI on 5ee29bd](https://github.com/mcphere-hq/mcphere/actions/runs/53052474491) passed.
- **Done** — [MCPH-14](project/issues/MCPH-14.md) binds setup requests to the profile revision displayed to the user.

- **Done** — [MCPH-26](project/issues/MCPH-26.md) published localized social previews for all 11 documentation pages. [Deployment and verification](https://github.com/mcphere-hq/mcphere/actions/runs/53042633375) passed.

- **Done** — [MCPH-01](project/issues/MCPH-01.md). GitHub Actions verified the build and restart with the same volume.
- **Done** — [Registry sync](project/issues/MCPH-02.md), [permission evidence](project/issues/MCPH-04.md), [server grouping](project/issues/MCPH-09.md) and [connection requirements](project/issues/MCPH-10.md). See the [local results](VERIFICATION.md). [MCPH-19](project/issues/MCPH-19.md) passed in GitHub Actions.
- **In Progress** — complete the [redistribution review](project/issues/MCPH-07.md) before shipping built artifacts.

- **Done** — [GitHub analysis](project/issues/MCPH-11.md) has local checks for pinned README line references and claims-only filtering. The [offline QMD replay](development/MCPH-11-qmd.md) returned seven citations. A synthetic registry profile now shows these citations locally. No independent QMD observations were available.

- **Done** — [MCPH-33](project/issues/MCPH-33.md) passed the [local release rehearsal](development/v0.4.0-review.md). [Release CI](https://github.com/mcphere-hq/mcphere/actions/runs/53243925524) passed. The signed tag, both source archives and both sites were verified.

- **Done** — [MCPH-34](project/issues/MCPH-34.md) separates missing checks, active mismatches and verified profiles. REST and MCP agreed on the QMD card. [CI on feae836](https://github.com/mcphere-hq/mcphere/actions/runs/53199748871) passed verification and documentation checks, including clean installation and PostgreSQL volume reuse. Deployment was skipped.
- **In Progress** — [MCPH-18](project/issues/MCPH-18.md) tracks verification of the published [English and Russian guides](https://docs.mcphere.ru/). All 55 routes for versions 0.1 through 0.6 passed live checks on 2027-01-02 UTC.
- **Done** — [MCPH-21](project/issues/MCPH-21.md) updated catalog and documentation branding. [CI on 1e70552](https://github.com/mcphere-hq/mcphere/actions/runs/52981628051) passed both jobs without deploying the site.
- **Done** — [MCPH-12](project/issues/MCPH-12.md) verified Time 2026.12.25 in an isolated environment. The UI, REST and MCP agreed on all four evidence states. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)
- **Done** — [MCPH-22](project/issues/MCPH-22.md) automated the [isolated Time check](VERIFY-TIME.md) and candidate generation. Activation requires operator review. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)
- **Done** — [MCPH-23](project/issues/MCPH-23.md) added [isolated write checks](VERIFY-PROFILES.md) for Filesystem, Git and Memory. [CI](https://github.com/mcphere-hq/mcphere/actions/runs/53050077934)

All 28 tasks are tracked as repository issues. The [issue index](project/README.md) maps each stable MCPH key to its GitHub number. The source repository, issue tracker and project board are public.

## GitHub milestones

Each release has one primary feature. A separate user outcome gets its own milestone. They do not set release dates or publish artifacts.

| Milestone | Scope | Tasks |
|---|---|---|
| [v0.1.0](https://github.com/mcphere-hq/mcphere/milestone/1) | Compare MCP permissions locally | MCPH-01, MCPH-02, MCPH-04, MCPH-09, MCPH-10, MCPH-19, MCPH-21, MCPH-24 |
| [v0.2.0](https://github.com/mcphere-hq/mcphere/milestone/2) | Verified Permissions | MCPH-03, MCPH-12, MCPH-13, MCPH-14, MCPH-22, MCPH-23, MCPH-25, MCPH-26 |
| [v0.3.0](https://github.com/mcphere-hq/mcphere/milestone/7) | [Connection Profiles](development/v0.3.0-plan.md) | MCPH-27, MCPH-28 |
| [v0.4.0](https://github.com/mcphere-hq/mcphere/milestone/3) | Trace GitHub permission claims to source lines using [QMD](project/issues/MCPH-11.md) as a case study | [MCPH-11](project/issues/MCPH-11.md) · [MCPH-34](project/issues/MCPH-34.md) · [MCPH-33](project/issues/MCPH-33.md) · [Plan](development/v0.4.0-plan.md) |
| [v0.5.0](https://github.com/mcphere-hq/mcphere/milestone/4) | [Search in English and Russian](development/v0.5.0-plan.md) | MCPH-05, MCPH-16, MCPH-35 |
| [v0.6.0](https://github.com/mcphere-hq/mcphere/milestone/6) | [Registry Recovery](development/v0.6.0-plan.md) | MCPH-15, MCPH-36 |
| [v0.7.0](https://github.com/mcphere-hq/mcphere/milestone/8) | [Stable Pagination](development/v0.7.0-plan.md) | MCPH-17, MCPH-37, MCPH-38, MCPH-39 |
| [v1.0.0](https://github.com/mcphere-hq/mcphere/milestone/5) | First stable OSS distribution | MCPH-07, MCPH-18, MCPH-20, MCPH-29, MCPH-30, MCPH-31, MCPH-32 |

Completed issues follow the version that shipped them. The Codex check and revision guard in v0.2.0 protect the permission decision. Client-specific configuration belongs to v0.3.0. GitHub discovery, bilingual search and Registry recovery moved forward one version each to keep their original sequence. Registry recovery has an independent acceptance test. Stable pagination uses the scan measurements in v0.7.0 and does not block v0.6.0.

## Documentation and client checks

- [MCPH-29](project/issues/MCPH-29.md) · [#27](https://github.com/mcphere-hq/mcphere/issues/27) · Done · P2 · v1.0.0 — Add a bilingual documentation footer with copyright, license and security links.
- [MCPH-30](project/issues/MCPH-30.md) · [#28](https://github.com/mcphere-hq/mcphere/issues/28) · Done · P2 · v1.0.0 — Add project email contacts to the documentation footer.
- [MCPH-31](project/issues/MCPH-31.md) · [#29](https://github.com/mcphere-hq/mcphere/issues/29) · Done · P2 · v1.0.0 — Publish the OSS changelog on the documentation portal.
- [MCPH-32](project/issues/MCPH-32.md) · [#30](https://github.com/mcphere-hq/mcphere/issues/30) · Done · P2 · v1.0.0 — Switch guide versions without losing the language or topic after MCPH-31.

**Done** — [MCPH-13](project/issues/MCPH-13.md) verified all four [MCP tools](MCP-SERVER.md) in Codex CLI 0.180.0. Nine direct calls passed on the local v0.2.0 candidate. Network imports remain disabled by default.

## Acceptance scenarios

| Task | Acceptance criteria |
|---|---|
| [MCPH-02](project/issues/MCPH-02.md) | Cover interruption after two pages, replay, invalid cursors, HTTP 429, conflicting timestamps and deletion. Stop with a clear diagnostic on incompatible schemas. |
| [MCPH-03](project/issues/MCPH-03.md) | Enforce operator, editor and reader permissions even by direct ID. Record the author and source of every correction. |
| [MCPH-04](project/issues/MCPH-04.md) and [MCPH-12](project/issues/MCPH-12.md) | Bind evidence to the exact distribution, client and environment. Recheck the tested Time distribution before the observation expires. Registry listings and publisher claims alone cannot establish safety. |
| [MCPH-14](project/issues/MCPH-14.md) | Withhold setup when the displayed revision has changed or been withdrawn. |
| [MCPH-27](project/issues/MCPH-27.md) | Preview the selected revision in two supported client formats or explain the required manual steps. |
| [MCPH-05](project/issues/MCPH-05.md) | Return an acceptable profile in the top three for at least 24 of 30 search tasks. Never confirm unknown permissions on negative cases. |

## Before public launch

- [Review full import and recovery measurements](project/issues/MCPH-15.md). Before bulk ingestion, replace full scans with indexed ranking and [stable cursors](project/issues/MCPH-17.md).
- [Compare substring and full-text search](project/issues/MCPH-16.md) in English and Russian on held-out queries. Measure empty results and p95 latency at the expected catalog size.
- Separate imports and public reads by process and database role. Enforce TLS, trusted hosts, rate and request limits, and redact sensitive log fields.
- Test current and older MCP clients. Add templates only for reproducible setups.
- Verify the published guide commands against the [documented version](VERSIONING.md) and review distribution notices in [MCPH-18](project/issues/MCPH-18.md).
- The core source license is [Apache-2.0](../LICENSE). Check third-party notices and data use terms before [release acceptance](project/issues/MCPH-20.md).
