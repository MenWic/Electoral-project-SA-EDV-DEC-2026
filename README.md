# electoral-api

Base de un monolito modular para un proceso electoral simulado. Esta etapa incluye infraestructura y componentes transversales. Los casos de uso y las tablas de negocio quedan para cada módulo.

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

Para usar la imagen publicada, define `DOCKERHUB_USER` y ejecuta `docker compose -f compose.demo.yaml up -d` cuando exista la etiqueta `1.0.0`. Usa `docker compose down` para detener el entorno local conservando sus volúmenes.

| Servicio | Dirección |
| --- | --- |
| Swagger UI | http://localhost:8080/swagger-ui.html |
| Mailpit | http://localhost:8025 |
| SeaweedFS Filer | http://localhost:8888 |
| S3 | http://localhost:8333 |

SMTP solo está disponible dentro de la red de Compose en `mailpit:1025`. Los perfiles activos de la API son `docker,demo`.

## Pruebas

Con Docker encendido, ejecuta `./mvnw verify`. Testcontainers levanta PostgreSQL 17 de forma independiente. Las pruebas usan valores ficticios y no necesitan credenciales de RENAP. Consulta `target/site/jacoco/index.html` para la cobertura de dominio y casos de uso. El umbral del 50 % se aplica cuando exista lógica medible.

En el cliente HTTP de IntelliJ selecciona el entorno `local` y ejecuta `http/00-health.http`. Las tres consultas de salud deben responder 200 y la ruta protegida sin token debe responder 401. La prueba de `/actuator/env` usa un JWT válido para confirmar que la ruta no está expuesta (404).

## Documentación

- `AGENTS.md`: reglas de desarrollo; `docs/guias/`: criterios, plantillas y checklist.
- `docs/manual-tecnico.md`: manual técnico (arquitectura, C4, RENAP, consistencia y privacidad del voto).
- `docs/adr/`: decisiones de arquitectura.
- Swagger UI en http://localhost:8080/swagger-ui.html con ejemplos por operación; use **Authorize** con el `accessToken` del login.
- Estado: elecciones, centros y mesas, cuentas y RENAP, partidos y candidaturas, y padrón. Faltan programar la elección, voto, resultados y correos.

## Estructura

Paquete raíz `gt.edu.cunoc.electoral`. Las dependencias entre módulos pasan por `core.moduleapi`. Cada módulo comienza solo con la documentación de su contrato.

- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`, `padron`.
- `elections` (elección, calendario, transiciones, publicación, centros y mesas) ← `partidos`, `padron`, `voting`, `results`.
- `partidos` (partidos, candidaturas, revisión, archivos) ← `voting`, `notifications`; implementa la SPI `ICandidacyFacts` de `elections`.
- `padron` (empadronamiento y ocupación) ← `voting`, `results`, `notifications`. `voting` (participación, papeleta, escrutinio en conteos) ← `results`.
- `identity` (cuentas, login, JWT) ← `notifications`. `notifications` escucha eventos de `partidos` y `padron`.
- Nadie depende de `results` ni de `notifications`. `shared` no depende de ningún módulo.

`shared` contiene errores, seguridad y trazabilidad. `configuration` reúne propiedades validadas y el reloj de Guatemala. Flyway crea siete esquemas en V1. El adaptador de RENAP no necesita esquema propio. Consulta [AGENTS.md](AGENTS.md) antes de añadir un caso de uso.
