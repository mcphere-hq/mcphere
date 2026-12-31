# Repeat the Time check

This opt-in operator command verifies one reviewed distribution outside the catalog service. It never installs a package, pulls an image, or starts a server from Registry instructions. It runs once and writes a candidate for review. It does not activate or renew evidence.

## Prerequisites

Use Python 3.9+ on macOS or Linux, a local Docker Unix socket and Codex CLI 0.180.0. Use the reviewed Linux arm64 image from [MCPH-12](project/issues/MCPH-12.md). The [shared runner](../scripts/verify_mcp.py) pins its local image ID and a canonical SHA-256 of the entire single-profile Registry revision. A different build requires independent review even if the package version matches. The image is not distributed with MCPHere.

The inspected image uses Python 3.12.16, mcp-server-time 2026.12.25 and MCP SDK 2.4.1. Its entrypoint is `mcp-server-time --local-timezone=UTC`. On another host, review the package digest and dependencies, reproduce the manual checks in MCPH-12 and approve the new image ID in code. Never use a mutable tag as the approval.

## Run from the repository root

Use an existing Registry installation. Substitute its port if needed. This example uses the local catalog port 18093. Choose a new output directory for each run.

```sh
set -e
work=$(mktemp -d)
curl -fsS 'http://127.0.0.1:18093/api/v1/profiles/R-153f2179-1ada-3d89-b377-65a20ae02a04/review-draft?updatedAt=2026-12-25T23%3A47%3A51.379372Z' -o "$work/draft.json"
python3 scripts/verify_time.py "$work/draft.json" "$work/candidate.json"
printf '%s\n' "$work/candidate.json"
```

The Codex app-server uses a temporary home and calls the reviewed STDIO tools directly without a model prompt. Docker runs without network or host mounts, with a read-only root filesystem, a non-root user and resource limits. The client rejects unexpected inventory, mismatched versions, inconsistent results and incorrect clock values. The client exchange has a 60-second timeout.

Review the candidate against the current profile, client, environment, dates, and [test record](project/issues/MCPH-22.md). Record the actual run and supply its evidence URL before approval. The suggested expiry is 30 days after the check, inclusive in UTC. The clock and timezone labels describe tested reads in this environment. A passing run cannot establish safety under other permissions. Follow the [operator evidence contract](API.md) to activate approved records while retaining other observations.

Run `python3 scripts/test_verify_time.py` for offline regression tests. To extend coverage, independently review another distribution, define its allowed operations and expected results, then test both success and failure cases. Never generate an executable recipe from a catalog entry.
