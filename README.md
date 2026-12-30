# Sistema electoral

![Java 25](https://img.shields.io/badge/Java-25-e76f00)
![Spring Boot 4.2](https://img.shields.io/badge/Spring_Boot-4.2-6db33f)
![PostgreSQL 17](https://img.shields.io/badge/PostgreSQL-17-4169e1)
![RabbitMQ](https://img.shields.io/badge/RabbitMQ-eventos-ff6600)
![Docker Compose](https://img.shields.io/badge/Docker-Compose-2496ed)
[![Licencia MIT](https://img.shields.io/badge/license-MIT-blue.svg)](LICENSE)

Backend que lleva una elección simulada de Guatemala de principio a fin: partidos y candidaturas, padrón, votación secreta, escrutinio y resultados. Es un monolito modular del que se separaron, como servicios, los tres procesos que tienen su propia carga o sus propios fallos: empadronar, votar y notificar.

## Versiones

| Versión | Qué es | Dónde verla |
| --- | --- | --- |
| **2.0.0**, la actual | El monolito modular y tres servicios separados: empadronamiento, votación y notificaciones, con Gateway, eventos y una SAGA | [Release](../../releases/tag/v2.0.0) · [requisitos](docs/enunciados/enunciado-2.pdf) · [qué cambió y qué se mantuvo](docs/manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-monolito-hoy) |
| **1.0.0** | El monolito modular: una sola aplicación con ocho módulos y una base de datos | [Release](../../releases/tag/v1.0.0) · [requisitos](docs/enunciados/enunciado-1.pdf) · [su manual](../../blob/v1.0.0/docs/manual-tecnico.md) |

Cada release abre su versión completa, con el código y la documentación de ese momento.

## Qué lo distingue

- **Se divide por cómo se usa, no por moda.** El pico de empadronamiento y el de votación llegan en fases distintas, y cada servicio atiende el suyo. Lo que cambia junto sigue junto. [Por qué esta división](docs/manual/1-problema-y-decisiones.md#d9--qué-se-separa-y-en-cuántos-servicios)
- **Un trámite repartido termina completo o no deja nada.** Una SAGA con compensación une dos bases sin una transacción común: con 120 ciudadanos a la vez para 40 lugares entran exactamente 40. [Cómo funciona](docs/manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón)
- **El secreto del voto es parte del diseño.** Quién votó y qué se votó se guardan sin vínculo ni hora, votar no deja eventos ni logs, y al cerrar las papeletas se reescriben en orden aleatorio. [El modelo y sus límites](docs/manual/3-sistema-en-funcionamiento.md#modelo-de-privacidad-del-voto)
- **Un fallo no arrastra a los demás.** Con `electoral-api` sin contestar se aceptaron 300 de 300 votos, y con RabbitMQ detenido ningún hecho confirmado se perdió. [Qué pasa si algo cae](docs/manual/1-problema-y-decisiones.md#46-qué-pasa-si-algo-cae)
- **Cada decisión dice qué cuesta y qué la haría cambiar.** Quince ADR con sus alternativas, y límites entre módulos que vigila una prueba. [Criterio propio](docs/manual/5-evolucion-y-decisiones.md#14-criterio-propio-lo-que-el-diseño-agrega) y [cómo sigue creciendo](docs/manual/5-evolucion-y-decisiones.md#15-cómo-sigue-creciendo)

Los números vienen de [mediciones con sus condiciones](docs/manual/4-operacion-y-evidencia.md#121-lo-que-se-midió).

## La arquitectura en una imagen

![Contenedores del sistema electoral](docs/diagramas/arquitectura/02-contenedores.svg)

| Carpeta | Qué es | Puerto local |
| --- | --- | --- |
| `gateway` | Única entrada de los clientes: valida el token y enruta por nombre lógico | 8080 |
| `electoral-api` | Monolito modular: cuentas, elecciones, centros y mesas, partidos y candidaturas | 8081 |
| `enrollment-service` | Padrón y empadronamiento, orquestado como SAGA con el cupo de `electoral-api` | 8083 |
| `voting-service` | Papeleta, voto, escrutinio, participación y resultados | 8084 |
| `notifications-service` | Recibe eventos, envía los correos con reintentos y guarda su registro | 8082 |
| `discovery-server` | Eureka: registro y descubrimiento de servicios | 8761 |

Cada carpeta se construye sola, con su Maven Wrapper y su Dockerfile.

## Encuentra lo que buscas

| Quieres | Ve a |
| --- | --- |
| Verlo funcionando | [Configurar](#1-configurar), [arrancar](#2-arrancar-desde-docker-hub) y [recorrer la demostración](#3-recorrer-la-demostración), sin compilar nada |
| Entender qué resuelve y cómo está dividido | [Parte I · El problema y las decisiones](docs/manual/1-problema-y-decisiones.md) y el [vocabulario](docs/manual-tecnico.md#vocabulario) |
| Seguir el flujo de ejecución de una elección | [Parte III · El sistema en funcionamiento](docs/manual/3-sistema-en-funcionamiento.md) |
| Leer el código | [Un caso de uso de punta a punta](docs/manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta), con `EnrollCitizenUseCase` abierto en el IDE: todos se organizan igual |
| Revisar los criterios de arquitectura | [Las decisiones enfrentadas](docs/manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas) y los [ADR](docs/adr/README.md) |
| Conocer la seguridad, la operación y la evidencia | [Parte IV · Operación y evidencia](docs/manual/4-operacion-y-evidencia.md) y las [capturas](docs/evidencia/README.md) |
| Saber de dónde viene y hacia dónde puede crecer | [Parte V · Evolución y decisiones](docs/manual/5-evolucion-y-decisiones.md) |
| Consumir la API o sus eventos | Swagger de cada servicio ([direcciones](#4-desarrollo-local)), los [contratos OpenAPI](docs/openapi) y el [catálogo de eventos](docs/manual/6-catalogo-de-eventos.md) |
| Cambiar algo | [`AGENTS.md`](AGENTS.md) para las reglas y la [guía](docs/guias/README.md) del tema que vas a tocar |

El [manual técnico](docs/manual-tecnico.md) reúne las seis partes, con un índice por pregunta y otro por requisito.

## Requisitos

| Para | Necesitas |
| --- | --- |
| Arrancar desde las imágenes publicadas | Docker con Compose v2 |
| Desarrollar y ejecutar las pruebas | Además, Java 25 (Maven Wrapper incluido) |
| Recorrer la colección de Postman | Postman, o Node con npx para `scripts/postman.sh` |

Las credenciales de RENAP van solo en `.env` (ignorado por Git) o en variables de entorno.

## 1. Configurar

```sh
cp .env.example .env
cp s3.example.json s3.json
```

En `.env` completa `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET`, usa un `JWT_SECRET` y un `SERVICE_JWT_SECRET` distintos, de al menos 32 bytes cada uno, y mantén las claves S3 iguales a las de `s3.json`. `DOCKERHUB_USER` ya trae `menwic`, el propietario de las imágenes publicadas.

## 2. Arrancar desde Docker Hub

`compose.demo.yaml` cambia los servicios propios de `compose.yaml` por sus imágenes publicadas, versión `2.0.0`, para amd64 y arm64. No hay que compilar nada ni tener Java.

```sh
docker compose -f compose.yaml -f compose.demo.yaml up -d --wait
curl http://127.0.0.1:8080/actuator/health/readiness
```

Termina cuando todos los servicios están sanos. Durante los primeros segundos el Gateway puede responder 503: Eureka todavía no le entregó la lista de instancias. Para detener el sistema conservando los datos, `docker compose down`; con `down -v` se borran también los volúmenes. Las direcciones están en la [sección 4](#4-desarrollo-local).

> [!NOTE]
> **Si ya tenías una base de la versión 1.0.0**, no se puede reutilizar: ahora hay una base por servicio. Agrega `POSTGRES_PASSWORD` a tu `.env`, ejecuta `docker compose down -v`, que borra los datos locales, y vuelve a levantar.

## 3. Recorrer la demostración

1. **Elección ya publicada.** El perfil `demo` carga `GT-2026-DEMO` con datos de todo el recorrido: 6 centros con 12 mesas en tres municipios, 6 partidos en todos los estados de revisión, 12 candidaturas, 50 empadronados, 30 votos, 52 solicitudes de empadronamiento y 67 notificaciones. Consulta la [participación](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/participation) y los [resultados](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/results), y repite esta última con `Accept: application/pdf`. Los ciudadanos sembrados inician sesión con `Demo-2026` (por ejemplo, el CUI `8800000010101`). Detalle en [renap-datos-demo.md](docs/renap-datos-demo.md#semilla-del-perfil-demo).
2. **Elección nueva de punta a punta.** Sigue las [instrucciones de Postman](postman/README.md) o ejecuta `scripts/postman.sh`. Las carpetas van en orden: 00 Salud, 01 Cuentas, 02 Elección y centros, 03 Partidos, 04 Candidaturas, 05 Programación y padrón, 05b Circuito abierto, 06 Jornada y voto, 07 Cierre y resultados, 08 Notificaciones y eventos y 09 Seguridad de cada servicio. Las esperas son parte de la colección: con `scripts/postman.sh` todo termina en unos 8 minutos.
3. **SAGA del empadronamiento.** En `05 Programación y padrón`, un ciudadano reservado para la demostración falla después de reservar su lugar: la respuesta es 503, su solicitud queda `COMPENSADA` y el lugar vuelve a estar disponible.
4. **Circuit Breaker.** La carpeta `05b Circuito abierto` se recorre con `electoral-api` detenido y otra vez levantado, mientras la elección está PROGRAMADA ([pasos](postman/README.md#circuito-abierto)). En `scripts/logs.sh enrollment-service` se ven los cambios: `OPEN`, y al volver el servicio, `HALF_OPEN` y `CLOSED`.
5. **Fallos de RENAP.** Cambia el CUI de un registro por `9999999990001` (503 inmediato), `9999999990002` (500 inmediato) o `9999999990003` (503 tras 30 segundos). La API responde 503 en Problem Details y no registra nada.

## 4. Desarrollo local

```sh
docker compose up -d --build --wait   # todo construido desde el código: scripts/up.sh
scripts/run.sh                        # o bien: la API con Maven y lo que necesita en Docker
scripts/run.sh notifications-service  # y los demás servicios con Maven, cada uno en otra terminal
scripts/run.sh enrollment-service
scripts/run.sh voting-service
scripts/run.sh gateway
```

| Dirección | Qué es |
| --- | --- |
| http://127.0.0.1:8080/api/v1/... | API, a través del Gateway |
| http://127.0.0.1:8761 | Panel de Eureka con las instancias registradas |
| http://127.0.0.1:8081/swagger-ui.html | Swagger de `electoral-api`, directo: el Gateway solo publica `/api/**` |
| http://127.0.0.1:8082/swagger-ui.html | Swagger de `notifications-service` |
| http://127.0.0.1:8083/swagger-ui.html | Swagger de `enrollment-service` |
| http://127.0.0.1:8084/swagger-ui.html | Swagger de `voting-service` |
| http://127.0.0.1:15672 | Consola de RabbitMQ, con `RABBIT_USER` y `RABBIT_PASSWORD` |
| http://127.0.0.1:8025 | Mailpit: los correos recibidos |

Entre las dos formas de arrancar, ejecuta antes `scripts/down.sh`: usan los mismos puertos. PostgreSQL tiene una base por servicio, cada una con un usuario que solo entra a la suya; el contenedor `databases` las crea con el administrador y termina. `docker compose down` detiene el entorno y conserva los volúmenes.

En Swagger, cada operación dice quién puede usarla, en qué fase, con ejemplos y los errores que puede devolver. Pulsa **Authorize** y pega el `accessToken` de `POST /api/v1/auth/login`, que está en el Swagger de `electoral-api`; el mismo token sirve en los cuatro. Los endpoints con la etiqueta `Interno` solo los usa otro servicio y el Gateway no los publica.

## 5. Pruebas

```sh
scripts/test.sh                   # ./mvnw verify en cada servicio; con un nombre, solo ese
```

Necesita Docker encendido: Testcontainers levanta su propio PostgreSQL 17 y su RabbitMQ. Las pruebas usan valores ficticios y no necesitan credenciales de RENAP. `verify` ejecuta las pruebas unitarias, de API, de integración y de arquitectura (ArchUnit), y en los servicios de negocio falla si la cobertura de dominio y casos de uso baja del 50 %. El reporte queda en `<servicio>/target/site/jacoco/index.html`; la copia de la versión publicada está en [docs/cobertura](docs/cobertura/README.md).

## 6. Publicar las imágenes

Solo el propietario de la cuenta de Docker Hub, desde la raíz del repositorio:

```sh
DOCKERHUB_USER=$(sed -n 's/^DOCKERHUB_USER=//p' .env)
docker login
for service in discovery-server gateway electoral-api enrollment-service voting-service notifications-service; do
  docker buildx build --platform linux/amd64,linux/arm64 -t "$DOCKERHUB_USER/$service:2.0.0" --push "$service"
done
```

## Scripts

Comandos cortos en `scripts/`, se ejecutan desde la raíz. Los que generan salida la guardan también en `logs/` (ignorada por Git), un archivo por ejecución.

| Comando | Qué hace |
| --- | --- |
| `scripts/test.sh` | `./mvnw verify` en cada servicio; `scripts/test.sh gateway` solo ese y `scripts/test.sh electoral-api PartidosIntegrationTests` solo esa clase |
| `scripts/run.sh` | la API con Maven y lo que necesita en Docker; con otro nombre levanta ese servicio. Siempre con los datos de demostración |
| `scripts/up.sh` | todo en Docker, construyendo las imágenes |
| `scripts/logs.sh` | sigue los logs de los servicios en Docker; acepta nombres (`scripts/logs.sh gateway`) |
| `scripts/down.sh` | quita los contenedores y conserva los datos |
| `scripts/migrate.sh` | aplica las migraciones de `electoral-api` sin arrancarla; `scripts/migrate.sh info` muestra su estado |
| `scripts/seed.sh` | aplica también los datos de `db/demo` (lo mismo que el perfil demo al arrancar) |
| `scripts/mail.sh` | envía un correo de prueba a Mailpit por SMTP |
| `scripts/postman.sh` | corre la colección de Postman con Newman; acepta nombres de carpeta |
| `scripts/openapi.sh` | exporta el contrato de cada servicio a `docs/openapi`, con el sistema arriba |
| `scripts/diagramas.sh` | genera los SVG de `docs/diagramas`: arquitectura, conceptos, diagramas Mermaid y tarjetas de `tarjetas.json` (necesita Python 3); acepta nombres de figura |

## Estructura del código

El paquete raíz es `gt.edu.cunoc.electoral` en todos los servicios, y cada módulo tiene las mismas carpetas ([plantilla](docs/manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta)). `enrollment-service` contiene `padron` y su propio `civilregistry`; `voting-service`, `voting`; y `notifications-service`, `notifications`. `electoral-api` es el monolito y reúne cuatro módulos, que se usan entre sí solo por `core.moduleapi`:

- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`.
- `elections` (elección, calendario, transiciones, centros, mesas y su ocupación) ← `partidos`.
- `partidos` (partidos, candidaturas, revisión, archivos); implementa la SPI `ICandidacyFacts` de `elections`.
- `identity` (cuentas, login, JWT). Nadie depende de `identity`. `shared` no depende de ningún módulo.

Cada servicio de negocio tiene su copia de `shared`: errores, seguridad, trazabilidad y mensajería. Los que publican eventos incluyen el Outbox, que los guarda junto con el cambio y después los envía a RabbitMQ. `configuration` reúne propiedades validadas y el reloj de Guatemala. Flyway mantiene un esquema por módulo. El adaptador de RENAP no necesita esquema propio. Consulta [AGENTS.md](AGENTS.md) antes de añadir un caso de uso.

## Licencia y autor

Diseñado y desarrollado por [MenWic](https://github.com/MenWic), a partir de los [requisitos](docs/enunciados) del curso Software Avanzado.

El código y la documentación se publican bajo la [licencia MIT](LICENSE). Quedan fuera, con sus propios términos, los documentos de requisitos (`docs/enunciados`), que pertenecen a sus autores; el Maven Wrapper (`mvnw`, `mvnw.cmd`), con licencia Apache 2.0; y los recursos de JaCoCo dentro de los reportes de `docs/cobertura`, con licencia EPL 2.0. Los logotipos de tecnologías en los diagramas son marcas de sus dueños.
