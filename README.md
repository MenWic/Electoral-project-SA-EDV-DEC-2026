# Sistema electoral

Backend en Java 25 y Spring Boot que simula un proceso electoral en Guatemala. El monolito modular del Proyecto 1 evoluciona a servicios en el Proyecto 2, detrás de una única entrada.

| Carpeta | Qué es | Puerto local |
| --- | --- | --- |
| `gateway` | Única entrada de los clientes: valida el token y enruta por nombre lógico | 8080 |
| `electoral-api` | Monolito modular con el resto de la lógica de negocio | 8081 |
| `enrollment-service` | Padrón y empadronamiento, orquestado como SAGA con el cupo de `electoral-api` | 8083 |
| `notifications-service` | Recibe eventos, envía los correos con reintentos y guarda su registro | 8082 |
| `discovery-server` | Eureka: registro y descubrimiento de servicios | 8761 |

Cada carpeta se construye sola, con su Maven Wrapper y su Dockerfile.

Arquitectura, decisiones y recorrido técnico en el [manual técnico](docs/manual-tecnico.md).

## Requisitos

| Para | Necesitas |
| --- | --- |
| Arrancar desde la imagen publicada | Docker con Compose v2 |
| Desarrollar y ejecutar las pruebas | Además, Java 25 (Maven Wrapper incluido) |
| Recorrer la colección de Postman | Postman, o Node con npx para `scripts/postman.sh` |

Las credenciales de RENAP van solo en `.env` (ignorado por Git) o en variables de entorno.

## 1. Configurar

```sh
cp .env.example .env
cp s3.example.json s3.json
```

En `.env` completa `RENAP_CLIENT_ID` y `RENAP_CLIENT_SECRET`, usa un `JWT_SECRET` y un `SERVICE_JWT_SECRET` distintos, de al menos 32 bytes cada uno, y mantén las claves S3 iguales a las de `s3.json`. `DOCKERHUB_USER` ya trae `menwic`, el propietario de la imagen publicada.

## 2. Arrancar la versión 1 desde Docker Hub

`compose.demo.yaml` levanta la entrega del Proyecto 1, el monolito sin Gateway. La imagen `menwic/electoral-api:1.0.0` es multiplataforma (amd64 y arm64): Docker descarga la variante del equipo. Si ya corre el entorno de desarrollo, detenlo antes con `docker compose stop` para liberar los puertos.

```sh
docker compose -p electoral-demo -f compose.demo.yaml up -d --wait
curl http://127.0.0.1:8080/actuator/health/readiness
```

| Servicio | Dirección |
| --- | --- |
| Swagger UI | http://127.0.0.1:8080/swagger-ui.html |
| Mailpit (correos) | http://127.0.0.1:8025 |
| SeaweedFS Filer (archivos) | http://127.0.0.1:8888 |

Para detenerla conservando los datos: `docker compose -p electoral-demo -f compose.demo.yaml down`. Con `down -v` se borran también los volúmenes.

## 3. Recorrer la demostración

