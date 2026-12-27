#!/usr/bin/env bash
# Exporta el contrato OpenAPI de cada servicio de negocio a docs/openapi, con sus endpoints internos
# Necesita el sistema arriba (scripts/up.sh)
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p docs/openapi

while read -r service port; do
  curl -fsS "http://127.0.0.1:$port/v3/api-docs.yaml" -o "docs/openapi/$service.yaml"
  echo "docs/openapi/$service.yaml"
done <<SERVICES
electoral-api 8081
notifications-service 8082
enrollment-service 8083
voting-service 8084
SERVICES
