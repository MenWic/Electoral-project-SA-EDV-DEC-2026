#!/usr/bin/env bash
# Pruebas: sin argumentos corre ./mvnw verify, con un nombre corre solo esa clase o método
# Uso: scripts/test.sh | scripts/test.sh PartidosIntegrationTests
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
log="logs/test-$(date +%Y%m%d-%H%M%S).log"

if [ -z "$1" ]; then
  ./mvnw verify 2>&1 | tee "$log"
else
  ./mvnw test -Dtest="$1" 2>&1 | tee "$log"
fi
echo "Log: $log"
