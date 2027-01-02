# MCPHere

![MCPHere — Find an MCP server and check permissions before connecting your agent.](docs/assets/mcphere.png)

English · [Русский](README.ru.md) · [Documentation](docs/README.md) · [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changes](CHANGELOG.md) · [OSS board](https://github.com/orgs/mcphere-hq/projects/1/views/2)

**Find an MCP server for your task and choose a connection profile that works with your client and requires only the permissions you need.** If your agent only searches documents, compare profiles to see which ones also request write access.

In 0.7.0, the catalog preserves result order between pages and skips withdrawn profiles. [Continue a search](docs/en/common/search.md) · [Upgrade from 0.6.0](docs/releases/v0.7.0.md)

In v0.6.0, an interrupted Registry import resumes from the last saved page boundary. See [Registry sync](docs/en/oss/registry.md) to enable imports, check progress and understand quarantine.

Try `database schema` and «схема базы данных» in v0.5.0. Both find demo profile D. [Search comparison](docs/development/MCPH-16-search.md).

In v0.4.0, GitHub links show where a publisher describes a tool or permission. Check the independent verification status separately. [Replay the offline QMD example](docs/development/MCPH-11-qmd.md).

MCPHere 0.7.0 is a local OSS prototype. Its web catalog, REST API and four read-only MCP tools let you or your agent compare profiles before you decide what to connect. No account is needed.

For REST setup and MCP `get_setup`, send the selected profile’s exact `updatedAt`. If you receive `REFRESH_REQUIRED`, refresh the profile and check permissions again. See the [v0.6.0 upgrade guide](docs/releases/v0.6.0.md).

In profile A, switch between VS Code, Claude Code and Codex. Copying a preview leaves client files untouched. Check permissions separately if you change clients.

## 1. Try the demo

From the repository root with Bash and JDK 21, run

```sh
bash scripts/build-demo.sh
java -jar dist/mcphere-demo.jar
```

Open [the catalog](http://127.0.0.1:8080/). Use `java -jar dist/mcphere-demo.jar 8090` for another port. Stop with Ctrl+C. The current catalog UI is in Russian.

1. Search for `document search`. Profiles A and B belong to the same server.
2. Select **Сравнить** on each card and compare them. B also requires `documents.write`.
3. Enable **Только чтение** (read only). Only A remains. Searching for `mail` with that filter returns no matches because the permissions are unknown.
4. Choose **Подключить MCP** to connect to the catalog. Merge the [example](examples/vscode-mcp.json) into the `servers` section of your project's `.vscode/mcp.json`. The catalog endpoint is `http://127.0.0.1:8080/mcp`.

All five sample servers and six profiles are synthetic. URLs under `example.invalid` are previews. MCPHere never runs third-party servers.

### Test a local snapshot

```sh
java -jar dist/mcphere-demo.jar 8090 examples/local.json
```

Open [port 8090](http://127.0.0.1:8090/) to see the sample wiki. Stop the process and test withdrawal followed by replay.

```sh
java -jar dist/mcphere-demo.jar 8090 examples/local.json examples/withdraw.json examples/local.json
```

The catalog stays empty. The demo loads snapshots in order instead of the samples and keeps them in memory. See the [API](docs/API.md) and [JSON Schema](examples/catalog.schema.json).

## 2. Run Spring Boot and PostgreSQL

Stop the demo first. Use Docker with Compose v2 or later, BuildKit, Bash, OpenSSL and curl. The first build needs access to image registries and Maven Central.

```sh
bash scripts/start.sh
```

The script generates two passwords in a local `.env` on first launch, builds the image and waits for health. Keep the file protected with the database backup. Editing passwords in this file will not rotate credentials in an existing volume.

```sh
docker compose ps
docker compose logs -f app
docker compose down
```

The last command stops the stack and preserves the volume. PostgreSQL stays on the Compose network. Only a trusted local operator should use this installation. Keep it on loopback. Host and Origin checks do not authenticate users.

| Compose variable | Default | Effect |
|---|---|---|
| MCPHERE_PORT | 8080 | Host port on 127.0.0.1 |
| MCPHERE_SAMPLES | true | Load and display sample data. Standalone Spring defaults to false |
| MCPHERE_PUBLIC_ONLY | false | Restrict reads to Registry records |
| MCPHERE_REGISTRY_ENABLED | false | Enable scheduled import. See the [full scan and recovery results](docs/development/MCPH-15-registry.md) |
| MCPHERE_ENVIRONMENT | empty | Operator-defined environment ID. Required for review submissions and verification files |
| MCPHERE_REVIEW_ACCOUNTS | empty | Enable [evidence review roles](docs/development/MCPH-03-permissions.md) with named accounts and token digests |
| MCPHERE_VERIFICATION_FILE | empty | Operator-controlled JSON file under /verifications, read at startup. Never trust a catalog import as proof. See the [format](docs/API.md) |
| MCPHERE_IMPORT_FILE | empty | Import a format 1 snapshot mounted under /imports |

Apply changes with `docker compose up -d`. Standalone Spring reads process variables. Compose reads `.env`.

### Import and export

With the stack running and an unused `imports/catalog.json` path, run

```sh
cp examples/local.json imports/catalog.json
MCPHERE_SAMPLES=false MCPHERE_IMPORT_FILE=/imports/catalog.json docker compose up -d --force-recreate app
```

Persist those two settings in `.env` for subsequent starts. UID 10001 must be able to read the file. Only import metadata suitable for everyone with access to the local catalog.

Export active LOCAL records using a separate container. Use an unused container name and output path. After checking the startup logs, confirm the container is running before copying the file.

```sh
docker compose run -d --no-deps --name mcphere-local-export \
  -e MCPHERE_EXPORT_FILE=/tmp/catalog.json -e MCPHERE_IMPORT_FILE= \
  -e MCPHERE_REGISTRY_ENABLED=false -e MCPHERE_SAMPLES=false app
docker logs mcphere-local-export
docker exec mcphere-local-export test -s /tmp/catalog.json &&
  (umask 077; set -C; docker exec mcphere-local-export cat /tmp/catalog.json > ./local-export.json) &&
  docker stop mcphere-local-export &&
  docker rm mcphere-local-export
```

If the file is not ready yet, check the container logs and retry from `docker exec`. The output is read inside the container because Docker Desktop may not expose files on tmpfs to `docker cp`.

Back up PostgreSQL to retain withdrawals, events and synchronization progress. Browser bookmarks and their JSON export cover only the user's selection.

## 3. Verify

Quick checks use Bash, JDK 21 and Python 3.10+.

```sh
bash scripts/check-core.sh
bash scripts/build-demo.sh
python3 scripts/smoke.py --demo
```

The full checks need Docker and a fresh sample database with synchronization disabled. The wrapper downloads Maven 3.9.9 on first use.

```sh
./mvnw -B -ntp verify
bash scripts/start.sh
python3 scripts/smoke.py --url http://127.0.0.1:8080
```

Run `docker compose down` without deleting volumes and repeat the last two commands from the same directory with the same project name and credentials. [CI](.github/workflows/ci.yml) checks cluster identity, profile and event counts, and the first event timestamp. See [verification results](docs/VERIFICATION.md).

## 4. Repository map

| Path | Contents |
|---|---|
| src/main/java/ru/mcphere | Domain rules, search, setup, import and adapters |
| src/main/resources | Thymeleaf, JS, CSS, configuration and Flyway |
| src/test | Architecture and PostgreSQL tests |
| demo | Standalone JDK adapters, excluded from the application image |
| deploy, compose.yaml, Dockerfile | Local stack and database setup |
| scripts, .github/workflows | Build, tests and CI |
| examples | Local snapshots, withdrawal and VS Code configuration |
| docs | [Structure](docs/PROJECT-STRUCTURE.md), [architecture](docs/MCPHere_Architecture_v0.1.0.md), [MCP](docs/MCP-SERVER.md), [decisions](docs/development/adr/README.md) |
| website | [Local guide preview](website/README.md) |

## 5. Status

[Readiness](docs/READINESS.md) · [Roadmap](docs/ROADMAP.md) · [Tasks](docs/project/README.md) · [Backlog](docs/project/backlog.csv)

This is an engineering preview. The project does not configure a public domain.

## License

The MCPHere OSS core source code is licensed under the [Apache License, Version 2.0](LICENSE) (SPDX `Apache-2.0`). Third-party dependencies and imported catalog data retain their own terms. Check the source terms before redistributing data.
