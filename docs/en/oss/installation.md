# Run MCPHere locally

Extract the [v0.6.0 source archive](https://github.com/mcphere-hq/mcphere/releases/tag/v0.6.0).

When upgrading from 0.5.0, stop writes and [back up PostgreSQL](https://github.com/mcphere-hq/mcphere/blob/v0.6.0/docs/releases/v0.6.0.md#upgrade-from-v050). Flyway applies migration V4 on startup. To return to 0.5, restore the pre-upgrade backup into a separate database.

Use a local catalog to compare server permissions before configuring a client. Start with synthetic data. You need Bash and JDK 21 in the project directory.

```sh
bash scripts/build-demo.sh
java -jar dist/mcphere-demo.jar
```

Open [the catalog](http://127.0.0.1:8080/). The demo has six profiles across five servers. Stop it with Ctrl+C before starting Compose on the same port.

## Persist the catalog

For PostgreSQL, use Docker Compose, BuildKit, OpenSSL and curl. The first run downloads images and dependencies.

```sh
bash scripts/start.sh
docker compose ps
```

Keep the generated .env file private. Use `docker compose down` to stop without deleting the database volume. Keep this prototype on loopback.

To import server descriptions from the official Registry, see [Registry sync](registry.md).
