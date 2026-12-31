# [MCPH-11] Extract tool and permission claims from GitHub

Use only approved public repositories. Treat README statements as leads for operator review.

## Acceptance criteria

- [ ] Match the server and version to a repository and exact revision. Record the stable ID, ETag, archive status and release association.
- [ ] Extract only explicit tool, authentication and permission claims. Link each claim to the source lines at that revision.
- [ ] Check that a README alone cannot verify permissions. Test changed sources and unavailable repositories.
- [ ] Never execute repository code or publish README contents or secrets.
