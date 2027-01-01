# Run MCPHere locally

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
