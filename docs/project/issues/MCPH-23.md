# [MCPH-23] Verify read and write operations across isolated MCP servers

Extend MCPH-22 with one isolated runner and explicit per-distribution checks.

## Acceptance criteria

- [x] Keep Time reproducible and reject unreviewed images, revisions and tool inventories.
- [x] Demonstrate observable writes with Filesystem, Git and Memory using disposable fixtures only.
- [x] Verify write-capable profiles stay out of strict read-only results across UI, REST and MCP.
- [x] Cover failure cases offline and document the operator workflow without replacing active evidence.

## Local results on 2026-12-31

Codex CLI 0.180.0 tested STDIO on Linux arm64 with networking disabled. Each write probe used its own 8 MiB tmpfs without host mounts. All four candidates were byte-identical across two runs. Inventory checks covered all names. Only exercised operations are recorded in evidence.

- Filesystem 2.6.0 listed 18 tools. list_directory, write_file and read_text_file confirmed creation and content. Image sha256:41f34c82533ab482221418d2f59d4614893b42c9316c81581dc7bdd6686e2ee6.
- Git 2026.12.25 listed 15 tools. git_status showed sample.txt move from untracked to staged after git_add. No commit was created. Image sha256:2081978a0701510fde9e8bd85415f1bd7f495a7763c42bca79ba6218afeb8430.
- Memory 2.2.4 listed nine tools. read_graph confirmed creation and deletion after create_entities and delete_entities. Image sha256:920db652d20e91f86a7243365b9363aa9d8fb5a451aab63b837aece5cce62a73.
- Time retained its three read operations and existing CLI entry point.

A separate application loaded the three write candidates with environment linux-docker-isolated-fixtures. Chromium, REST and MCP agreed on all three exact profile IDs. Each required write access and disappeared under the strict read-only filter. Free text server-git matched multiple records, so it was unsuitable for identity checks. Active evidence was unchanged. All 23 offline checks, 45 core checks, 32 demo checks and 16 Maven tests passed locally.
