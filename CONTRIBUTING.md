# Contributing to MCPHere

Start with the [repository map](README.md), [architecture decisions](docs/development/adr/README.md) and [roadmap](docs/ROADMAP.md). Identify the MCPH task, expected behavior, and a failure case before editing. Keep formatting changes separate from changes in behavior.

## Local checks

Use JDK 21, Bash, Python 3.10+, Node.js and Docker. Run these commands from the repository root.

```sh
bash scripts/check-core.sh
bash scripts/build-demo.sh
node --check src/main/resources/static/app.js
python3 scripts/smoke.py --demo
python3 scripts/check-docs.py
./mvnw -B -ntp verify
```

The wrapper uses Maven 3.9.9. Use `mvnw.cmd` for Maven on Windows. The shell scripts require Bash. Keep user data outside `target/`, which Maven clean removes. See [Java style](docs/development/java-code-style.md) and the [test guide](docs/development/testing.md).

## Review checklist

- Keep web, REST and MCP on the same query path. Check empty results, forbidden IDs, withdrawals, and invalid input when changing catalog behavior.
- Put tests in the matching package under `src/test/java`. Use sanitized fixtures and isolated databases. Keep live imports disabled during CI.
- Update the relevant guides in both languages and the [changelog](CHANGELOG.md). Check [the portal](website/README.md) when guides change.
- Describe the behavior, compatibility impact, checks run, and any skips in the pull request. Never attach credentials, raw snapshots, database dumps, or private logs. Follow [security reporting](SECURITY.md) for sensitive findings.
