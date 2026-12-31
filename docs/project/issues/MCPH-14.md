# [MCPH-14] Bind setup requests to the displayed revision

Prevent setup for a different version if a profile changes between requests.

## Acceptance criteria

- [ ] Send the expected revision from the profile page with each setup request.
- [ ] On mismatch, ask the user to refresh and withhold the configuration.
- [ ] Test matching revisions, updates and withdrawals between requests.
