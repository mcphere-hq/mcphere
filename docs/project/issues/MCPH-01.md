# [MCPH-01] Verify the Spring Boot build on a clean machine

Verify that the standard distribution runs independently of the standalone demo.

## Acceptance criteria

- [x] Run mvn verify with Testcontainers and PostgreSQL.
- [x] Start Compose from a clean directory and restart it with the same volume.
- [x] Run all 24 HTTP checks against Spring Boot and link the CI run.

**Done** · GitHub Actions passed the build, HTTP checks and Compose restart.
