# [MCPH-26] Add localized social previews to the documentation portal

Shared documentation links currently have no preview image.

## Acceptance criteria

- [x] Render localized Open Graph and Twitter cards in initial HTML for every public guide and landing page.
- [x] Test canonical URLs and 1200 × 630 PNG images on both build paths.
- [ ] Verify CI, deploy the approved revision and confirm public metadata.

## Local verification on 2027-01-01

Both builds passed all 11 page checks without JavaScript, followed by browser tests and the Pages output audit. Manual workflow titles distinguish a verification run from a publication attempt.
