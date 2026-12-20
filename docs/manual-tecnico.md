# Manual técnico · Sistema Electoral (Proyecto 1)

> Software Avanzado · Proyecto 1 · Backend de un sistema electoral simulado.
> Versión de entrega 1.0.0 (21-dic-2026). Describe el código de la rama `main`; los diagramas viven en `docs/diagramas/` y sus fuentes Mermaid en `docs/diagramas/src/` (SVG generados con `scripts/diagramas.sh`). Los diagramas nombran las clases y paquetes reales para que cada caja se pueda buscar en el IDE.

## Contenido
1. [Resumen y alcance](#1-resumen-y-alcance)
2. [Características de arquitectura y estilo elegido](#2-características-de-arquitectura-y-estilo-elegido)
3. [Diagrama de arquitectura](#3-diagrama-de-arquitectura)
4. [C4 de contexto y de contenedores](#4-c4-de-contexto-y-de-contenedores)
5. [Módulos, contratos y comunicación](#5-módulos-contratos-y-comunicación)
6. [Ciclo de vida: elección y solicitudes](#6-ciclo-de-vida-elección-y-solicitudes)
7. [Diagrama de tablas (modelo físico)](#7-diagrama-de-tablas-modelo-físico)
8. [Estrategia de integración con RENAP](#8-estrategia-de-integración-con-renap)
9. [Modelo de consistencia y privacidad del voto](#9-modelo-de-consistencia-y-privacidad-del-voto)
10. [Seguridad](#10-seguridad)
11. [Correo y almacenamiento de archivos](#11-correo-y-almacenamiento-de-archivos)
12. [Operación: configuración, contenedores y observabilidad](#12-operación-configuración-contenedores-y-observabilidad)
13. [Pruebas y verificación de la arquitectura](#13-pruebas-y-verificación-de-la-arquitectura)
14. [Decisiones de arquitectura (ADR)](#14-decisiones-de-arquitectura-adr)
15. [Evolución hacia el Proyecto 2](#15-evolución-hacia-el-proyecto-2)
16. [Evidencia de funcionamiento](#16-evidencia-de-funcionamiento)

---

## 1. Resumen y alcance
API REST que cubre el ciclo de una elección: configuración (calendario, centros y mesas), inscripción y revisión de partidos y candidaturas, empadronamiento con asignación de mesa, votación secreta, escrutinio y publicación de resultados. Valida a las personas contra el simulador de RENAP, notifica por correo y guarda logos y documentos en un almacenamiento compatible con S3.

**Stack:** Java 25 · Spring Boot 4.2 · PostgreSQL 17 · Flyway · Spring Security (JWT) · springdoc OpenAPI · Testcontainers · ArchUnit · JaCoCo · Docker / Compose.

**Actores:** administrador electoral, revisor electoral, ciudadano (que es representante cuando registra un partido) y público anónimo. *Representante* no es un rol: es una relación con un partido, por eso la autorización se resuelve en dos niveles (rol en la ruta y dueño del recurso en el caso de uso).

## 2. Características de arquitectura y estilo elegido
El enunciado revela cinco características que **cambian decisiones estructurales**. Las demás (escalabilidad, rendimiento, alta disponibilidad) no aparecen y se descartan a propósito: no hay caché distribuida, broker ni reintentos automáticos.

| # | Característica | Evidencia en el enunciado | Qué decide |
|---|---|---|---|
| C1 | Integridad bajo concurrencia | "no se excede la capacidad ni con solicitudes concurrentes"; una papeleta por ciudadano "aun con solicitudes simultáneas" | Dueño único del cupo, UPDATE condicional, restricciones en BD, transacciones cortas |
| C2 | Confidencialidad del voto | "ninguna tabla, evento, log, reporte ni correo puede relacionar ciudadano y selecciones" | Papeleta encapsulada en `voting`, contrato de solo agregados, UUID sin hora |
| C3 | Autorización por rol y por recurso | roles, "solo los propios", 401/403 | Rol en rutas y dueño del recurso en el caso de uso |
| C4 | Resiliencia ante servicios externos | RENAP "con fallos y demoras"; "un fallo de correo no revierte el trámite" | Un solo módulo dueño de RENAP, timeouts, correo después del commit |
| C5 | Modularidad y evolutividad | monolito modular, API pública de módulos, sin ciclos; el Proyecto 2 pasa a servicios | Contratos `moduleapi`, esquema por módulo, ArchUnit |

**Estilo: monolito modular** con *Vertical Slice Architecture* y REPR (un endpoint por caso de uso). Un solo despliegue y una sola base de datos dan consistencia transaccional simple (C1) sin el costo operativo de servicios distribuidos; los límites estrictos entre módulos (C5) preparan la separación del Proyecto 2. Detalle en [ADR-0001](adr/0001-limites-de-modulos.md).

## 3. Diagrama de arquitectura
Ocho módulos por capacidad de negocio. La flecha indica "usa el contrato `moduleapi` de". El grafo es acíclico y lo verifica ArchUnit.

![Módulos y dependencias](diagramas/03-modulos.svg)

- `civilregistry` es la capa anticorrupción frente a RENAP: nadie más habla con RENAP.
- `elections` es el proveedor más consultado (fase y reloj), por eso su contrato es pequeño y estable.
- El posible ciclo `elections ↔ partidos` se rompe invirtiendo la dependencia: `elections` define la SPI `ICandidacyFacts` y `partidos` la implementa.
- `results` y `notifications` son hojas: nadie depende de ellas.
- Entre corchetes, la clase que implementa cada contrato dentro del módulo dueño: es el destino de Cmd+clic desde la interfaz.

Estructura de cada módulo (slice por caso de uso):

```text
<modulo>/
├── core/moduleapi/          contrato público para otros módulos (interfaces I<X>, records, enums, eventos)
├── core/port/out/           lo que el módulo necesita de afuera
├── core/event/              <Modulo>Listener: reacciones a eventos de otros módulos (solo si reacciona)
├── domain/                  Java puro: agregados, value objects, reglas
├── usecases/<caso>/http/    <Caso>Endpoint (Request, Response y WebMapper como tipos internos)
├── usecases/<caso>/core/    Command/Query, UseCase, Result
└── infrastructure/          persistence (JPA/JdbcClient), renap, email, storage, pdf
```

Recorrido de un caso de uso en el código, con el empadronamiento como ejemplo: el Endpoint solo traduce HTTP, el UseCase se lee de arriba abajo y desde él se llega al dominio, a los puertos y a los contratos de otros módulos.

![Anatomía de un slice](diagramas/10-anatomia-de-un-slice.svg)

## 4. C4 de contexto y de contenedores
**Nivel 1 · Contexto**

![C4 contexto](diagramas/01-contexto.svg)

**Nivel 2 · Contenedores**

![C4 contenedores](diagramas/02-contenedores.svg)

## 5. Módulos, contratos y comunicación
| Módulo | Responsabilidad | Expone (`moduleapi`) | Usado por |
|---|---|---|---|
| `elections` | Elección, calendario, fases, centros y mesas, publicación | `IElectionGuard`, `IElectionLookup`, `IVotingStructureLookup`; eventos `ElectionProgrammed`, `ElectionClosed`; SPI `ICandidacyFacts` | partidos, padron, voting, results |
| `partidos` | Partidos, candidaturas, revisión, archivos | `ICandidacyLookup`; eventos `PartyReviewed`, `CandidacyReviewed` | voting, notifications |
| `padron` | Empadronamiento y asignación de mesa | `IEnrollmentLookup`, `IEnrollmentStats`; evento `CitizenEnrolled` | voting, results, notifications |
| `voting` | Participación, papeleta, conteos | `IBallotTally` (solo agregados) | results |
| `results` | Escrutinio, participación, reportes PDF | — | — |
| `identity` | Cuentas, login, JWT | `IAccountLookup` | notifications |
| `civilregistry` | Capa anticorrupción a RENAP | `ICitizenRegistry`, `ITerritoryCatalog` | identity, elections, partidos, padron |
| `notifications` | Correo y registro de notificaciones | — | — |

**Regla de comunicación** ([ADR-0002](adr/0002-comunicacion-entre-modulos.md)):
- Para **decidir ahora** con datos de otro módulo: llamada en proceso a su `moduleapi`.
- Para **consecuencias de una transición** y **efectos secundarios**: evento publicado por el dueño y atendido **después del commit** (`AFTER_COMMIT` + `REQUIRES_NEW`) por el `<Modulo>Listener` del módulo que reacciona. Cada reacción es idempotente y tiene una red de seguridad: si se perdió, el módulo la completa la primera vez que la necesita. Así cada transacción toca un solo módulo.
- Los correos (`NotificationsListener`) además son `@Async`: corren en otro hilo y no retienen la conexión del trámite que los originó. Sin esto, 50 empadronamientos concurrentes agotaban el pool de conexiones.

![Eventos entre módulos](diagramas/03b-eventos.svg)

![Programar y cerrar](diagramas/08-secuencia-programar-cerrar.svg)

## 6. Ciclo de vida: elección y solicitudes
**Elección.** La fase y el reloj se evalúan en un solo lugar (`IElectionGuard`). Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. La publicación es un dato derivado del estado, no una segunda máquina de estados.

![Estados de la elección](diagramas/04-estados-eleccion.svg)

**Partidos y candidaturas.** Comparten el mismo proceso de revisión (`ReviewProcess`, por composición). Cada transición queda en el historial con estado anterior, nuevo, motivo, fecha y usuario.

![Estados de la solicitud](diagramas/05-estados-solicitud.svg)

## 7. Diagrama de tablas (modelo físico)
Construido a partir de las migraciones `V1` a `V8` (`src/main/resources/db/migration`), que son la única fuente del esquema: Hibernate solo valida (`ddl-auto=validate`).

![Modelo físico](diagramas/09-modelo-fisico.svg)

**Cómo leerlo.** Cada color es un esquema y cada esquema pertenece a un solo módulo. La línea continua es una clave foránea real dentro del esquema. La punteada es una **referencia lógica entre esquemas**: solo viaja el id, sin FK ni JOIN ([ADR-0005](adr/0005-datos-esquemas-e-identificadores.md)). Todas las tablas que llevan `election_id` apuntan de la misma forma lógica a `elections.elections`; esas líneas se omiten para que el diagrama se pueda leer.

**Copias congeladas.** `padron.table_seats` y `voting.ballot_options` copian mesas y candidaturas aprobadas al programar la elección. Así cada módulo protege sus invariantes (cupo, papeleta) con datos propios y en su propia transacción, y en el Proyecto 2 no necesitará consultar a otro servicio para decidir.

**Restricciones que protegen reglas del enunciado**

| Regla | Restricción |
|---|---|
| Una cuenta por CUI; ciudadano con CUI y correo, personal con usuario | `uk_accounts_cui`, `uk_accounts_username`, `ck_accounts_identifier` |
| Calendario ordenado: partidos < candidaturas < empadronamiento ≤ inicio < cierre | `ck_elections_calendar_order` |
| Una sola elección no publicada a la vez | índice único parcial `uk_elections_single_live` |
| Centro en un municipio de su departamento; códigos únicos; capacidad positiva | `ck_voting_centers_territory`, `uk_voting_centers_code`, `uk_voting_tables_code`, `ck_voting_tables_capacity` |
| Nombre, siglas y representante únicos por elección; el rechazo los libera | índices únicos parciales `uk_parties_name`, `uk_parties_acronym`, `uk_parties_representative` (`WHERE status <> 'RECHAZADO'`) |
| Una candidatura activa por ciudadano; una presidencial por partido; una alcaldía por partido y municipio | `uk_candidacies_citizen`, `uk_candidacies_presidential`, `uk_candidacies_mayor` |
| La candidatura es de un partido de la misma elección; alcaldía con municipio y presidencia sin él | `fk_candidacies_party (party_id, election_id)`, `ck_candidacies_municipality` |
| Observar o rechazar exige motivo | `ck_review_records_reason` |
| Tipo y tamaño de archivo (imagen ≤ 2 MB, PDF ≤ 5 MB) | `ck_stored_files_type_size` |
| La ocupación nunca excede la capacidad | `ck_table_seats_capacity` (`occupied <= capacity`) |
| Un empadronamiento por ciudadano y elección | `uk_enrollments_citizen` |
| Una papeleta por ciudadano y elección | `pk_participations (election_id, citizen_account_id)` |
| Una selección por cargo; nulo es voto en blanco | `pk_ballot_selections (ballot_id, position)`, `fk_ballot_selections_option` |
| Una fila de escrutinio por municipio, cargo y opción (el blanco incluido) | `uk_tally_rows_scope ... UNIQUE NULLS NOT DISTINCT` |
| Estado de notificación PENDIENTE, ENVIADA o FALLIDA | `ck_notifications_status` |

**Lo que la tabla no guarda, a propósito.** `voting.participations` y `voting.cast_ballots` no tienen columna en común, ni hora, ni id secuencial (sección 9.3). `notifications.notifications` no guarda el cuerpo del correo. Las tablas de `partidos` guardan la clave del objeto en S3, nunca los bytes.

## 8. Estrategia de integración con RENAP
| Tema | Decisión |
|---|---|
| **Estrategia** | Consulta **bajo demanda** por CUI en el momento del trámite. El resultado se guarda solo donde una regla lo necesita (empadronamiento: municipio y habilitación; candidatura: nombre y fecha de nacimiento). Cada catálogo territorial se carga al primer uso y vence en 24 horas. Si falla la renovación, se usa la última copia disponible y se registra una advertencia. Se descartan migración y sincronización: duplicarían datos personales y gastarían cuota sin necesidad |
| **Duplicados** | Una cuenta por CUI, un empadronamiento por elección, una candidatura activa por ciudadano, todo con restricciones con nombre en BD. No hay copia del registro que pueda duplicarse |
| **Vigencia** | Cuenta: al crearla. Candidatura: al registrar y al reenviar. Empadronamiento: al empadronarse; esa fotografía vale para toda la elección |
| **Errores de conexión** | Timeout de conexión 2 s y de lectura configurable (5 s por defecto). 403, 429, 500, 503 y errores de red o timeout → **503 Problem Details**. Un 403 requiere revisar el scope. CUI inexistente → 422. Token vencido → se pide uno nuevo una vez. Sin reintentos automáticos y **nunca dentro de una transacción**: RENAP se consulta antes de abrirla, así no queda ninguna operación incompleta |
| **Datos personales** | Se guarda lo mínimo. El CUI va en el cuerpo de la consulta (`QUERY`), no en la URL, y no se registra en logs. Credenciales solo por variables de entorno |
| **Aislamiento** | Solo `civilregistry` conoce RENAP (capa anticorrupción): traduce su modelo al nuestro, mantiene el token OAuth 2.0 en caché y traduce a 503 el rechazo por cuota del proveedor |

Detalle en [ADR-0006](adr/0006-estrategia-renap.md).

## 9. Modelo de consistencia y privacidad del voto
### 9.1 Una sola papeleta por ciudadano
- La participación tiene **clave primaria `(election_id, citizen_account_id)`**: un segundo voto choca con la base de datos aunque lleguen 10 a la vez.
- Participación y papeleta se insertan en **la misma transacción**: o existen las dos o ninguna.
- El voto toma un bloqueo compartido sobre la fila de la elección (`FOR SHARE`) y el cierre uno exclusivo (`FOR UPDATE`): el cierre espera a los votos en curso y el escrutinio cuenta exactamente los votos confirmados.

![Secuencia del voto](diagramas/07-secuencia-voto.svg)

### 9.2 Cupo de mesa sin sobrepasar la capacidad
`UPDATE ... SET occupied = occupied + 1 WHERE id = ? AND occupied < capacity` sobre las mesas candidatas del municipio (más lugares libres primero). Si devuelve 0 filas se prueba la siguiente; si ninguna tiene lugar, 422 "sin cupo". La base de datos serializa cada fila, así que 50 solicitudes sobre 10 lugares dejan exactamente 10 empadronados. Se descartó `SKIP LOCKED` porque con una sola mesa podía responder "sin cupo" quedando lugares.

![Secuencia del empadronamiento](diagramas/06-secuencia-empadronamiento.svg)

### 9.3 Cómo se evita relacionar ciudadano y selecciones
| Vector de correlación | Medida |
|---|---|
| Columna o FK entre participación y papeleta | No existe. La papeleta solo tiene id, elección, municipio y selecciones |
| Hora | Ninguna de las dos tablas guarda marca de tiempo |
| Secuencia del id | Papeleta con UUID v4 (aleatorio). Nunca UUID v7 ni secuencias |
| Orden físico e id de transacción (`xmin`) | Al cerrar la elección, las papeletas se reescriben en orden aleatorio |
| Eventos y correos | Votar no publica eventos ni envía correos |
| Logs | Ni el filtro HTTP ni `voting` registran usuario, cuerpo, id de papeleta o selecciones |
| Respuesta HTTP | El voto responde 201 sin id de papeleta |
| Reportes | Solo agregados por municipio o superior; `IBallotTally` nunca devuelve papeletas |

**Riesgo residual (documentado):** mientras la elección está abierta, alguien con credenciales de la base podría intentar unir filas por el id de transacción. Es inherente a la atomicidad que exige el enunciado y desaparece al cerrar.

Detalle en [ADR-0003](adr/0003-consistencia-y-concurrencia.md) y [ADR-0004](adr/0004-privacidad-del-voto.md).

### 9.4 Partidos y candidaturas bajo concurrencia
- El plazo se valida antes de consultar RENAP o subir archivos, y la transacción lo vuelve a comprobar con la elección bajo `FOR SHARE`: un registro que empezó a tiempo no se confirma si en medio venció el plazo o cambió la fase.
- Los cambios de estructura (quitar o mover un centro) toman `FOR UPDATE` antes de contar centros y alcaldías activas, así no queda un municipio con alcaldía aprobada y sin centros.
- La unicidad (nombre, siglas, representante, candidatura por ciudadano y cargo) la decide la base con índices únicos parciales; el rechazo libera esos valores.
- El historial de revisión se inserta en la misma transacción que el cambio de estado. El revisor puede decidir fuera del plazo de inscripción mientras la elección siga en CONFIGURACION.

## 10. Seguridad
- **JWT HS256 sin estado.** El secreto (al menos 32 bytes) llega por `JWT_SECRET`; la aplicación no arranca sin él. Vigencia configurable (`JWT_TTL`, 60 min por defecto).
- **Cuentas.** El ciudadano se registra con CUI validado en RENAP y entra con su CUI. Administrador y revisores se crean al arrancar desde configuración externa (`ADMIN_USERNAME`, `ADMIN_PASSWORD` y `REVIEWERS` como pares `usuario:contraseña` separados por comas); al reiniciar solo se crean las que faltan. Los usuarios del personal no pueden tener 13 dígitos, para no confundirse con un CUI. Contraseñas con BCrypt (hasta 72 bytes UTF-8).
- **Autorización en dos niveles.** El rol de cada operación (`ADMIN`, `REVIEWER`, `CITIZEN`) se declara en su Endpoint con `@PreAuthorize`, y el dueño del recurso se comprueba en el caso de uso. El actor siempre sale del token, nunca del cuerpo.
- **401 y 403** con la misma estructura de Problem Details y `traceId`. Los listados anónimos solo muestran solicitudes APROBADAS y nunca CUI ni fecha de nacimiento.
- **Rutas públicas explícitas:** salud, documentación, login, registro y consultas públicas (partidos, candidaturas, participación y resultados publicados).
- **Secretos fuera de Git:** variables de entorno o `.env` (ignorado). `.env.example` solo trae valores ficticios.

## 11. Correo y almacenamiento de archivos
| Servicio | Elección | Alternativas descartadas | Cómo se cambia |
|---|---|---|---|
| Correo | SMTP con **Mailpit** en contenedor (UI para la evidencia) | Proveedor en la nube: cuenta, secretos y cuotas | Variables `MAIL_*` |
| Archivos | **SeaweedFS** con API S3 | MinIO Community (archivado a fines de 2025); AWS S3 o R2: cuenta y costo | Endpoint y credenciales `S3_*` |

Cada servicio está detrás de su puerto (`IEmailSender`, `IFileStorage`), así que cambiar de proveedor es cambiar un adaptador. Detalle en [ADR-0007](adr/0007-servicios-de-correo-y-archivos.md).

- **Correo.** Se envía después del commit y en otro hilo. Cada aviso queda en `notifications.notifications` con destinatario, trámite, estado (PENDIENTE, ENVIADA o FALLIDA), intentos y fecha; si el SMTP falla, queda FALLIDA y el trámite no se revierte. El administrador consulta el registro en `GET /api/v1/notifications`.
- **Archivos.** Se reciben por `multipart/form-data`, se valida el tipo real por su firma (PNG, JPEG, PDF) y el tamaño, la clave la genera el servidor y la descarga solo se hace por la ruta del recurso, con su autorización. Si la transacción falla se intenta borrar el objeto subido, y al reemplazar un archivo el anterior se borra después del commit. Nada se guarda en el disco del backend.

## 12. Operación: configuración, contenedores y observabilidad
- **Configuración externa** por variables de entorno; `.env.example` lista todas sin secretos. Perfiles: por defecto (desarrollo local con `.env`), `docker` (nombres de servicio de Compose) y `demo` (agrega la semilla `db/demo`).
- **Imagen.** `Dockerfile` en dos etapas: compila el JAR con Maven Wrapper y lo ejecuta en `eclipse-temurin:25-jre-alpine` con usuario sin privilegios y `HEALTHCHECK` sobre la disponibilidad. Publicada en Docker Hub como `menwic/electoral-api:1.0.0`.
- **Compose.** `compose.yaml` (desarrollo) y `compose.demo.yaml` (arranque desde la imagen publicada) levantan `api`, `postgres:17`, `mailpit` y `seaweedfs` en la red `electoral-net`, con volúmenes para la base y los archivos. Los puertos solo escuchan en `127.0.0.1`.
- **Base de datos.** Flyway aplica `V1`–`V8` al arrancar; Hibernate solo valida. Un esquema por módulo con el mismo usuario de base.
- **Observabilidad.** Logs de texto legible en stdout con `traceId` por petición, que también viaja en cada Problem Details. Actuator expone solo `health`, con `liveness` y `readiness`; la disponibilidad depende de la base y nunca de RENAP, para que una caída del proveedor no saque la API de servicio.
- **Demostración.** Pasos en el `README.md`: arranque desde la imagen, elección `GT-2026-DEMO` ya publicada y recorrido completo con la colección de Postman.

## 13. Pruebas y verificación de la arquitectura
`./mvnw verify` ejecuta 154 pruebas (unitarias, API e integración) y las reglas de ArchUnit y JaCoCo; falla si alguna no se cumple.

| Tipo | Herramientas | Qué cubre |
|---|---|---|
| Unitarias | JUnit 5, Mockito, AssertJ | Dominio y casos de uso sin Spring; cada prueba verifica un resultado o un efecto |
| API | `@WebMvcTest`, MockMvc | Validaciones, códigos HTTP, Problem Details, 401 y 403 |
| Integración | Testcontainers con `postgres:17` y Flyway | Flujos completos por módulo contra una base real |
| Arquitectura | ArchUnit | Capas hacia adentro, solo `moduleapi` entre módulos, sin ciclos, `shared` sin depender de módulos |

**Las tres pruebas de integración del enunciado**
- *Cupo concurrente:* `EnrollmentIntegrationTests.allocatesExactlyTheAvailableSeatsUnderConcurrentRequests`: 50 solicitudes sobre 10 lugares dejan exactamente 10 empadronados.
- *Papeleta única concurrente:* `VotingIntegrationTests.acceptsOneBallotWhenTheSameCitizenVotesTenTimesAtOnce`: 10 votos simultáneos del mismo ciudadano dejan 1 participación y 1 papeleta.
- *Restricción de integridad:* `PartidosIntegrationTests.protectsNamesAndReleasesRejectedParty`: la base rechaza nombre o siglas repetidos y los libera al rechazar; también `ElectionsIntegrationTests.databaseEnforcesUniqueElectionCode`.

Además se prueban las reacciones entre módulos (normal, repetida y perdida) y que ni la respuesta ni los logs del voto revelen quién votó.

**Cobertura (JaCoCo).** Medida sobre la lógica de negocio que define el enunciado: `domain` y `usecases/*/core`; se excluyen controladores, infraestructura, configuración y DTO. Resultado de la entrega: **90,6 % de líneas** (mínimo exigido 50 %). El reporte se genera en `target/site/jacoco/index.html`; la copia de la entrega está en [`docs/cobertura/index.html`](cobertura/index.html).

## 14. Decisiones de arquitectura (ADR)
| ADR | Decisión |
|---|---|
| [0001](adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos (**ADR de límites**) |
| [0002](adr/0002-comunicacion-entre-modulos.md) | Comunicación entre módulos: llamadas a `moduleapi` y eventos después del commit |
| [0003](adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia |
| [0004](adr/0004-privacidad-del-voto.md) | Privacidad del voto |
| [0005](adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores |
| [0006](adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP |
| [0007](adr/0007-servicios-de-correo-y-archivos.md) | Selección de servicios externos de correo y archivos (**ADR de servicios externos**) |

## 15. Evolución hacia el Proyecto 2
- Cada módulo ya tiene contrato, esquema y eventos propios: pasar a servicio es cambiar llamadas en proceso por HTTP o mensajería.
- Las consultas en vivo que hoy hace `voting` a `elections` y `padron` se reemplazarían por copias locales alimentadas por eventos.
- Las reacciones idempotentes `AFTER_COMMIT` se trasladan tal cual a un broker; para no perder eventos entre el commit y el envío haría falta un *outbox*.
- Votación, padrón y resultados tienen picos de demanda en momentos distintos: son los primeros candidatos a escalar por separado.

## 16. Evidencia de funcionamiento
| Evidencia | Dónde |
|---|---|
| Colección de peticiones por flujo, con casos negativos y entorno sin secretos | `postman/` (herramienta, orden y datos en [postman/README.md](../postman/README.md)) |
| Correos recibidos | Mailpit en http://127.0.0.1:8025 |
| Archivos en el almacenamiento | Filer de SeaweedFS en http://127.0.0.1:8888, carpeta `buckets/electoral` (o el bucket de `S3_BUCKET`) |
| Registro de notificaciones con su estado | `GET /api/v1/notifications` con la cuenta del administrador (carpeta 08 de la colección) |
| Fallos controlados de RENAP | CUI reservados en [renap-datos-demo.md](renap-datos-demo.md) |
| Cobertura | [`docs/cobertura/index.html`](cobertura/index.html) |

Las capturas de correos, archivos y registro de notificaciones se toman con la colección recién ejecutada contra RENAP real. El filer da acceso administrativo directo al contenido privado: por eso solo escucha en `127.0.0.1`, y en las capturas se ocultan las claves y se usan archivos ficticios.