1. **Elección ya publicada.** El perfil `demo` carga `GT-2026-DEMO` con los datos mínimos del enunciado: 6 centros con 12 mesas en tres municipios, 6 partidos en todos los estados de revisión, 12 candidaturas, 50 empadronados y 30 votos. Consulta la [participación](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/participation) y los [resultados](http://127.0.0.1:8080/api/v1/elections/GT-2026-DEMO/results), y repite esta última con `Accept: application/pdf`. Los ciudadanos sembrados inician sesión con `Demo-2026` (por ejemplo, el CUI `8800000010101`). Detalle en [renap-datos-demo.md](docs/renap-datos-demo.md#semilla-del-perfil-demo).
2. **Elección nueva de punta a punta.** Con el sistema completo de la sección 4 (la colección de la versión 1 está en la etiqueta `v1.0.0`), sigue las [instrucciones de Postman](postman/README.md) o ejecuta `scripts/postman.sh`. Las carpetas van en orden: 00 Salud, 01 Cuentas, 02 Elección y centros, 03 Partidos, 04 Candidaturas, 05 Programación y padrón, 06 Jornada y voto, 07 Cierre y resultados, 08 Notificaciones y eventos y 09 Seguridad de cada servicio. Desde la creación hasta el cierre pasan cuatro intervalos de `phaseMinutes`, unos 8 minutos con el valor 2.
3. **SAGA del empadronamiento.** En `05 Programación y padrón`, un ciudadano reservado para la demostración falla después de reservar su lugar: la respuesta es 503, su solicitud queda `COMPENSADA` y el lugar vuelve a estar disponible. Para ver el Circuit Breaker, detén el monolito con `docker compose stop electoral-api`, repite un empadronamiento cuatro veces y sigue `scripts/logs.sh enrollment-service`: el circuito pasa a `OPEN`, y al levantar el servicio, a `HALF_OPEN` y `CLOSED`.
4. **Fallos de RENAP.** Cambia el CUI de un registro por `9999999990001` (503 inmediato), `9999999990002` (500 inmediato) o `9999999990003` (503 tras 30 segundos). La API responde 503 en Problem Details y no registra nada.

## 4. Desarrollo local

```sh
docker compose up -d --build --wait   # todo construido desde el código: scripts/up.sh
scripts/run.sh                        # o bien: la API con Maven y lo que necesita en Docker
scripts/run.sh notifications-service  # y los demás servicios con Maven, cada uno en otra terminal
scripts/run.sh enrollment-service
scripts/run.sh gateway
```

| Dirección | Qué es |
| --- | --- |
| http://127.0.0.1:8080/api/v1/... | API, a través del Gateway |
| http://127.0.0.1:8761 | Panel de Eureka con las instancias registradas |
| http://127.0.0.1:8081/swagger-ui.html | Swagger de `electoral-api`, directo: el Gateway solo publica `/api/**` |
| http://127.0.0.1:8082/swagger-ui.html | Swagger de `notifications-service` |
| http://127.0.0.1:8083/swagger-ui.html | Swagger de `enrollment-service` |
| http://127.0.0.1:15672 | Consola de RabbitMQ, con `RABBIT_USER` y `RABBIT_PASSWORD` |
| http://127.0.0.1:8025 | Mailpit: los correos recibidos |

Entre las dos formas de arrancar, ejecuta antes `scripts/down.sh`: usan los mismos puertos. PostgreSQL tiene una base por servicio, cada una con su usuario; el contenedor `databases` las crea y termina. `docker compose down` detiene el entorno y conserva los volúmenes.

## 5. Pruebas

```sh
scripts/test.sh                   # ./mvnw verify en cada servicio; con un nombre, solo ese
```

Necesita Docker encendido: Testcontainers levanta su propio PostgreSQL 17 y su RabbitMQ. Las pruebas usan valores ficticios y no necesitan credenciales de RENAP. `verify` ejecuta las pruebas unitarias, de API, de integración y de arquitectura (ArchUnit), y en los servicios de negocio falla si la cobertura de dominio y casos de uso baja del 50 %. El reporte queda en `electoral-api/target/site/jacoco/index.html`; la copia de la entrega está en [docs/cobertura](docs/cobertura/index.html).

## 6. Publicar las imágenes

Solo el propietario de la cuenta de Docker Hub, desde la raíz del repositorio:

```sh
DOCKERHUB_USER=$(sed -n 's/^DOCKERHUB_USER=//p' .env)
docker login
for service in discovery-server gateway electoral-api enrollment-service notifications-service; do
  docker buildx build --platform linux/amd64,linux/arm64 -t "$DOCKERHUB_USER/$service:2.0.0" --push "$service"
done
```

## Scripts

Comandos cortos en `scripts/`, se ejecutan desde la raíz. Los que generan salida la guardan también en `logs/` (ignorada por Git), un archivo por ejecución.

| Comando | Qué hace |
| --- | --- |
| `scripts/test.sh` | `./mvnw verify` en cada servicio; `scripts/test.sh gateway` solo ese y `scripts/test.sh electoral-api PartidosIntegrationTests` solo esa clase |
| `scripts/run.sh` | la API con Maven y lo que necesita en Docker; `scripts/run.sh electoral-api demo` usa el perfil demo y con otro nombre levanta ese servicio |
| `scripts/up.sh` | todo en Docker, construyendo las imágenes |
| `scripts/logs.sh` | sigue los logs de los servicios en Docker; acepta nombres (`scripts/logs.sh gateway`) |
| `scripts/down.sh` | quita los contenedores y conserva los datos |
| `scripts/migrate.sh` | aplica las migraciones de `electoral-api` sin arrancarla; `scripts/migrate.sh info` muestra su estado |
| `scripts/seed.sh` | aplica también los datos de `db/demo` (lo mismo que el perfil demo al arrancar) |
| `scripts/mail.sh` | envía un correo de prueba a Mailpit por SMTP |
| `scripts/postman.sh` | corre la colección de Postman con Newman; acepta nombres de carpeta |
| `scripts/diagramas.sh` | genera los SVG de `docs/diagramas`: diagramas Mermaid y tarjetas de `tarjetas.json` (necesita Python 3); acepta nombres de figura |

## Evidencia

La evidencia de funcionamiento es la colección de Postman en `postman/`: carpetas por flujo del enunciado, en orden, con casos negativos y un entorno local sin secretos. Herramienta, orden de ejecución y datos en [postman/README.md](postman/README.md). Las peticiones de `http/` (cliente HTTP de IntelliJ) se conservan como apoyo y sus archivos de prueba (`http/files`) los usa también Postman. Las capturas de cada flujo, de los correos, de los archivos y del registro de notificaciones están en [docs/evidencia](docs/evidencia/README.md).

## Documentación

- `docs/enunciados/`: lo que pide el curso en cada etapa ([Proyecto 1](docs/enunciados/enunciado-1.pdf)). La etiqueta `v1.0.0` conserva el código y la documentación de esa entrega.
- `AGENTS.md`: reglas de desarrollo; `docs/guias/`: criterios, plantillas y checklist.
- `docs/manual-tecnico.md`: índice del manual técnico, con sus cinco partes en `docs/manual/` (problema, decisiones enfrentadas, blueprint del código, recorrido de la demo, RENAP, consistencia y privacidad del voto).
- `docs/adr/`: decisiones de arquitectura; de la 0009 a la 0014, las de la separación en servicios ([índice](docs/adr/README.md)).
- Swagger UI en http://127.0.0.1:8081/swagger-ui.html con ejemplos por operación; use **Authorize** con el `accessToken` del login.
- Estado: `notifications-service` y `enrollment-service` ya están extraídos; `voting` y `results` siguen en el monolito.

## Estructura del monolito

Paquete raíz `gt.edu.cunoc.electoral`. Las dependencias entre módulos pasan por `core.moduleapi`.

- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`.
- `elections` (elección, calendario, transiciones, publicación, centros, mesas y su ocupación) ← `partidos`, `voting`, `results`.
- `partidos` (partidos, candidaturas, revisión, archivos) ← `voting`; implementa la SPI `ICandidacyFacts` de `elections`.
- `voting` (copia de los empadronados sin CUI, participación, papeleta, escrutinio en conteos) ← `results`.
- `identity` (cuentas, login, JWT). Nadie depende de `identity` ni de `results`. `shared` no depende de ningún módulo.

`shared` contiene errores, seguridad, trazabilidad y el Outbox, que guarda los eventos de `elections`, `partidos` e `identity` en el esquema `messaging` y los envía a RabbitMQ. `configuration` reúne propiedades validadas y el reloj de Guatemala. Flyway mantiene un esquema por módulo. El adaptador de RENAP no necesita esquema propio. Consulta [AGENTS.md](AGENTS.md) antes de añadir un caso de uso.
