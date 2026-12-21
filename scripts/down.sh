#!/usr/bin/env bash
# Detiene y quita los contenedores; los volúmenes (datos) se conservan
set -e
cd "$(dirname "$0")/.."

docker compose down
