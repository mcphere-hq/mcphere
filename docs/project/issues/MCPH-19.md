# [MCPH-19] Verify integrated changes in GitHub Actions

Verify the integrated changes on main.

## Acceptance criteria

- [x] Separate commits by task and inspect the contents of each commit.
- [x] Check Maven, PostgreSQL, Compose restart and both documentation builds on the exact main revision.
- [x] Attach CI results and update the status of each verified task.

## Local verification on 2026-12-31

A clean working copy passed the following checks before commit.

- Java 21 core checks (45), JavaScript syntax and demo HTTP checks (32).
- Maven verification with PostgreSQL 17 in Testcontainers. Surefire ran 9 tests and Failsafe ran 7, with no failures, errors or skips.
- Docker Compose on an empty database. All 32 HTTP checks passed before and after restart. The database identity, 6 visible profiles, 11 catalog events and earliest event timestamp stayed unchanged.
- Documentation builds at / and /mcphere/ with Chromium checks in English and Russian at desktop and mobile widths.

**Done** · GitHub Actions passed both verify and docs, including PostgreSQL, Compose restart and both portal builds. MCPH-02, MCPH-04, MCPH-09 and MCPH-10 passed integration.
