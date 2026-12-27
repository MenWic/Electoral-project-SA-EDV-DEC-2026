# Sistema electoral

Backend en Java 25 y Spring Boot que simula un proceso electoral en Guatemala. El monolito modular del Proyecto 1 evoluciona a servicios en el Proyecto 2, detrás de una única entrada.

| Carpeta | Qué es | Puerto local |
| --- | --- | --- |
| `gateway` | Única entrada de los clientes: valida el token y enruta por nombre lógico | 8080 |
| `electoral-api` | Monolito modular: cuentas, elecciones, centros y mesas, partidos y candidaturas | 8081 |
| `enrollment-service` | Padrón y empadronamiento, orquestado como SAGA con el cupo de `electoral-api` | 8083 |
| `voting-service` | Papeleta, voto, escrutinio, participación y resultados | 8084 |
| `notifications-service` | Recibe eventos, envía los correos con reintentos y guarda su registro | 8082 |
| `discovery-server` | Eureka: registro y descubrimiento de servicios | 8761 |

Cada carpeta se construye sola, con su Maven Wrapper y su Dockerfile.

## Si es tu primera vez aquí

| Quieres | Empieza por |
| --- | --- |
| Entender qué resuelve el sistema y por qué está dividido así | [Parte I del manual](docs/manual/1-problema-y-decisiones.md) y su [vocabulario](docs/manual-tecnico.md#vocabulario) |
| Verlo funcionando | Las secciones [1](#1-configurar), [2](#2-arrancar-desde-docker-hub) y [3](#3-recorrer-la-demostración) de este archivo |
| Leer el código | [Un caso de uso de punta a punta](docs/manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta), con `EnrollCitizenUseCase` abierto en el IDE: todos los casos de uso se organizan igual |
| Consumir la API | Swagger de cada servicio ([direcciones](#4-desarrollo-local)) o los [contratos](docs/openapi) |
| Cambiar algo | [`AGENTS.md`](AGENTS.md) para las reglas y la [guía](docs/guias/README.md) del tema que vas a tocar |

El resto de la arquitectura, las decisiones y la evidencia están en el [manual técnico](docs/manual-tecnico.md).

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

Una base creada con una versión anterior no sirve: cambió el administrador de PostgreSQL y las cuatro bases de la demostración comparten ids. Si el contenedor `databases` termina con error, agrega `POSTGRES_PASSWORD` a tu `.env`, ejecuta `docker compose down -v` (borra los datos locales) y vuelve a levantar.

La entrega del Proyecto 1, un solo servicio sin Gateway, se conserva en la etiqueta `v1.0.0`.

## 3. Recorrer la demostración

1. **Elección ya publicada.** El perfil `demo` carga `GT-2026-DEMO` con los datos mínimos del enunciado: 6 centros con 12 mesas en tres municipios, 6 partidos en todos los estados de revisión, 12 candidaturas, 50 empadronados, 30 votos, 52 solicitudes de empadronamiento y 67 notificaciones. Consulta la [participación](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/participation) y los [resultados](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/results), y repite esta última con `Accept: application/pdf`. Los ciudadanos sembrados inician sesión con `Demo-2026` (por ejemplo, el CUI `8800000010101`). Detalle en [renap-datos-demo.md](docs/renap-datos-demo.md#semilla-del-perfil-demo).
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

## 5. Pruebas

```sh
scripts/test.sh                   # ./mvnw verify en cada servicio; con un nombre, solo ese
```

Necesita Docker encendido: Testcontainers levanta su propio PostgreSQL 17 y su RabbitMQ. Las pruebas usan valores ficticios y no necesitan credenciales de RENAP. `verify` ejecuta las pruebas unitarias, de API, de integración y de arquitectura (ArchUnit), y en los servicios de negocio falla si la cobertura de dominio y casos de uso baja del 50 %. El reporte queda en `<servicio>/target/site/jacoco/index.html`; la copia de la entrega está en [docs/cobertura](docs/cobertura/README.md).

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

## Evidencia

La evidencia de funcionamiento es la colección de Postman en `postman/`: carpetas por flujo del enunciado, en orden, con casos negativos y un entorno local sin secretos. Herramienta, orden de ejecución y datos en [postman/README.md](postman/README.md). Las peticiones de `http/` (cliente HTTP de IntelliJ) se conservan como apoyo y sus archivos de prueba (`http/files`) los usa también Postman. Las capturas de Eureka, RabbitMQ, el circuito, los correos y el registro de notificaciones están en [docs/evidencia](docs/evidencia/README.md).

## Documentación

- `docs/enunciados/`: lo que pide el curso en cada etapa ([Proyecto 1](docs/enunciados/enunciado-1.pdf) y [Proyecto 2](docs/enunciados/enunciado-2.pdf)). La etiqueta `v1.0.0` conserva el código y la documentación de esa entrega.
- `AGENTS.md`: reglas de desarrollo; `docs/guias/`: criterios, plantillas y checklist.
- `docs/manual-tecnico.md`: índice del manual técnico, con sus seis partes en `docs/manual/` (decisiones enfrentadas, blueprint del código, recorrido de la demo con la SAGA y el circuito, privacidad del voto, seguridad, evidencia y catálogo de eventos).
- `docs/openapi/`: contrato OpenAPI de cada servicio. Los endpoints internos llevan la etiqueta `Interno` y la ruta `/internal/v1`: solo los usa otro servicio y el Gateway no los publica.
- `docs/adr/`: decisiones de arquitectura; las del Proyecto 2, de la 0009 en adelante, y las del Proyecto 1 de las que parte ([índice](docs/adr/README.md)).
- Swagger UI de cada servicio ([direcciones](#4-desarrollo-local)): cada operación dice quién puede usarla, en qué fase, con ejemplos y los errores que puede devolver. Pulsa **Authorize** y pega el `accessToken` de `POST /api/v1/auth/login`, que está en el Swagger de `electoral-api`; el mismo token sirve en los cuatro.

## Estructura del código

El paquete raíz es `gt.edu.cunoc.electoral` en todos los servicios, y cada módulo tiene las mismas carpetas ([plantilla](docs/manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta)). `enrollment-service` contiene `padron` y su propio `civilregistry`; `voting-service`, `voting`; y `notifications-service`, `notifications`. `electoral-api` es el monolito y reúne cuatro módulos, que se usan entre sí solo por `core.moduleapi`:

- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`.
- `elections` (elección, calendario, transiciones, centros, mesas y su ocupación) ← `partidos`.
- `partidos` (partidos, candidaturas, revisión, archivos); implementa la SPI `ICandidacyFacts` de `elections`.
- `identity` (cuentas, login, JWT). Nadie depende de `identity`. `shared` no depende de ningún módulo.

Cada servicio de negocio tiene su copia de `shared`: errores, seguridad, trazabilidad y mensajería. Los que publican eventos incluyen el Outbox, que los guarda junto con el cambio y después los envía a RabbitMQ. `configuration` reúne propiedades validadas y el reloj de Guatemala. Flyway mantiene un esquema por módulo. El adaptador de RENAP no necesita esquema propio. Consulta [AGENTS.md](AGENTS.md) antes de añadir un caso de uso.
