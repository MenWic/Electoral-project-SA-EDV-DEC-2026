#!/usr/bin/env bash
# Sigue los logs en Docker y los guarda en logs/ (Ctrl+C para salir). Sin argumentos, los servicios propios
# Uso: scripts/logs.sh | scripts/logs.sh gateway
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
log="logs/docker-$(date +%Y%m%d-%H%M%S).log"

services=("$@")
if [ ${#services[@]} -eq 0 ]; then services=(discovery-server gateway electoral-api enrollment-service voting-service notifications-service); fi

echo "Log: $log"
docker compose logs -f --no-color "${services[@]}" 2>&1 | tee "$log"
