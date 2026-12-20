#!/usr/bin/env bash
# Sigue los logs de la API en Docker y los guarda en logs/ (Ctrl+C para salir)
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
log="logs/docker-api-$(date +%Y%m%d-%H%M%S).log"

echo "Log: $log"
docker compose logs -f --no-color api 2>&1 | tee "$log"
