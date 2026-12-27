#!/usr/bin/env bash
# Pruebas: sin argumentos corre ./mvnw verify en cada servicio; con un servicio, solo ese; con una clase, solo esa
# Uso: scripts/test.sh | scripts/test.sh gateway | scripts/test.sh electoral-api PartidosIntegrationTests
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
log="$PWD/logs/test-$(date +%Y%m%d-%H%M%S).log"

services=(discovery-server gateway electoral-api enrollment-service voting-service notifications-service)
if [ -n "$1" ]; then services=("$1"); fi
goal=(verify)
if [ -n "$2" ]; then goal=(test "-Dtest=$2"); fi

for service in "${services[@]}"; do
  (cd "$service" && ./mvnw "${goal[@]}") 2>&1 | tee -a "$log"
done
echo "Log: $log"
