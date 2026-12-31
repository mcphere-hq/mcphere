# MCPHere OSS guide preview

The local VitePress build reads only the topics listed in [scripts/guides.mjs](scripts/guides.mjs). Edit the Markdown in [English](../docs/en) and [Russian](../docs/ru). Keep matching filenames, topic IDs and code samples. Never edit generated output. The build replaces the entire .generated directory.

From website/ with Node.js 26 and npm, run

```sh
npm ci --ignore-scripts
npx --no-install playwright install chromium --only-shell
npm run build
npm test
npm run preview
```

Preview the landing page in [English](http://127.0.0.1:4173/en/) or [Русский](http://127.0.0.1:4173/ru/). Toggle read-only access to see which sample profile remains.

Open [English](http://127.0.0.1:4173/en/oss/0.1/) or [Русский](http://127.0.0.1:4173/ru/oss/0.1/). Use `PORT=4187 npm run preview` to change the loopback port. Stop with Ctrl+C before rebuilding.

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
