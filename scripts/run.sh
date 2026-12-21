#!/usr/bin/env bash
# API en local con Maven y sus servicios en Docker; la salida queda también en logs/
# Uso: scripts/run.sh | scripts/run.sh demo
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
log="logs/run-$(date +%Y%m%d-%H%M%S).log"

docker compose up -d --wait postgres mailpit seaweedfs
echo "Log: $log"
./mvnw spring-boot:run ${1:+-Dspring-boot.run.profiles=$1} 2>&1 | tee "$log"
