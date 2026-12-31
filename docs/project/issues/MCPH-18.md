# [MCPH-18] Prepare bilingual OSS documentation

Match the guides to the application version and review the publication contents.

## Acceptance criteria

- [ ] Verify installation, search and MCP connection instructions in English and Russian.
- [x] Build the portal at the root and a subpath. Check links, search, language switching and mobile layout.
- [ ] Review the page list and search index. Show a preview and obtain separate publication approval.

## Progress on 2026-12-31

[CI on 3313830](https://github.com/mcphere-hq/mcphere/actions/runs/52972112091) passed both portal builds and browser checks. The owner accepted the bilingual landing page design. Local checks verified the Pages file list and search routes. Domain configuration, review of distribution notices and publication approval remain open. No site has been deployed.

[CI on 7461093](https://github.com/mcphere-hq/mcphere/actions/runs/52974338279) passed both verification jobs. Packaging and deployment were skipped. The documentation domain is configured in Pages. DNS, HTTPS and the first publication still require verification. Branding checks are tracked in #19.
