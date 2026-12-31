# [MCPH-07] Prepare the core repository for public access

Define the distribution terms and publication scope before changing visibility.

## Acceptance criteria

- [x] Record the owner's choice of Apache-2.0 for the OSS core source code.
- [x] Inventory runtime dependencies, documentation packages and the local container.
- [ ] Obtain approval for the release contents and resolve applicable third-party notices.
- [ ] Review files and history for secrets, data rights and material unsuitable for publication.
- [x] Obtain separate approval for the visibility change after review.

## Public access on 2026-12-31

The owner approved public access to the OSS source. Anonymous GitHub API requests verified the README, main branch at `e548d62`, all 18 issues and the [successful CI run](https://github.com/mcphere-hq/mcphere/actions/runs/52969602407). The project board is public. No release artifacts were published. Redistribution rights and notices remain under review.

## Local verification on 2026-12-31

The application JAR, demo JAR and container image include the official Apache-2.0 text. The application bundles 94 dependency JARs. Review third-party distribution terms and notices before release, including the Logback license options. This inventory does not cover the container base layers or documentation dependencies.

## Dependency inventory on 2026-12-31

The runtime and container share 94 identical dependency JARs. The documentation lockfile lists 175 dependencies. The local Linux arm64 image includes 140 OS packages and legal files for 49 Java modules. Before distributing built artifacts, review missing attribution texts, Logback license options, tokenizer data, bundled portal assets and container source obligations. The source candidate excludes these compiled artifacts.
