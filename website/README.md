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

Open [English](http://127.0.0.1:4173/en/oss/0.1/) or [Русский](http://127.0.0.1:4173/ru/oss/0.1/). Use `PORT=4187 npm run preview` to change the loopback port. Stop with Ctrl+C before rebuilding.

To check a path prefix, use `DOCS_BASE=/mcphere/ npm run build` and `DOCS_BASE=/mcphere/ npm test` in the same directory. Rebuild without DOCS_BASE before serving at the root. The test starts its own temporary server. It checks both languages, desktop and mobile layouts, navigation, search, a language switch and a missing route.

This is a local preview. The checks do not publish anything.
