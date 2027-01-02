# MCPHere OSS guide preview

The local VitePress build reads the [OSS changelog](../CHANGELOG.md) and the guide topics listed in [scripts/guides.mjs](scripts/guides.mjs). Edit the Markdown in [English](../docs/en) and [Russian](../docs/ru). Keep matching filenames, topic IDs and code samples. The eight 0.6 topics in archive/0.6 are frozen from v0.6.0. The six 0.5 topics in archive/0.5 are frozen from v0.5.0. Registry sync first appears in 0.6. The six 0.4 topics in archive/0.4 are frozen from v0.4.0. The six 0.3 topics in archive/0.3 are frozen from v0.3.0. The 0.2 snapshot in archive/0.2 preserves the six topics from 479dfbd. The 0.1 archive in archive/0.1 is frozen at 3d17671. Preserve these routes when updating the current release in scripts/guides.mjs. Never edit generated output. The build replaces the entire .generated directory.

From website/ with Node.js 26 and npm, run

```sh
npm ci --ignore-scripts
npx --no-install playwright install chromium --only-shell
npm run build
npm test
npm run preview
```

Preview the landing page in [English](http://127.0.0.1:4173/en/) or [Русский](http://127.0.0.1:4173/ru/). Toggle read-only access to see which sample profile remains.

Open [English](http://127.0.0.1:4173/en/oss/0.7/) or [Русский](http://127.0.0.1:4173/ru/oss/0.7/). Use `PORT=4187 npm run preview` to change the loopback port. Stop with Ctrl+C before rebuilding.

The navigation menu reads the major.minor lines from [guides.mjs](scripts/guides.mjs). Update the full release tag for a patch. When adding a new line, freeze the previous topics under archive/ and keep their line in versions. Restrict a topic to specific lines with its optional versions array if it is missing from older snapshots. Check the same topic in both languages and the fallback to the localized guide index.

Open **Project → Changelog** in [English](http://127.0.0.1:4173/en/changelog/) or [Русский](http://127.0.0.1:4173/ru/changelog/). Both views use the original English entries. Keep release headings at level two so the outline lists releases and leaves change categories in the body.

To check a path prefix, use `DOCS_BASE=/mcphere/ npm run build` and `DOCS_BASE=/mcphere/ npm test` in the same directory. Rebuild without DOCS_BASE before serving at the root. The test starts its own temporary server. It checks both languages, desktop and mobile layouts, navigation, search, a language switch and a missing route.

This is a local preview. The checks do not publish anything.

## Proposed delivery plan for [MCPH-18](../docs/project/issues/MCPH-18.md)

The local prototype includes a bilingual landing page, an interactive example and three guide topics. The owner accepted the landing page design for the first release on 2026-12-31. Publication still requires separate approval. The planned GitHub Pages site uses a dedicated documentation subdomain. Build from the site root for that target and keep the subpath test for portability. Local preview requires no DNS changes.

| Step | Deliverable | Acceptance check |
|---|---|---|
| 1. Content | English and Russian outlines for a local document search example | A reader can explain why profile A passes the read-only filter, B fails it and unknown permissions are excluded. Label the data as a sample. |
| 2. Local preview | A bilingual entry page with links to installation, permissions, MCP setup and source | Show both languages on mobile and desktop. Keep existing versioned URLs. Distinguish guide search from the local catalog. |
| 3. Verification | Reproduce the example with the demo and check the instructions against the current MCP configuration | Run the checks above for both base paths. Check keyboard navigation, language switching on deep links, search scope, missing pages and the generated file list. Review asset licenses and notices. |
| 4. Publication review | Present the exact preview, revision, artifact checksum and recovery procedure | Confirm the target and obtain separate approval to publish. Deploy only the reviewed static output. Keep pull request checks build-only. |
| 5. Acceptance | Record the deployed revision and public checks on [issue 16](https://github.com/mcphere-hq/mcphere/issues/16) | Check HTTPS, both languages, direct topic links and search without signing in. Withdraw a failed first deployment or restore the last verified artifact. |

A hosted catalog and a remote MCP endpoint are outside this documentation task.

## Pages deployment

The [verify workflow](../.github/workflows/ci.yml) tests the subpath first and the root last. Only the tested root output in `website/.generated/.vitepress/dist` qualifies for deployment. Pull requests run checks only. The deploy job requires both CI jobs to pass, a current main revision, the github-pages environment, the documentation host and HTTPS enforcement.

### Review a candidate

1. Build the root site as above. Run `node --test scripts/check-pages.test.mjs` and `node scripts/check-pages.mjs` from this directory. The latter prints a SHA-256 digest of the sorted file paths and their content hashes. Inspect the pages, search results and third-party notices. Generated URLs and search index checks cannot assess the meaning of the text.
2. Keep the repository Actions variable `PAGES_RELEASE` unset for a verification-only run. The docs job summary shows the CI commit and site digest as one release identifier. Preview the intended revision and obtain approval for the specific build before publishing.
3. Confirm the Pages source is GitHub Actions and the github-pages environment accepts only main. After separate approval, configure the documentation domain, validate DNS and enable HTTPS. Keep the application domain independent.

### Publish and verify

- For one approved revision, set `PAGES_RELEASE` to the complete `commit:digest` from the CI summary. Run **MCPHere OSS checks and documentation deployment** manually on main. The run title indicates the intended action. Only a successful deploy job confirms publication. A changed revision or digest skips packaging. Confirm that the deploy job actually succeeded, then remove the variable.
- Only with explicit approval for ongoing deployment, set `PAGES_RELEASE` to `automatic`. Each successful main push or manual main run then qualifies. Remove the variable to disable future releases and cancel any pending deploys separately.
- Check the deployed homepage checksum and HTTP responses in the run log. Verify both languages, deep links, search and mobile navigation anonymously. Record the revision, digest and result in the issue.
- On failure, disable further releases. For a first deployment, unpublish the site if necessary. Otherwise restore the reviewed source through a revert on main, verify it and authorize its new release identifier. Re-running an obsolete revision cannot bypass the main check.

## Social previews

The root and /en/ use the English card. Russian pages use the Russian card. Run `node scripts/render-cards.mjs` to regenerate the approved PNGs after a branding change. Inspect both before committing. After each build, `npm test` checks initial HTML with JavaScript disabled, canonical production URLs and decoded image sizes.
