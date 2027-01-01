# [MCPH-31] Publish the OSS changelog on the documentation portal

Let readers find changes by release under Project → Changelog. Keep CHANGELOG.md as the single source. The guide version selector is a separate follow-up (MCPH-32).

## Acceptance criteria

- [x] Generate /ru/changelog/ and /en/changelog/ with localized navigation, an English source notice on the Russian page and a link to the original on GitHub.
- [x] Show Unreleased and dated releases in the outline. Resolve repository-relative links against GitHub.
- [x] Remove the archive shortcut from current guides. Preserve previous URLs, the archive notice and the link to the same topic in the current version.
- [ ] Pass CI, publish after approval and verify both languages, release anchors and existing guide URLs over HTTPS.

## Local verification

Root and /mcphere/ builds passed Chromium tests at 390 and 1440 pixels. The Pages file audit passed. The Russian Project menu and the 0.1.0 outline link also passed a desktop check.
