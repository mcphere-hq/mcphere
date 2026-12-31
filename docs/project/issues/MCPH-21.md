# [MCPH-21] Align catalog and documentation branding and favicons

Use the same cobalt palette and application mark throughout the OSS catalog, offline demo and documentation portal. Preserve distinct read and write indicators.

## Acceptance criteria

- [x] Apply the shared mark and palette to the catalog and both documentation locales.
- [x] Verify SVG, ICO and Apple touch icon responses in the demo and portal.
- [x] Test navigation and icon paths at the root and under the project subpath.
- [ ] Verify both CI jobs on the revision containing these changes.

## Local verification on 2026-12-31

The core suite passed 45 checks and the demo passed 32 smoke checks. Maven verification passed, including PostgreSQL integration tests. Both VitePress builds, browser tests and Pages output checks passed. The icon files matched across the local demo and documentation portal. Remote CI is pending.
