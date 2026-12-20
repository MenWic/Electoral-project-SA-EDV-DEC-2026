#!/usr/bin/env bash
# Correo de prueba por SMTP a Mailpit (localhost:1025) para comprobar el servicio de correo
# Uso: scripts/mail.sh | scripts/mail.sh alguien@example.org
set -e
to="${1:-prueba@example.org}"

printf 'From: electoral@example.org\r\nTo: %s\r\nSubject: Correo de prueba\r\nContent-Type: text/plain; charset=UTF-8\r\n\r\nSi lo ves en Mailpit, el SMTP local funciona\r\n' "$to" \
  | curl -sS smtp://localhost:1025 --mail-from electoral@example.org --mail-rcpt "$to" -T -
echo "Enviado a $to. Revísalo en http://localhost:8025"
