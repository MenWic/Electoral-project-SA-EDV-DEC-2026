# electoral-api

Monolito modular en Java 25 y Spring Boot para simular un proceso electoral en Guatemala.

## Demostración

Usa Docker con Compose v2. Si ya corre el entorno local, detenlo con `docker compose stop` para liberar los puertos. Crea los archivos de configuración como se indica en [Desarrollo local](#desarrollo-local). En `.env`, completa las variables de [.env.example](.env.example), `DOCKERHUB_USER` ya trae `menwic`, el propietario de la imagen publicada. Una vez publicada la versión 1.0.0, ejecuta desde la raíz del repositorio lo siguiente.

```sh
docker compose -p electoral-demo -f compose.demo.yaml up -d --wait
curl http://127.0.0.1:8080/actuator/health/readiness
```

1. Abre [Swagger](http://127.0.0.1:8080/swagger-ui.html). El perfil `demo` carga `GT-2026-DEMO` ya publicada. En [participación](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/participation) votaron 4 de 5 empadronados. Muestra los [resultados](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/results) de Quetzaltenango y Santa Catarina Pinula y repite la consulta con `Accept: application/pdf`. Los logos, fotos y documentos solo tienen claves de ejemplo. Las cuentas sintéticas de la semilla no permiten iniciar sesión.
2. Para una elección nueva, sigue las [instrucciones de Postman](postman/README.md) o ejecuta `scripts/postman.sh` con Node y npx. Recorre en orden 00 Salud, 01 Cuentas, 02 Elección y centros, 03 Partidos, 04 Candidaturas, 05 Programación y padrón, 06 Jornada y voto, 07 Cierre y resultados y 08 Correos. Desde la creación hasta el cierre transcurren cuatro intervalos de `phaseMinutes`, unos 8 minutos con el valor 2. Revisa los correos en [Mailpit](http://127.0.0.1:8025).
3. Para mostrar los [fallos de RENAP](docs/renap-datos-demo.md), cambia el CUI en una petición de registro individual. Usa `9999999990001` para un 503 inmediato, `9999999990002` para un 500 inmediato y `9999999990003` para un 503 tras 30 segundos. En este último caso la API puede agotar antes su tiempo de espera.

Para detener la demo conservando sus datos, ejecuta `docker compose -p electoral-demo -f compose.demo.yaml down`.

### Publicación en Docker Hub

El propietario puede construir y publicar la imagen con su usuario de Docker Hub desde la raíz del repositorio.

```sh
DOCKERHUB_USER=$(sed -n 's/^DOCKERHUB_USER=//p' .env)
docker login
docker buildx build --platform linux/amd64,linux/arm64 -t "$DOCKERHUB_USER/electoral-api:1.0.0" --push .
```

La etiqueta es multiplataforma (Intel/AMD y ARM): Docker descarga la variante del equipo que la ejecuta.

## Desarrollo local

Se requieren Java 25, Docker con Compose v2 y acceso a Maven Central. Maven Wrapper viene incluido.

```sh
cp .env.example .env
cp s3.example.json s3.json
```

Completa `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET` en el entorno o en `.env`. Sustituye los valores ficticios y mantén las claves S3 sincronizadas con `s3.json`. Usa un `JWT_SECRET` de al menos 32 bytes. No subas ninguno de los dos archivos locales.

```sh
docker compose up -d --build
docker compose ps
curl http://localhost:8080/actuator/health/readiness
```

Usa `docker compose down` para detener el entorno local conservando sus volúmenes.

| Servicio | Dirección |
| --- | --- |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Mailpit | http://127.0.0.1:8025 |
| SeaweedFS Filer | http://localhost:8888 |
| S3 | http://localhost:8333 |

La API en Docker envía correo a `mailpit:1025`; desde la Mac el mismo SMTP queda en `localhost:1025`. Los perfiles activos de la API en Docker son `docker,demo`.

## Scripts

Comandos cortos en `scripts/`, se ejecutan desde la raíz. Los que generan salida la guardan también en `logs/` (ignorada por Git), un archivo por ejecución.

| Comando | Qué hace |
| --- | --- |
| `scripts/test.sh` | `./mvnw verify` completo; con un nombre (`scripts/test.sh PartidosIntegrationTests`) solo esa clase |
| `scripts/run.sh` | PostgreSQL, Mailpit y SeaweedFS en Docker y la API con Maven; `scripts/run.sh demo` usa el perfil demo |
| `scripts/up.sh` | todo en Docker, construyendo la imagen de la API |
| `scripts/logs.sh` | sigue los logs de la API en Docker |
| `scripts/down.sh` | quita los contenedores y conserva los datos |
| `scripts/migrate.sh` | aplica las migraciones de Flyway sin la API; `scripts/migrate.sh info` muestra su estado |
| `scripts/seed.sh` | aplica también los datos de `db/demo` (lo mismo que el perfil demo al arrancar) |
| `scripts/mail.sh` | envía un correo de prueba a Mailpit por SMTP |
| `scripts/postman.sh` | corre la colección de Postman con Newman; acepta nombres de carpeta |
| `scripts/diagramas.sh` | genera los SVG de `docs/diagramas` desde sus fuentes Mermaid; acepta nombres de diagrama |

## Pruebas

Con Docker encendido, ejecuta `./mvnw verify`. Testcontainers levanta PostgreSQL 17 de forma independiente. Las pruebas usan valores ficticios y no necesitan credenciales de RENAP. Consulta `target/site/jacoco/index.html` para la cobertura de dominio y casos de uso; `verify` falla por debajo del 50 %. La copia del reporte de la entrega está en [docs/cobertura](docs/cobertura/index.html).

La evidencia de funcionamiento es la colección de Postman en `postman/`: carpetas por flujo del enunciado, en orden, con casos negativos y un entorno local sin secretos. Herramienta, orden de ejecución y datos en [postman/README.md](postman/README.md). Las peticiones de `http/` (cliente HTTP de IntelliJ) se conservan como apoyo y sus archivos de prueba (`http/files`) los usa también Postman.

## Documentación

- `AGENTS.md`: reglas de desarrollo; `docs/guias/`: criterios, plantillas y checklist.
- `docs/manual-tecnico.md`: manual técnico (arquitectura, C4, RENAP, consistencia y privacidad del voto).
- `docs/adr/`: decisiones de arquitectura.
- Swagger UI en http://localhost:8080/swagger-ui.html con ejemplos por operación; use **Authorize** con el `accessToken` del login.
- Estado: elecciones, centros y mesas, cuentas y RENAP, partidos y candidaturas, padrón, programar la elección, voto, correos y resultados (JSON y PDF).

## Estructura

Paquete raíz `gt.edu.cunoc.electoral`. Las dependencias entre módulos pasan por `core.moduleapi`.

- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`, `padron`.
- `elections` (elección, calendario, transiciones, publicación, centros y mesas) ← `partidos`, `padron`, `voting`, `results`.
- `partidos` (partidos, candidaturas, revisión, archivos) ← `voting`, `notifications`; implementa la SPI `ICandidacyFacts` de `elections`.
- `padron` (empadronamiento y ocupación) ← `voting`, `results`, `notifications`. `voting` (participación, papeleta, escrutinio en conteos) ← `results`.
- `identity` (cuentas, login, JWT) ← `notifications`. `notifications` escucha eventos de `partidos` y `padron`.
- Nadie depende de `results` ni de `notifications`. `shared` no depende de ningún módulo.

`shared` contiene errores, seguridad y trazabilidad. `configuration` reúne propiedades validadas y el reloj de Guatemala. Flyway crea siete esquemas en V1. El adaptador de RENAP no necesita esquema propio. Consulta [AGENTS.md](AGENTS.md) antes de añadir un caso de uso.
