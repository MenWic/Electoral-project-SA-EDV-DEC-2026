#!/usr/bin/env bash
# Todo en Docker: construye las imágenes propias y levanta el sistema completo
set -e
cd "$(dirname "$0")/.."

docker compose up -d --build
docker compose ps
echo "Entrada: http://localhost:8080  Eureka: http://localhost:8761  RabbitMQ: http://localhost:15672"
echo "Swagger: http://localhost:8081/swagger-ui.html (y 8082, 8083 y 8084, los otros servicios)"
echo "Mailpit: http://localhost:8025  Logs: scripts/logs.sh"
