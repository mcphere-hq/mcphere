# Planning and releasing MCPHere OSS

[Roadmap](../ROADMAP.md) · [Project](https://github.com/orgs/mcphere-hq/projects/1/views/2) · [Milestones](https://github.com/mcphere-hq/mcphere/milestones) · [Release history](https://github.com/mcphere-hq/mcphere/releases)

## Release scope

Plan one major feature per release. If a capability delivers independent value and has its own acceptance scenario, give it a separate milestone. Include only supporting fixes, tests, documentation and migration work required for the chosen outcome.

For each issue, ask whether the release would still meet its goal without it. Move independently useful features to their own release before starting implementation. Record the decision in the roadmap and both release plans. For example, v0.2.0 blocks outdated previews to protect the permission decision. New client formats belong to v0.3.0.

## Before implementation

1. Define one user outcome and a reproducible acceptance scenario per version. Give it a GitHub milestone, a release issue and a short plan under `docs/development/vX.Y.Z-plan.md`. List included issues, exclusions, dependencies, expected artifacts and upgrade implications. Keep unassigned work in the backlog. A plan alone does not authorize implementation.
2. Assign each issue and its implementation PR to that milestone. Link the PR to its issue. Keep project status, priority, issue index and CSV consistent. Record why a task moves and update both milestones. Reserve patch releases for compatible fixes.
3. Start versioned notes under `docs/releases/vX.Y.Z.md` as a draft. Describe the intended outcome separately from shipped behavior. Add confirmed changes to [Unreleased](../../CHANGELOG.md) as they land.
4. Plan one bilingual engineering article for each feature release. Identify a reader problem and collect reproducible examples, measurements and limitations during development. Fix-only patches do not require a separate article.

## Before the tag

- Check the README, roadmap, guides, changelog, release notes and verification report in a clean checkout of the exact candidate SHA. Compare staged, unstaged and untracked files against that snapshot. Stop if any required release content exists only locally. Verify the approved commit on the remote branch and its CI before tagging. Leave publication and deployment results pending until observed.

- Reconcile the planned issues with the actual diff from the preceding tag. Move incomplete items out explicitly. Check version files, both language guides, API examples, license, third-party notices, upgrade and rollback instructions and known limitations.
- Record the exact tested revision, tests, skipped checks and remaining risks in `docs/development/vX.Y.Z-review.md`. Verify clean install, persistence, the user scenario and permission filters. Keep local-only evidence at Tested locally.
- Finalize notes and changelog in the release change. Check repository links and run the applicable checks in [AGENTS.md](../../AGENTS.md). Compare the release contents with the approved scope. Obtain the owner's approval for publication and its signed tag. Pages, containers and other distribution channels have separate approvals.

## After publication

Record tag CI, archive checks and live deployment results in the release issue and separate follow-up commits on main. Keep the published tag fixed. If the archive lacks a required fix, assess the impact and propose a patch release for approval.

Verify the signed tag target, release visibility, notes and source archives. Verify checksums for uploaded artifacts and digests for published images. Record the UTC publication date, tag, commit, CI and release links on the release issue. Preserve earlier notes. Use the published tag as the comparison baseline and retain follow-up documentation commits on main.

For a feature release, check the article against the public tag and release notes. Publish only after the release is public and the owner separately approves publication. Verify both language versions and record their public URLs. Keep unpublished material out of OSS tracking.

## Website checks for every stable release

- [ ] Before tagging, plan the bilingual site and guide updates. Preview the intended release version and supported behavior. Keep the current version visible until the release is public.
- [ ] After publication, resolve [GitHub Latest](https://github.com/mcphere-hq/mcphere/releases/latest). Check the vMAJOR.MINOR label on [Russian](https://mcphere.ru/) and [English](https://mcphere.ru/en/) homepages, including patch releases. Link the label to the exact release tag and review changed examples, claims and metadata.
- [ ] Verify the [Russian](https://docs.mcphere.ru/ru/) and [English](https://docs.mcphere.ru/en/) guides against the released source. Follow the [versioning rules](../VERSIONING.md). Preserve earlier URLs and check installation, search, permissions and MCP setup. Confirm that language switching keeps the same topic and version.
- [ ] For a new major.minor line, freeze the previous guides, register the line once in the version menu and check same-topic switching in both languages. For a patch, update the release tag within the existing line. Verify the guide index fallback for missing topics.
- [ ] Obtain separate publication approval. Verify the matching guides over HTTPS before switching homepage links. Check the live pages on desktop and mobile, then record the tag, URLs and UTC verification date on the release issue. If a site lags, record the discrepancy and keep its follow-up open until verified.

## Release closeout

- [ ] Verify the signed tag and release commit, exact CI jobs, notes, archives and live site checks. Distinguish the tagged source from later documentation commits.
- [ ] Reconcile the README, roadmap, release plan, verification report, issue files, CSV and website task register with GitHub. Include the UTC check date and public evidence. Keep separately approved editorial work on its own issue.
- [ ] In each participating repository inspect `git status --short --untracked-files=all`, `git diff` and `git diff --cached`. Review mixed files by task. Preserve unrelated work and keep future changes out of release commits.
- [ ] After owner approval, sign and push scoped follow-up commits. Verify remote branch heads, signatures, required checks and unchanged published tag targets. Repeat the status check for residual release files.
- [ ] Record any pending approval or failed sync. Keep the release task open until the release evidence is on the remote branches. Recheck board status and issue state, then close the resolved milestone and verify it before starting the next version.
