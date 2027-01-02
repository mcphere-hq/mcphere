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

A classic scrollbar shifted the logo by 7.5 CSS pixels between the index and Installation. A stable scrollbar gutter kept the logo, search and heading aligned in local Chromium tests at 1512 × 850 in both languages. Root and subpath builds passed in [release CI](https://github.com/mcphere-hq/mcphere/actions/runs/53171284143). Publication is pending.

## v0.2.0 documentation follow-up

The [v0.2.0 release](https://github.com/mcphere-hq/mcphere/releases/tag/v0.2.0) is public. On 2027-01-01 UTC the documentation portal still showed OSS 0.1.

- [ ] Prepare English and Russian OSS 0.2 guides for Verified Permissions. Test installation, strict search and the updatedAt requirement for get_setup against the tag.
- [x] Keep existing 0.1 URLs available and verify language switching preserves version and topic.
- [x] After preview and approval, verify both live entry points and record the URLs, release tag and UTC date.

Verified [English](https://docs.mcphere.ru/en/) and [Russian](https://docs.mcphere.ru/ru/) guides for v0.2.0 on 2027-01-01 UTC after [deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53175148591). Both version indexes and all 0.1 and 0.2 topics passed HTTPS checks at 390 and 1440 pixels. CI verified language switching on both versions.

## v0.3.0 guide preparation

- [x] Preview Connection Profiles in English and Russian. Preserve the 0.1 and 0.2 guide routes. Verify both root and subpath builds, search and version switching.
- [x] After v0.3.0 publication and separate deployment approval, verify live HTTPS routes and record the tag and UTC date.


## 0.3 live verification

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53195962588) published [v0.3.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.3.0) from 2745f5b on 2027-01-01 UTC. All 29 HTTPS routes responded, including the 0.1 and 0.2 archives, both changelogs, and the [Russian](https://docs.mcphere.ru/ru/oss/0.3/mcp/) and [English](https://docs.mcphere.ru/en/oss/0.3/mcp/) client guides. Both client guides passed Chromium checks at 390 and 1440 px. Removed the one-time release variable.

## 0.4 live verification

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53244170641) published v0.4.0 from 1bcb927 on 2027-01-02 UTC. All 37 HTTPS routes passed, covering both languages, both changelogs and versions 0.1 through 0.4. Checked the publisher claims guides at 390 and 1440 px. Removed the one-time release variable.

## 0.5 live verification

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53259421376) published c4b4fef on 2027-01-02 UTC. SHA-256 `9fa9a5ee69d96cc65467484ba78f6fda9955014b6402d23830df92b8d2ef9978`. All 45 HTTPS routes passed across versions 0.1 through 0.5, both languages and both changelogs. Verified the bilingual search example and switching to 0.4 at 390 and 1440 px, desktop search and the v0.5.0 installation links. Removed the one-time release variable.

## 0.6 live verification

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53279218717) published 67bb665 on 2027-01-02 UTC. All 55 HTTPS routes passed across versions 0.1 through 0.6. Chromium verified navigation, search and the fallback from Registry sync to the 0.5 index in both languages. Both installation guides link to v0.6.0.

## 0.7 live verification

[Deployment](https://github.com/mcphere-hq/mcphere/actions/runs/53299987891) published ab68ced on 2027-01-02 UTC. All 65 routes passed across versions 0.1 through 0.7. Version switching passed in Chromium at 390 and 1440 pixels. Desktop search passed in [Russian](https://docs.mcphere.ru/ru/oss/0.7/) and [English](https://docs.mcphere.ru/en/oss/0.7/). Both installation guides link to v0.7.0.
