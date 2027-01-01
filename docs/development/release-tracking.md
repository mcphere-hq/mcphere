# Planning and releasing MCPHere OSS

[Roadmap](../ROADMAP.md) · [Project](https://github.com/orgs/mcphere-hq/projects/1/views/2) · [Milestones](https://github.com/mcphere-hq/mcphere/milestones) · [Release history](https://github.com/mcphere-hq/mcphere/releases)

## Release scope

Plan one major feature per release. If a capability delivers independent value and has its own acceptance scenario, give it a separate milestone. Include only supporting fixes, tests, documentation and migration work required for the chosen outcome.

For each issue, ask whether the release would still meet its goal without it. Move independently useful features to their own release before starting implementation. Record the decision in the roadmap and both release plans. For example, v0.2.0 blocks outdated previews to protect the permission decision. New client formats belong to v0.3.0.

## Before implementation

1. Define one user outcome and a reproducible acceptance scenario per version. Give it a GitHub milestone, a release issue and a short plan under `docs/development/vX.Y.Z-plan.md`. List included issues, exclusions, dependencies, expected artifacts and upgrade implications. Keep unassigned work in the backlog. A plan alone does not authorize implementation.
2. Assign each issue and its implementation PR to that milestone. Link the PR to its issue. Keep project status, priority, issue index and CSV consistent. Record why a task moves and update both milestones. Reserve patch releases for compatible fixes.
3. Start versioned notes under `docs/releases/vX.Y.Z.md` as a draft. Describe the intended outcome separately from shipped behavior. Add confirmed changes to [Unreleased](../../CHANGELOG.md) as they land.

## Before the tag

- Reconcile the planned issues with the actual diff from the preceding tag. Move incomplete items out explicitly. Check version files, both language guides, API examples, license, third-party notices, upgrade and rollback instructions and known limitations.
- Record the exact tested revision, tests, skipped checks and remaining risks in `docs/development/vX.Y.Z-review.md`. Verify clean install, persistence, the user scenario and permission filters. Keep local-only evidence at Tested locally.
- Finalize notes and changelog in the release change. Check repository links and run the applicable checks in [AGENTS.md](../../AGENTS.md). Compare the release contents with the approved scope. Obtain the owner's approval for publication and its signed tag. Pages, containers and other distribution channels have separate approvals.

## After publication

Verify the signed tag target, release visibility, notes and source archives. Verify checksums for uploaded artifacts and digests for published images. Record the UTC publication date, tag, commit, CI and release links on the release issue. Close the milestone after its scope is resolved. Preserve earlier notes. Start the next version from the published tag.

## Website checks for every stable release

- [ ] Before tagging, plan the bilingual site and guide updates. Preview the intended release version and supported behavior. Keep the current version visible until the release is public.
- [ ] After publication, resolve [GitHub Latest](https://github.com/mcphere-hq/mcphere/releases/latest). Check the vMAJOR.MINOR label on [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages, including patch releases. Link the label to the exact release tag and review changed examples, claims and metadata.
- [ ] Verify the [Russian](https://docs.mcphere.ru/ru/) and [English](https://docs.mcphere.ru/en/) guides against the released source. Follow the [versioning rules](../VERSIONING.md). Preserve earlier URLs and check installation, search, permissions and MCP setup. Confirm that language switching keeps the same topic and version.
- [ ] For a new major.minor line, freeze the previous guides, register the line once in the version menu and check same-topic switching in both languages. For a patch, update the release tag within the existing line. Verify the guide index fallback for missing topics.
- [ ] Obtain separate publication approval. Verify the matching guides over HTTPS before switching homepage links. Check the live pages on desktop and mobile, then record the tag, URLs and UTC verification date on the release issue. If a site lags, record the discrepancy and keep its follow-up open until verified.
