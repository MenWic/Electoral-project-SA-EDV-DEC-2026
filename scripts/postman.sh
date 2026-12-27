#!/usr/bin/env bash
# Corre la colección de Postman con Newman; sin argumentos todas las carpetas, o solo las indicadas
# Uso: scripts/postman.sh | scripts/postman.sh "01 Cuentas" "03 Partidos"
set -eo pipefail
cd "$(dirname "$0")/.."
mkdir -p logs target/postman
log="logs/postman-$(date +%Y%m%d-%H%M%S).log"

# Archivo de 3 MB para el caso negativo de tamaño, no se versiona
head -c 3000000 /dev/zero > target/postman/logo-grande.png

folders=()
for name in "$@"; do folders+=(--folder "$name"); done

npx -y newman run postman/electoral.postman_collection.json \
  -e postman/local.postman_environment.json --env-var enrollmentMinutes=2 "${folders[@]}" 2>&1 | tee "$log"
echo "Log: $log"
