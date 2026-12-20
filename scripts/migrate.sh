#!/usr/bin/env bash
# Migraciones de Flyway sin levantar la API. Sin argumentos aplica, con "info" muestra el estado
# Uso: scripts/migrate.sh | scripts/migrate.sh info
set -e
cd "$(dirname "$0")/.."

docker compose run --rm flyway -locations=filesystem:/flyway/db/migration "${1:-migrate}"
