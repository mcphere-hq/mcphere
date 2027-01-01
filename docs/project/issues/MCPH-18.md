# [MCPH-18] Prepare bilingual OSS documentation

Match the guides to the application version and review the publication contents.

## Acceptance criteria

- [ ] Verify installation, search and MCP connection instructions in English and Russian.
- [x] Build the portal at the root and a subpath. Check links, search, language switching and mobile layout.
- [x] Review the page list and search index. Show a preview and obtain separate publication approval.

## Progress on 2026-12-31

[CI on 3313830](https://github.com/mcphere-hq/mcphere/actions/runs/52972112091) passed both portal builds and browser checks. The owner accepted the bilingual landing page design. Local checks verified the Pages file list and search routes. This run verified the preview only.

[CI on 7461093](https://github.com/mcphere-hq/mcphere/actions/runs/52974338279) passed both verification jobs. Packaging and deployment were skipped. The documentation domain was configured before the first deployment. Branding checks are tracked in #19.

## First publication (2026-12-31 UTC)

[GitHub Actions](https://github.com/mcphere-hq/mcphere/actions/runs/53039296315) published the approved [OSS 0.1 documentation](https://docs.mcphere.ru/) from `d19e799`. The site SHA-256 was `54892350366794f65dd76fa51f56ba35cf723fe4d91658d3ab8fa8e7355bdfac`. HTTPS enforcement is active. The public homepage matched the build, and the one-time release variable was removed.

The first live filter check timed out. After waiting for network idle, anonymous browser tests passed at 390 and 1440 pixels in both languages, including navigation, filtering, language switching, search and the missing-page response. Verification of the guide commands and distribution notices remains open.

## Guide navigation (2027-01-01)

A classic scrollbar shifted the logo by 7.5 CSS pixels between the index and Installation. A stable scrollbar gutter kept the logo, search and heading aligned in local Chromium tests at 1512 × 850 in both languages. Root and subpath builds passed. CI and publication are pending.
