# Security and reporting

MCPHere 0.1.0 is a local engineering preview for a trusted operator. There is no published support window. Keep the application on loopback and PostgreSQL on the private Compose network. Do not expose this installation to the internet.

## Report privately

Use the repository's private vulnerability reporting option if enabled. Otherwise contact a repository maintainer through an established private channel to arrange a report. Do not post sensitive details in public issues, discussions, or pull requests.

Include the affected commit or version, deployment mode, expected and observed behavior, impact, and a minimal example using synthetic data. Remove tokens, cookies, connection strings, private addresses and personal information. Do not test against another user's data or a live deployment.

## Catalog trust

A catalog listing does not establish that a server is safe. Treat imported descriptions and setup examples as untrusted. A local file can claim TESTED. Check the source, target, tool list, permissions, and date independently before connecting. Never put secrets in catalog snapshots. If a credential is exposed, revoke or rotate it at the issuing service.
