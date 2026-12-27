#!/bin/sh
# Una base y un usuario común por servicio, en el mismo servidor PostgreSQL. Corre en cada arranque con el administrador
# y no cambia nada si ya existen
set -eu

create_database() {   # nombre (de la base y del usuario) y contraseña
  psql -q -v ON_ERROR_STOP=1 -v name="$1" -v password="$2" <<'SQL'
SELECT format('CREATE ROLE %I LOGIN', :'name')
 WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = :'name') \gexec
SELECT format('ALTER ROLE %I PASSWORD %L', :'name', :'password') \gexec
SELECT format('CREATE DATABASE %I OWNER %I', :'name', :'name')
 WHERE NOT EXISTS (SELECT FROM pg_database WHERE datname = :'name') \gexec
-- Solo su dueño puede conectarse: ningún servicio lee la base de otro
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC', :'name') \gexec
SQL
}

# Las bases propias del servidor también se cierran: un servicio solo se conecta a la suya
psql -q -v ON_ERROR_STOP=1 -c "REVOKE CONNECT ON DATABASE postgres, template1 FROM PUBLIC"

create_database electoral "$DB_PASSWORD"
create_database notifications "$NOTIFICATIONS_DB_PASSWORD"
create_database enrollment "$ENROLLMENT_DB_PASSWORD"
create_database voting "$VOTING_DB_PASSWORD"
