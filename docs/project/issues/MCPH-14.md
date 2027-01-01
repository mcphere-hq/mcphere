# [MCPH-14] Bind setup requests to the displayed revision

Prevent setup for a different version if a profile changes between requests.

## Acceptance criteria

- [x] Send the expected revision from the profile page with each setup request.
- [x] On mismatch, ask the user to refresh and withhold the configuration.
- [x] Test matching revisions, updates and withdrawals between requests.

## Local verification

The web catalog sends the exact updatedAt from the selected profile. REST and MCP withhold configuration and return REFRESH_REQUIRED for missing or stale revisions. A withdrawn or hidden ID remains unavailable. In Chromium, a simulated stale card showed a refresh action and no template. Reloading the current card restored the preview.

All 46 core checks, 36 demo checks and 24 Maven tests passed. The isolated Spring installation passed 36 checks both before and after restart with the same PostgreSQL volume. The revision guard shipped in v0.2.0.

Released in [v0.2.0](https://github.com/mcphere-hq/mcphere/releases/tag/v0.2.0). [CI on 92bd594](https://github.com/mcphere-hq/mcphere/actions/runs/53171284143) passed.
