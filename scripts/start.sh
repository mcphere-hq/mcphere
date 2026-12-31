#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
docker compose version >/dev/null
if [[ ! -e .env ]]; then
  (
    umask 077
    set -o noclobber
    admin=$(openssl rand -hex 24)
    app=$(openssl rand -hex 24)
    sed -e "s/^POSTGRES_PASSWORD=.*/POSTGRES_PASSWORD=$admin/" \
        -e "s/^DB_PASSWORD=.*/DB_PASSWORD=$app/" .env.example >.env
  )
fi
docker compose up --build -d
binding=$(docker compose port app 8080)
url="http://$binding"
for i in {1..90}; do
  if curl --silent --fail --max-time 2 "$url/actuator/health" | grep -q '"UP"'; then
    printf 'MCPHere   %s/\nREST      %s/api/v1/servers\nMCP       %s/mcp\n' "$url" "$url" "$url"
    exit 0
  fi
  sleep 2
done
echo 'MCPHere did not become ready. See docker compose logs app db.' >&2
exit 1
