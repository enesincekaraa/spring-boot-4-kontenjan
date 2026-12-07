#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."

if [[ ! -f .env ]]; then
  umask 077
  gecici=$(mktemp .env.XXXXXX)
  trap 'rm -f "$gecici"' EXIT
  {
    printf 'KONTENJAN_DB_PASSWORD=%s\n' "$(openssl rand -hex 24)"
    printf 'KONTENJAN_PAROLA=%s\n' "$(openssl rand -hex 24)"
  } > "$gecici"
  ln "$gecici" .env || [[ -f .env ]]
  rm -f "$gecici"
  trap - EXIT
fi

set -a
source ./.env
set +a
docker compose up -d --wait
exec mvn spring-boot:run
