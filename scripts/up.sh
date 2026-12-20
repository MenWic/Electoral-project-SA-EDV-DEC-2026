#!/usr/bin/env bash
# Todo en Docker: construye la imagen de la API y levanta los cuatro servicios
set -e
cd "$(dirname "$0")/.."

docker compose up -d --build
docker compose ps
echo "Swagger: http://localhost:8080/swagger-ui.html  Mailpit: http://localhost:8025  Logs: scripts/logs.sh"
