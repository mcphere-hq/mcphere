# [MCPH-26] Add localized social previews to the documentation portal

Shared documentation links previously had no preview image.

## Acceptance criteria

- [x] Render localized Open Graph and Twitter cards in initial HTML for every public guide and landing page.
- [x] Test canonical URLs and 1200 × 630 PNG images on both build paths.
- [x] Verify CI, deploy the approved revision and confirm public metadata.

## Local verification on 2027-01-01

Both builds passed all 11 page checks without JavaScript, followed by browser tests and the Pages output audit. Manual workflow titles distinguish a verification run from a publication attempt.

## Production verification

[CI](https://github.com/mcphere-hq/mcphere/actions/runs/53042367338) passed on `ad198e8`. [GitHub Pages](https://github.com/mcphere-hq/mcphere/actions/runs/53042633375) deployed the approved build on 2026-12-31 at 21:41 UTC. The temporary release variable was removed.

- [x] Verified localized Open Graph and Twitter metadata on all 11 public pages without JavaScript.
- [x] Matched the [homepage](https://docs.mcphere.ru/) and both 1200 × 630 PNG files byte for byte with the tested build using the Meta crawler user agent.
- [x] Verified HTTPS redirection, navigation, filtering, search, language switching and the 404 response at desktop and mobile widths.

Existing social network caches were not tested.
