#!/usr/bin/env bash
# Un servicio en local con Maven y lo que necesita en Docker; la salida queda también en logs/
# Uso: scripts/run.sh | scripts/run.sh electoral-api demo | scripts/run.sh gateway
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs
service="${1:-electoral-api}"
log="$PWD/logs/run-$service-$(date +%Y%m%d-%H%M%S).log"

docker compose up -d --wait discovery-server postgres rabbitmq mailpit seaweedfs
docker compose run --rm databases
echo "Log: $log"
cd "$service"
./mvnw spring-boot:run ${2:+-Dspring-boot.run.profiles=$2} 2>&1 | tee "$log"
