# Changelog

## Unreleased

## 0.7.0 — 2027-01-02

[Stable Pagination](docs/releases/v0.7.0.md) is a source release.

### Added

- Continue catalog searches in the web UI, REST and MCP with a five-minute, process-local cursor. Recheck filters and visibility for each page. Existing offset requests remain available ([#15](https://github.com/mcphere-hq/mcphere/issues/15)).
- Show how to continue a search after a catalog update in [English](docs/en/common/search.md) and [Russian](docs/ru/common/search.md). Preserve the [0.6 guides](website/archive/0.6).

### Changed

- Store matching cursor orders once per visibility scope. Keep independent tokens and expiry times. The 64 MiB order budget allows three concurrent searches of 489,800 short identifiers in the [local experiment](docs/development/MCPH-17-pagination.md) ([#37](https://github.com/mcphere-hq/mcphere/issues/37)).
- Speed up the first unfiltered cursor page by ranking identifiers before loading complete matches. Each returned entry still passes the visibility and permission checks ([#36](https://github.com/mcphere-hq/mcphere/issues/36)).

### Fixed

- Correct the [README](README.md) to link to the [completed Registry scan and recovery measurements](docs/development/MCPH-15-registry.md).
- Update the [roadmap](docs/ROADMAP.md) and [issue records](docs/project/README.md) to reflect publication and verification of v0.3.0 through v0.6.0.

## 0.6.0 — 2027-01-02

[Registry Recovery](docs/releases/v0.6.0.md) is a source release.

### Added

- Quarantine unsupported Registry revisions in the same transaction as the page and its checkpoint. Hide stale profiles from search and direct lookups until a newer supported revision arrives. Back up PostgreSQL before applying [Flyway V4](src/main/resources/db/migration/V4__registry_quarantine.sql).
- Document how to enable sync, inspect progress and resume interrupted imports in [English](docs/en/oss/registry.md) and [Russian](docs/ru/oss/registry.md). Keep the [0.5 guides](website/archive/0.5) available.

### Changed

- Accept Registry schemas dated 2025-07-09, 2025-09-16 and 2025-10-17. Preserve legacy package and secret declarations without storing input values ([#13](https://github.com/mcphere-hq/mcphere/issues/13)).

### Fixed

- Apply official withdrawals even with an unknown publisher schema. Stop the page if the identity, timestamp or status cannot be established.
- Show a localized explanation when switching to a guide version that lacks the selected topic.

### Tests

- Compare interrupted and continuous imports, replay and deletion in PostgreSQL. Record [full and incremental scan results](docs/development/MCPH-15-registry.md).

## 0.5.0 — 2027-01-02

[Bilingual search](docs/releases/v0.5.0.md) is a source release.

### Changed

- Find the same demo profile with `database schema` and «схема базы данных». Web, REST and MCP expand selected English and Russian terms without reindexing existing profiles. Permission filters still apply ([MCPH-16](docs/project/issues/MCPH-16.md)).

### Added

- Compare top-three hits, empty results and permission checks on [fixed bilingual queries](docs/development/MCPH-05-search.md). See the [v0.5.0 release notes](docs/releases/v0.5.0.md) for results and limitations.

## 0.4.0 — 2027-01-02

[GitHub permission claims](docs/releases/v0.4.0.md) is a source release.

### Added

- Open a publisher claim from the profile card at the reviewed GitHub commit and README lines. Operators supply a local snapshot with `MCPHERE_GITHUB_CLAIMS_FILE`. The [QMD replay](docs/development/MCPH-11-qmd.md) separates tool declarations, HTTP authentication and CLI index updates ([MCPH-11](docs/project/issues/MCPH-11.md)).
- Distinguish missing verification from an observed mismatch in search, comparison and server cards. REST and MCP keep `verified` and add `verificationStatus` and `publisherClaims` ([MCPH-34](docs/project/issues/MCPH-34.md)).

### Changed

- Block setup previews and read-only results for a current, explicit mismatch. See [upgrade and rollback instructions](docs/releases/v0.4.0.md).

## 0.3.0 — 2027-01-01

[Connection Profiles](docs/releases/v0.3.0.md) is a source release.

### Added

- Preview an eligible HTTP profile in VS Code Local, Claude Code or Codex format. The catalog identifies the tested client and lists manual setup requirements ([MCPH-27](docs/project/issues/MCPH-27.md)).
- Switch between guide versions while keeping the language and topic ([MCPH-32](docs/project/issues/MCPH-32.md)). Browse the [changelog](https://docs.mcphere.ru/en/changelog/) from either language ([MCPH-31](docs/project/issues/MCPH-31.md)).

### Changed

- Recheck the reviewed revision when copying a preview. Return manual setup guidance for missing inputs and mark cross-client conversions as `FORMAT_ONLY`. See [compatibility and upgrade steps](docs/releases/v0.3.0.md).

## 0.2.0 — 2027-01-01

[Verified Permissions](docs/releases/v0.2.0.md) is a source release. Review the setup compatibility change before upgrading.

### Added

- Editors can submit evidence for an exact profile revision. Operators can inspect, approve and revoke it with an [audit trail](docs/development/MCPH-03-permissions.md). Review access is disabled by default ([MCPH-03](docs/project/issues/MCPH-03.md)).
- Operators can [check Time in isolation](docs/VERIFY-TIME.md) and save a candidate for manual review without changing the catalog ([MCPH-22](docs/project/issues/MCPH-22.md)).
- [Verify writes](docs/VERIFY-PROFILES.md) in disposable Filesystem, Git and Memory fixtures by checking the resulting state ([MCPH-23](docs/project/issues/MCPH-23.md)).

### Changed

- Pass the selected profile’s exact `updatedAt` to REST setup and MCP `get_setup`. Missing or stale revisions return `REFRESH_REQUIRED` without configuration. Refresh the card and review permissions before retrying ([MCPH-14](docs/project/issues/MCPH-14.md)).
- Flyway V3 adds review and audit tables. Back up PostgreSQL before upgrading. See [upgrade and rollback instructions](docs/releases/v0.2.0.md).

### Fixed

- Render localized social cards for shared documentation pages ([MCPH-26](docs/project/issues/MCPH-26.md)).
- Keep guide navigation aligned across pages of different lengths. Add project email contacts, license and security links to the bilingual documentation footer.

## 0.1.0 — 2026-12-31

First public source release. See the [release notes](docs/releases/v0.1.0.md) for a quick start, limitations and upgrade guidance.

### Added

- Add a local catalog with profile comparison, read-only filtering, setup previews and [four MCP tools](docs/MCP-SERVER.md).
- Group search results by server after applying filters. Show the number of matching profiles and keep filters when browsing versions in the [web catalog](docs/en/common/search.md), REST and MCP ([MCPH-09](docs/project/issues/MCPH-09.md)).
- Show publisher declarations for connection inputs, GitHub repositories and package registries. Operators can download an unverified review draft for an exact [Registry profile](docs/API.md) ([MCPH-10](docs/project/issues/MCPH-10.md)).
- Add Maven Wrapper for Maven 3.9.9 and enforce Java style with [Checkstyle](docs/development/java-code-style.md).

### Changed

- Require operator evidence for the exact profile revision and environment before offering a verified setup preview. An imported `TESTED` label alone cannot enable it ([MCPH-04](docs/project/issues/MCPH-04.md)).
- Track Registry cursors across retries with [Flyway V2](src/main/resources/db/migration/V2__registry_cursor_history.sql) to detect pagination cycles. Scheduled imports remain disabled by default ([MCPH-02](docs/project/issues/MCPH-02.md)).
- License the OSS core under [Apache-2.0](LICENSE) and include the license in the application JAR, standalone demo and container image ([MCPH-07](docs/project/issues/MCPH-07.md)).

### Fixed

- Register tools for stateless Spring AI sessions and support SHA-256 repositories in the [CI checkout](.github/workflows/ci.yml).
- Preserve HTTP and SSE profiles when both transports share the same Registry URL.
- Reject repeated query parameters consistently in the web catalog and REST API.

### Tests

- Verify Flyway migrations, PostgreSQL and data persistence across a Compose restart on a [clean installation](docs/project/issues/MCPH-01.md).
- Check that the web, REST and MCP adapters use the shared query layer in [architecture tests](src/test/java/ru/mcphere/ArchitectureTest.java).
- Verify Registry recovery, permission evidence and grouped search. [Integration checks](docs/project/issues/MCPH-19.md) cover PostgreSQL, Compose restart and both documentation builds.

### Documentation

- Add [English](README.md) and [Russian](README.ru.md) entry points, a [local documentation preview](website/README.md), [contribution guidelines](CONTRIBUTING.md), [security reporting instructions](SECURITY.md) and an [architecture decision register](docs/development/adr/README.md).
