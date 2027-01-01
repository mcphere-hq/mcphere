# [MCPH-32] Switch guide versions without losing the language or topic

Start after MCPH-31. Readers using an earlier release need the matching instructions. Keep the changelog independent of the selected guide version.

## Acceptance criteria

- [ ] Add a keyboard-accessible version menu to the desktop and mobile documentation header. Show the selected major.minor line and identify the current release in both languages.
- [ ] Switch between v0.2 and v0.1 on the same topic and in the same language. Switching languages must also preserve the selected version and topic.
- [ ] If the target version lacks a topic, open its localized guide index with a clear explanation. Keep existing URLs, immutable snapshots and the archive notice.
- [ ] Generate choices from the supported versions list. Update the release checklist so each new minor line is added once and patch releases reuse its entry.
- [ ] Test both base paths, keyboard navigation, mobile layout and deep links. Verify both live locales after approval.
