# MCPHere OSS roadmap

The [public GitHub board](https://github.com/orgs/mcphere-hq/projects/1/views/2) tracks current work. The [CSV snapshot](backlog.csv) and task files reflect the plan as of 2026-12-31. Use the stable MCPH key to identify each task across releases.

Work in progress covers publication review and the design of GitHub analysis. Reading real repositories requires an approved list. GitHub Actions verified the integrated changes before the initial public snapshot.

## Acceptance criteria for the next release

Reproduce the build with an empty database. The web UI, REST and MCP must agree on verified profiles. Strict read-only searches must exclude unknown permissions. Replaying a stale snapshot must never restore a withdrawn profile.

| ID | Milestone | Priority | Status | Task |
|---|---|---|---|---|
| [MCPH-01](issues/MCPH-01.md) | v0.1.0 | P0 | Done | Verify the Spring Boot build on a clean machine |
| [MCPH-02](issues/MCPH-02.md) | v0.2.0 | P0 | Done | Verify MCP Registry synchronization |
| [MCPH-03](issues/MCPH-03.md) | v0.2.0 | P1 | Todo | Separate operator, editor and reader permissions |
| [MCPH-04](issues/MCPH-04.md) | v0.2.0 | P0 | Done | Bind permission evidence to the exact distribution |
| [MCPH-05](issues/MCPH-05.md) | v0.4.0 | P1 | Todo | Measure search quality in English and Russian |
| [MCPH-07](issues/MCPH-07.md) | v1.0.0 | P0 | In Progress | Prepare the core repository for public access |
| [MCPH-09](issues/MCPH-09.md) | v0.4.0 | P1 | Done | Group search results by server |
| [MCPH-10](issues/MCPH-10.md) | v0.2.0 | P1 | Done | Show connection requirements from the Registry |
| [MCPH-11](issues/MCPH-11.md) | v0.3.0 | P1 | In Progress | Extract tool and permission claims from GitHub |
| [MCPH-12](issues/MCPH-12.md) | v0.2.0 | P1 | Todo | Independently verify one real distribution |
| [MCPH-13](issues/MCPH-13.md) | v0.4.0 | P1 | Todo | Test MCPHere in Codex |
| [MCPH-14](issues/MCPH-14.md) | v0.4.0 | P1 | Todo | Bind setup requests to the displayed revision |
| [MCPH-15](issues/MCPH-15.md) | v0.2.0 | P1 | Todo | Test a full Registry scan and recovery |
| [MCPH-16](issues/MCPH-16.md) | v0.4.0 | P2 | Todo | Improve English and Russian search |
| [MCPH-17](issues/MCPH-17.md) | v0.4.0 | P2 | Todo | Keep pagination stable during catalog updates |
| [MCPH-18](issues/MCPH-18.md) | v1.0.0 | P1 | Todo | Prepare bilingual OSS documentation |
| [MCPH-19](issues/MCPH-19.md) | v0.2.0 | P0 | Done | Verify integrated changes in GitHub Actions |
| [MCPH-20](issues/MCPH-20.md) | v1.0.0 | P2 | Todo | Prepare the first public OSS release |
