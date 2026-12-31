# Verify a reviewed MCP profile

Use [verify_mcp.py](../scripts/verify_mcp.py) on macOS or Linux with Python 3.9+, Codex CLI 0.180.0 and a local Docker socket. Run from the repository root. The command accepts a reviewed case, an unmodified single-profile Registry review draft and a new output path.

| Case | Version | Check | Image recipe |
|---|---|---|---|
| time | 2026.12.25 | Clock, offset and conversion | [Time](../scripts/fixtures/time.Dockerfile) |
| filesystem | 2.6.0 | Create and read a file | [Filesystem](../scripts/fixtures/filesystem.Dockerfile) |
| git | 2026.12.25 | Stage an untracked file and inspect the index | [Git](../scripts/fixtures/git.Dockerfile) |
| memory | 2.2.4 | Create, retrieve and delete a graph entity | [Memory](../scripts/fixtures/memory.Dockerfile) |

The recipes document local builds. Dependencies and base tags can change. Independent review is required for every new image ID. The runner only uses locally available immutable images in [verification_cases.py](../scripts/verification_cases.py). It never executes a command from a draft. See [the local results](project/issues/MCPH-23.md) for image IDs.

For example, with the reviewed Filesystem image and the catalog on port 18093:

```sh
set -e
work=$(mktemp -d)
curl -fsS 'http://127.0.0.1:18093/api/v1/profiles/R-25970a73-27d5-38e6-854a-75eefa535c22/review-draft?updatedAt=2026-12-25T23%3A47%3A50.812634Z' -o "$work/draft.json"
python3 scripts/verify_mcp.py filesystem "$work/draft.json" "$work/candidate.json"
```

For another case use its exact ID and timestamp from REST. The [Time command](VERIFY-TIME.md) still works. Each write case uses an empty disposable filesystem at /fixture with no host mounts or network. A write requires a subsequent observable state change. The tool inventory is checked separately. Evidence covers the tested subset only. A read-only case must exercise every listed tool.

Review the result before following the [activation procedure](API.md). Write cases use linux-docker-isolated-fixtures, separate from linux-docker-isolated-time. Keep environments separate. Keep active evidence in place until the new records and dates have been reviewed. Run offline tests with `python3 -m unittest discover -s scripts -p 'test_*.py'`.
