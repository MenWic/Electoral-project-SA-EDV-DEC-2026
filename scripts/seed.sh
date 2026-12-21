#!/usr/bin/env bash
# Datos de demostración: aplica db/migration y db/demo, lo mismo que hace el perfil demo al arrancar
set -e
cd "$(dirname "$0")/.."

docker compose run --rm flyway -locations=filesystem:/flyway/db/migration,filesystem:/flyway/db/demo migrate
