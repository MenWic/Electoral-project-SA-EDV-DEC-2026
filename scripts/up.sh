#!/usr/bin/env bash
# Todo en Docker: construye las imágenes propias y levanta el sistema completo
set -e
cd "$(dirname "$0")/.."

docker compose up -d --build
docker compose ps
echo "Entrada: http://localhost:8080  Swagger: http://localhost:8081/swagger-ui.html  Eureka: http://localhost:8761"
echo "Mailpit: http://localhost:8025  Logs: scripts/logs.sh"
