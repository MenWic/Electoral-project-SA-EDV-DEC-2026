# Manual técnico · Sistema Electoral (Proyecto 1)

> Software Avanzado · Proyecto 1 · versión de entrega 1.0.0 (21-dic-2026).
> Backend de un proceso electoral simulado de Guatemala, construido como monolito modular en Java 25 y Spring Boot 4.

## Cómo leer este manual
El manual sigue el camino que recorre quien llega al proyecto por primera vez:

| Parte | Pregunta que responde | Para qué sirve |
|---|---|---|
| [I · El problema y las decisiones](#parte-i--el-problema-y-las-decisiones) | ¿Qué hacía difícil este sistema y por qué la arquitectura es esta? | Entender las decisiones antes de ver el código |
| [II · El blueprint del código](#parte-ii--el-blueprint-del-código) | ¿Dónde está cada cosa y qué reglas sigue? | Abrir el IDE y encontrar todo donde se espera |
| [III · El sistema en funcionamiento](#parte-iii--el-sistema-en-funcionamiento) | ¿Qué pasa por dentro en cada paso de la demostración? | Seguir la colección de Postman y saber qué clase responde |
| [IV · Operación y evidencia](#parte-iv--operación-y-evidencia) | ¿Cómo se levanta, se protege y se comprueba? | Arrancar desde la imagen y mostrar la evidencia |
| [V · Evolución y decisiones](#parte-v--evolución-y-decisiones) | ¿Qué cambia en el Proyecto 2? | Ver que los límites de hoy preparan los servicios de mañana |

Todas las figuras son SVG generados con `scripts/diagramas.sh` desde `docs/diagramas/src/`: los diagramas desde fuentes Mermaid y las tarjetas de objeto y de petición desde `tarjetas.json`. Cada caja usa los nombres reales de clases, paquetes y métodos, así que cualquier nombre que aparezca aquí se puede buscar en el IDE.

**Entregables del manual que pide el enunciado**

| Entregable | Sección |
|---|---|
| Diagrama de arquitectura | [4.2 Módulos y contratos](#42-módulos-y-contratos) |
| C4 de contexto y de contenedores | [1](#1-el-problema-en-una-página) y [4.1](#41-contenedores-c4-nivel-2) |
| Diagrama de tablas (modelo físico) | [4.4 Datos: modelo físico](#44-datos-modelo-físico) |
| ADR de límites y ADR de servicios externos | [D1](#d1--estilo-monolito-modular-de-8-módulos) ([ADR-0001](adr/0001-limites-de-modulos.md)) y [D7](#d7--correo-y-archivos-servicios-en-contenedor-detrás-de-puertos) ([ADR-0007](adr/0007-servicios-de-correo-y-archivos.md)) |
| Estrategia de integración con RENAP | [9.1](#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| Modelo de consistencia y privacidad del voto | [9.5](#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [9.6](#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |

**Vocabulario**

| Término | Significado en el código |
|---|---|
| Módulo | Capacidad de negocio con paquete, esquema de base y contrato propios (`elections`, `partidos`, `padron`…) |
| `moduleapi` | Lo único de un módulo que otro puede importar: interfaces `I<X>`, records y eventos |
| Slice | Carpeta de un caso de uso: `usecases/<caso>/http` y `usecases/<caso>/core` |
| Solicitud | Partido o candidatura en revisión (PENDIENTE, OBSERVADO, APROBADO, RECHAZADO) |
| Copia congelada | Datos que un módulo copia de otro al programar la elección (mesas, papeleta) |
| Participación / papeleta | Quién votó / qué votó. Viven separadas y sin vínculo |

---

# Parte I · El problema y las decisiones

## 1. El problema en una página
El sistema lleva una elección por cinco fases: CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA y PUBLICADA. El administrador mueve las fases, el revisor decide sobre partidos y candidaturas, el ciudadano se registra, se empadrona y vota, y cualquiera consulta lo público. Tres servicios externos completan el cuadro: el simulador de RENAP valida personas y territorio, un servidor SMTP envía los avisos y un almacenamiento S3 guarda logos, fotos y documentos.

![C4 · Contexto](diagramas/01-contexto.svg)

Lo difícil no es la cantidad de pantallas. Son cinco frases del enunciado que obligan a decidir la estructura:
- "No debe excederse la capacidad de una mesa, incluso ante solicitudes concurrentes."
- "Ninguna tabla, evento, log, reporte ni correo puede relacionar a un ciudadano con sus selecciones."
- "Solo los propios" y "solo el administrador": la autorización depende del recurso, no solo del rol.
- RENAP "podrá presentar fallos y demoras aleatorias", y "un fallo en el envío no debe revertir trámites confirmados".
- "Monolito modular… API pública de módulos, dependencias acíclicas", y en el Proyecto 2 cada módulo pasa a ser un servicio.

## 2. Las características que mandan
De esas frases salen cinco características de arquitectura. Son las que cambian decisiones estructurales. Escalabilidad, rendimiento y alta disponibilidad no aparecen en el enunciado y se dejan fuera a propósito: no hay caché distribuida, broker ni reintentos automáticos que mantener.

| # | Característica | Evidencia en el enunciado | Qué decide |
|---|---|---|---|
| C1 | Integridad bajo concurrencia | Cupo de mesa y una papeleta por ciudadano "aun ante solicitudes simultáneas" | Dueño único del cupo, restricciones en la base, transacciones cortas |
| C2 | Confidencialidad del voto | Nada relaciona ciudadano y selecciones | Papeleta encerrada en `voting`, solo conteos hacia afuera |
| C3 | Autorización por rol y recurso | Roles, "solo los propios", 401 y 403 | Rol en la ruta y dueño del recurso en el caso de uso |
| C4 | Resiliencia ante servicios externos | RENAP con fallos; el correo no revierte | Un único módulo frente a RENAP, timeouts, efectos después del commit |
| C5 | Modularidad y evolución | API pública por módulo, sin ciclos; Proyecto 2 en servicios | Contratos `moduleapi`, esquema por módulo, ArchUnit |

## 3. Las decisiones, enfrentadas
El enunciado deja a nuestro criterio el estilo y los límites, la comunicación entre módulos, el criterio de asignación de mesa, la estrategia frente a RENAP y los servicios de correo y archivos. Cada decisión se tomó comparando alternativas contra las características de la sección 2. El mapa resume el razonamiento y dónde se verifica cada decisión.

![De las características a las decisiones](diagramas/13-de-caracteristicas-a-decisiones.svg)

### D1 · Estilo: monolito modular de 8 módulos
**Pregunta.** ¿Cómo partir el sistema para que hoy sea un solo despliegue y mañana se separe en servicios sin reescribirlo?

![D1 · Cómo partir el sistema](diagramas/14-d1-estilo.svg)

**Dictamen.** Un solo artefacto y una sola base con un esquema por módulo dan consistencia transaccional simple para C1 y C2, sin el costo de un sistema distribuido. Los límites estrictos (C5) dejan listo el corte del Proyecto 2. [ADR-0001](adr/0001-limites-de-modulos.md).

### D2 · Comunicación: llamar para decidir, publicar para reaccionar
**Pregunta.** Al programar, `padron` y `voting` necesitan su copia de lo congelado; al cerrar, `voting` reordena papeletas y `results` cuenta. ¿Quién escribe eso y en qué transacción?

| Alternativa | Qué gana | Qué pierde |
|---|---|---|
| Solo llamadas directas | Simple | `elections` dependería de quienes reaccionan y aparecen ciclos |
| Evento en la misma transacción | Todo o nada | Una transacción escribe en cuatro esquemas: imposible de separar en el Proyecto 2 |
| **Llamada a `moduleapi` para decidir + eventos AFTER_COMMIT idempotentes** | Cada transacción toca un solo módulo; prepara la mensajería | Ventana de milisegundos sin copia; se cubre con un `ensure…` |
| Broker de mensajes | Desacople total | Infraestructura que el volumen no justifica |

![D2 · Una transacción por módulo](diagramas/15-d2-comunicacion.svg)

**Dictamen.** Consistencia fuerte dentro del módulo y eventual entre módulos. Cada reacción es idempotente y tiene red de seguridad: si se perdió, el módulo la completa la primera vez que necesita el dato. [ADR-0002](adr/0002-comunicacion-entre-modulos.md).

### D3 · Datos: un esquema por módulo
**Pregunta.** ¿Cómo hacer visible en la base quién es dueño de cada dato?

![D3 · Quién es dueño de cada dato](diagramas/16-d3-datos.svg)

**Dictamen.** Esquema por módulo, referencias solo por id y copias congeladas. Ids `IDENTITY` en todo, salvo la papeleta, que usa UUID v4 (D5). [ADR-0005](adr/0005-datos-esquemas-e-identificadores.md).

### D4 · Concurrencia: que la base de datos decida
**Pregunta.** ¿Cómo garantizar el cupo y la papeleta única con 50 solicitudes a la vez?

| Alternativa | Qué gana | Qué pierde |
|---|---|---|
| Consultar y luego guardar (o `synchronized`) | Fácil de leer | Falla con dos instancias y bajo Read Committed (*lost update*) |
| Bloqueo optimista con reintentos | Sin bloqueos largos | Reintentos y respuestas inciertas bajo carga |
| `FOR UPDATE SKIP LOCKED` para elegir mesa | Rápido | Puede responder "sin cupo" con lugares libres |
| **UPDATE condicional, PK y bloqueo de la fila de la elección** | Determinista, verificable con Testcontainers | Las solicitudes a una misma mesa se serializan |

![D4 · Dos solicitudes por el último lugar](diagramas/17-d4-concurrencia.svg)

**Dictamen.** El cupo se toma con `UPDATE … WHERE occupied < capacity`, la papeleta única la decide la PK de participación y las carreras con las fases se resuelven con `FOR SHARE` en las operaciones y `FOR UPDATE` en las transiciones. El detalle está en [9.5](#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón). [ADR-0003](adr/0003-consistencia-y-concurrencia.md).

### D5 · Privacidad del voto: separar no basta
**Pregunta.** ¿Qué puede relacionar a un ciudadano con su voto, además de una columna?

| Alternativa | Qué gana | Qué pierde |
|---|---|---|
| Dos tablas separadas (mínimo literal) | Cumple la letra | Hora, ids secuenciales, logs y orden físico siguen correlacionando |
| **Separación + encierro en `voting` + eliminar vectores secundarios** | Cubre tablas, eventos, logs, reportes y correos | Sin auditoría temporal del voto |
| Cifrado o mezcla por lotes | Garantía fuerte | Complejidad desproporcionada para el alcance |

![D5 · Ningún camino del ciudadano a sus selecciones](diagramas/18-d5-privacidad.svg)

**Dictamen.** Participación y papeleta sin vínculo ni hora, UUID v4, ni eventos ni logs al votar, y las papeletas se reordenan al cerrar. Detalle en [9.6](#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto). [ADR-0004](adr/0004-privacidad-del-voto.md).

### D6 · RENAP: consulta bajo demanda tras una capa anticorrupción
**Pregunta.** ¿Copiar el registro de ciudadanos o consultarlo cuando hace falta?

![D6 · Copiar o consultar RENAP](diagramas/19-d6-renap.svg)

**Dictamen.** Bajo demanda, siempre antes de abrir la transacción, y un solo módulo (`civilregistry`) que habla con RENAP. Detalle en [9.1](#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas). [ADR-0006](adr/0006-estrategia-renap.md).

### D7 · Correo y archivos: servicios en contenedor detrás de puertos
**Pregunta.** ¿Qué servicio externo envía correos y cuál guarda archivos?

| Servicio | Alternativas | Elección y motivo |
|---|---|---|
| Correo | **Mailpit** en contenedor · SMTP en la nube (Mailtrap, Brevo) | Mailpit: sin cuentas ni secretos, con UI para mostrar los correos en la demo |
| Archivos | **SeaweedFS** (API S3) · MinIO · AWS S3 o Cloudflare R2 | SeaweedFS: mantenido y Apache 2.0, con un filer para la evidencia; MinIO Community quedó archivado |

![D7 · El proveedor cambia por configuración](diagramas/20-d7-servicios.svg)

**Dictamen.** Los dos van detrás de su puerto (`IEmailSender`, `IFileStorage`). Pasar a un proveedor real es cambiar variables de entorno, no código. [ADR-0007](adr/0007-servicios-de-correo-y-archivos.md).

### D8 · Autorización en dos niveles
**Pregunta.** "Representante" no es un rol: es quien registró el partido. ¿Dónde se decide quién puede qué?

![D8 · Autorización en dos niveles](diagramas/21-d8-autorizacion.svg)

**Dictamen.** El rol (`ADMIN`, `REVIEWER`, `CITIZEN`) se declara en cada Endpoint con `@PreAuthorize`, y la propiedad del recurso se comprueba en el caso de uso con el actor que sale del token. Lo que alguien no puede ver responde 404, para no revelar que existe (`RequestAccess`). Así la regla vive junto al caso que la necesita y el slice queda completo en su carpeta.

## 4. La arquitectura resultante

### 4.1 Contenedores (C4 nivel 2)
Una API, una base PostgreSQL y dos servicios de apoyo en Docker Compose. RENAP es el único sistema fuera de la red local.

![C4 · Contenedores](diagramas/02-contenedores.svg)

### 4.2 Módulos y contratos
Cada flecha dice qué interfaz de `moduleapi` usa un módulo de otro. Entre corchetes aparece la clase que la implementa: es adonde lleva Cmd+clic desde la interfaz. El grafo no tiene ciclos y ArchUnit lo comprueba en cada `./mvnw verify`.

![Módulos y contratos](diagramas/03-modulos.svg)

- `civilregistry` es la capa anticorrupción: nadie más habla con RENAP, así el token y la cuota se comparten.
- `elections` es el más consultado (fase y reloj), por eso su contrato es pequeño y estable.
- El posible ciclo `elections ↔ partidos` se rompe invirtiendo la dependencia: `elections` define la SPI `ICandidacyFacts` y `partidos` la implementa en `CandidacyFacts`.
- `results` y `notifications` son hojas: se pueden cambiar sin afectar a nadie.

### 4.3 Eventos entre módulos
Las reacciones ocurren después del commit de quien publica. Cada flecha lleva el evento y llega al `<Modulo>Listener` del módulo que reacciona, junto con el método que este llama.

![Eventos entre módulos](diagramas/03b-eventos.svg)

### 4.4 Datos: modelo físico
El diagrama sale de las migraciones `V1` a `V8` (`src/main/resources/db/migration`), que son la única fuente del esquema; Hibernate solo valida (`ddl-auto=validate`). Cada color es un esquema y cada esquema pertenece a un módulo. La línea continua es una clave foránea real; la punteada es una referencia lógica entre esquemas, solo por id. Las líneas hacia `elections.elections` de cada `election_id` se omiten para que el diagrama se pueda leer.

![Modelo físico](diagramas/09-modelo-fisico.svg)

`padron.table_seats` y `voting.ballot_options` son las copias congeladas de D1 y D3: cada módulo protege su invariante con datos propios y en su propia transacción.

**Reglas del enunciado que protege la base**

| Regla | Restricción |
|---|---|
| Una cuenta por CUI; ciudadano con CUI y correo, personal con usuario | `uk_accounts_cui`, `uk_accounts_username`, `ck_accounts_identifier` |
| Calendario ordenado: partidos < candidaturas < empadronamiento ≤ inicio < cierre | `ck_elections_calendar_order` |
| Una sola elección sin publicar a la vez | índice único parcial `uk_elections_single_live` |
| Centro en un municipio de su departamento; códigos únicos; capacidad positiva | `ck_voting_centers_territory`, `uk_voting_centers_code`, `uk_voting_tables_code`, `ck_voting_tables_capacity` |
| Nombre, siglas y representante únicos entre partidos activos, sin distinguir mayúsculas ni espacios | `uk_parties_name`, `uk_parties_acronym`, `uk_parties_representative` (`WHERE status <> 'RECHAZADO'`) |
| Una candidatura activa por ciudadano, una presidencial por partido, una alcaldía por partido y municipio | `uk_candidacies_citizen`, `uk_candidacies_presidential`, `uk_candidacies_mayor` |
| La candidatura es de un partido de la misma elección | `fk_candidacies_party (party_id, election_id)` |
| Observar o rechazar exige motivo | `ck_review_records_reason` |
| Imagen hasta 2 MB y PDF hasta 5 MB | `ck_stored_files_type_size` |
| La ocupación nunca excede la capacidad | `ck_table_seats_capacity` |
| Un empadronamiento y una papeleta por ciudadano y elección | `uk_enrollments_citizen`, `pk_participations` |
| Una selección por cargo; nulo es voto en blanco | `pk_ballot_selections`, `fk_ballot_selections_option` |
| Estado de envío PENDIENTE, ENVIADA o FALLIDA | `ck_notifications_status` |

Lo que no se guarda, a propósito: hora o vínculo entre participación y papeleta, el cuerpo de los correos y los bytes de los archivos (solo su clave en S3).

---

# Parte II · El blueprint del código

## 5. Un caso de uso de punta a punta
Todos los módulos se construyen igual. Quien entiende un caso de uso entiende todos: el Endpoint traduce HTTP, el UseCase se lee de arriba abajo y desde él se llega al dominio, a los puertos y a los contratos de otros módulos. El empadronamiento sirve de ejemplo.

![Anatomía de un slice](diagramas/10-anatomia-de-un-slice.svg)

```text
gt.edu.cunoc.electoral.<modulo>/
├── usecases/<caso>/http/    <Caso>Endpoint (Request, Response y WebMapper como tipos internos)
├── usecases/<caso>/core/    <Caso>Command o Query, <Caso>UseCase, <Caso>Result
├── domain/                  Java puro: agregados, value objects y reglas
├── core/moduleapi/          contrato para otros módulos
├── core/port/out/           lo que el módulo necesita de afuera (I<X>Repository…)
├── core/event/              <Modulo>Listener, solo si el módulo reacciona a otro
└── infrastructure/          persistence, renap, email, storage, pdf
```

**Por qué así.** El slice reúne todo lo de un caso en una carpeta (VSA) y el Endpoint expone una sola operación (REPR), así que cambiar una funcionalidad no obliga a tocar capas lejanas. Las dependencias apuntan hacia adentro: el dominio no conoce Spring ni la base, y por eso se prueba sin levantar nada. Un módulo nunca importa el dominio de otro, porque esa sería la dependencia que impediría separarlo en el Proyecto 2.

## 6. Qué hace cada pieza
![Blueprint por capa](diagramas/11-blueprint-por-capa.svg)

| Pieza | Nombre | Ejemplo |
|---|---|---|
| Paquete del slice | nombre del caso en minúsculas | `enrollcitizen`, `castvote` |
| Endpoint, UseCase y tipos | `<Caso>Endpoint`, `<Caso>UseCase`, `<Caso>Command`/`Query`, `<Caso>Result` | `CastVoteEndpoint`, `CastVoteUseCase` |
| Puerto de escritura / de lectura | `I<X>Repository` / `I<X>QueryRepository` | `IEnrollmentRepository`, `IEnrollmentQueryRepository` |
| Adaptadores | `<X>PersistenceAdapter` (JPA), `<X>QueryJdbcAdapter` o `<X>JdbcAdapter` (JdbcClient) | `TableSeatJdbcAdapter` |
| Entidad y mapeo | `<X>JpaEntity` + `<X>PersistenceMapper` (final, métodos static) | `ElectionJpaEntity` |
| Contrato | `I<X>` en `moduleapi`; eventos en pasado | `IBallotTally`, `ElectionClosed` |
| Reacciones | un `<Modulo>Listener` por módulo | `VotingListener` |

Acuerdos de estilo que se repiten en todo el código: interfaces solo en puertos y contratos (sin `Impl`), constructores explícitos, Lombok solo `@Getter` y `@Slf4j`, records para Command, Result, contratos y eventos, `Clock` inyectado, guard clauses en lugar de `if` anidados, y una línea al inicio de cada clase con su papel. El código está en inglés; mensajes, comentarios y migraciones en español. `partidos` y `padron` conservan su nombre porque son términos del proceso electoral guatemalteco. La guía completa está en [`docs/guias/`](guias/README.md).

### Cada pieza como objeto
Las tarjetas muestran clases reales del módulo `elections`, y la reacción de `padron`, con sus miembros, a la izquierda, y lo que la pieza debe y no debe tener, a la derecha. Sirven de plantilla: un caso de uso nuevo se parece a estas clases.

![El Endpoint como objeto](diagramas/22-objeto-endpoint.svg)

![El UseCase como objeto](diagramas/23-objeto-usecase.svg)

![El agregado como objeto](diagramas/24-objeto-agregado.svg)

![Puerto y persistencia como objetos](diagramas/25-objeto-persistencia.svg)

![Contrato y reacción como objetos](diagramas/26-objeto-contrato.svg)

## 7. Errores y respuestas
Las excepciones no conocen HTTP: heredan de `shared/errors` y un único `GlobalExceptionHandler` las traduce a Problem Details con `traceId`.

| HTTP | Excepción base | Cuándo |
|---|---|---|
| 400 | `InvalidInputException` | Formato incorrecto (Bean Validation en el Request) |
| 401 | `UnauthenticatedException` | Falta un token válido |
| 403 | `ForbiddenException` | Rol o propietario incorrecto |
| 404 | `NotFoundException` | Recurso inexistente o no visible para quien pregunta |
| 409 | `ConflictException` | Fase o plazo, transición, unicidad, "ya votó" |
| 413 | `PayloadTooLargeException` | Archivo demasiado grande |
| 422 | `BusinessRuleException` | Elegibilidad y reglas: CUI inhabilitado, menor de edad, sin cupo, no empadronado |
| 503 | `ExternalServiceException` | RENAP o almacenamiento no disponible |

La frontera entre 409 y 422 es deliberada: 409 dice "el estado del sistema no lo permite ahora" y 422 dice "esta persona o este dato no cumple la regla".

## 8. Cómo se prueba
`./mvnw verify` ejecuta 154 pruebas, ArchUnit y JaCoCo, y falla si algo no se cumple.

| Tipo | Herramientas | Qué cubre |
|---|---|---|
| Unitarias | JUnit 5, Mockito, AssertJ | Dominio y casos de uso sin Spring; cada prueba verifica un resultado o un efecto |
| API | `@WebMvcTest` y MockMvc | Validaciones, códigos HTTP, Problem Details, 401 y 403 |
| Integración | Testcontainers con `postgres:17` y Flyway | Flujos por módulo contra una base real, sin `@Transactional` en la clase |
| Arquitectura | ArchUnit | Capas hacia adentro, solo `moduleapi` entre módulos, sin ciclos, `shared` sin depender de módulos |

Las tres pruebas de integración que pide el enunciado:
- **Cupo concurrente:** `EnrollmentIntegrationTests.allocatesExactlyTheAvailableSeatsUnderConcurrentRequests`. 50 solicitudes sobre 10 lugares dejan exactamente 10 empadronados.
- **Papeleta única concurrente:** `VotingIntegrationTests.acceptsOneBallotWhenTheSameCitizenVotesTenTimesAtOnce`. 10 votos simultáneos del mismo ciudadano dejan 1 participación y 1 papeleta.
- **Restricción de integridad:** `PartidosIntegrationTests.protectsNamesAndReleasesRejectedParty`. La base rechaza nombre o siglas repetidos y los libera al rechazar.

Además se prueban las reacciones entre módulos (normal, repetida y perdida) y que ni la respuesta ni los logs del voto revelen quién votó.

**Cobertura.** JaCoCo mide la lógica de negocio que define el enunciado: `domain` y `usecases/*/core`, sin controladores, infraestructura, configuración ni DTO. Resultado de la entrega: **90,6 % de líneas** (mínimo 50 %). Reporte en [`docs/cobertura/index.html`](cobertura/index.html).

---

# Parte III · El sistema en funcionamiento
Esta parte sigue la colección de Postman en el orden en que se ejecuta (`postman/`, instrucciones en [postman/README.md](../postman/README.md)). Cada sección dice qué demuestra la carpeta, qué clases responden y qué decisión de la Parte I se ve en acción. Las tarjetas de petición y respuesta son respuestas reales de una corrida completa contra RENAP: se leen como en el cliente HTTP y terminan con la clase que responde.

![Recorrido de la demostración](diagramas/12-recorrido-de-la-demo.svg)

## 9.0 Arranque y salud · 00 Salud
Actuator expone solo `health`. La disponibilidad (`readiness`) depende de la base y nunca de RENAP: una caída del proveedor no saca la API de servicio. Una ruta protegida sin token responde 401 con Problem Details, la misma forma que cualquier otro error.

## 9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas
Administrador y revisores se crean al arrancar desde variables de entorno. El ciudadano se registra con CUI, correo y contraseña: `RegisterCitizenUseCase` consulta RENAP por medio de `ICitizenRegistry` y solo crea la cuenta si el CUI existe y está habilitado. El login no llama a RENAP.

Los casos negativos de la carpeta muestran la integración bajo fallo: los CUI reservados `9999999990001`, `9999999990002` y `9999999990003` producen un 503 inmediato, un 500 inmediato y un 503 tras 30 segundos en RENAP. La API responde siempre 503 en Problem Details, dentro de su propio tiempo de espera, y sin registrar nada.

![00 Salud y 01 Cuentas](diagramas/30-http-salud-y-cuentas.svg)

**Estrategia de integración con RENAP** (D6)

| Tema | Cómo se resuelve |
|---|---|
| Estrategia | Consulta bajo demanda por CUI en el momento del trámite. Se guarda solo lo que una regla necesita: municipio y habilitación al empadronarse, nombre y fecha de nacimiento en la candidatura. Los catálogos territoriales se cargan al primer uso y vencen en 24 horas; si la renovación falla, se usa la última copia y se registra una advertencia |
| Duplicados | No hay copia del registro que pueda duplicarse. Las reglas de unicidad (una cuenta por CUI, un empadronamiento por elección, una candidatura activa por ciudadano) las imponen restricciones con nombre en la base |
| Vigencia | Cuenta: al crearla. Candidatura: al registrar y al reenviar. Empadronamiento: al empadronarse, y esa fotografía vale para toda la elección, como pide el enunciado |
| Errores de conexión | Tiempos de espera configurables: 2 s de conexión y 5 s de lectura por defecto (`RENAP_CONNECT_TIMEOUT`, `RENAP_READ_TIMEOUT`). 403, 429, 500, 503, red y timeout → 503. CUI inexistente → 422. Token vencido → se pide uno nuevo una sola vez. Sin reintentos automáticos y nunca dentro de una transacción: RENAP se consulta antes de abrirla, así no queda ninguna operación incompleta |
| Datos personales | Se guarda lo mínimo. El CUI viaja en el cuerpo de una petición `QUERY`, no en la URL, y no se escribe en los logs. Las credenciales solo llegan por variables de entorno |
| Aislamiento | Solo `civilregistry` conoce RENAP: `RenapClient` hace la petición, `RenapTokenProvider` mantiene el token OAuth 2.0 en caché hasta 1 minuto antes de vencer, y `RenapCitizenRegistry` y `RenapTerritoryCatalog` traducen su modelo al nuestro |

## 9.2 Elección, centros y mesas · 02 Elección y centros
El administrador crea la elección con su calendario (`ElectionCalendar` valida el orden de los plazos) y arma la estructura de centros y mesas. `TerritoryVerifier` comprueba contra el catálogo de RENAP que el municipio pertenezca al departamento. La base impide una segunda elección sin publicar (409) y los códigos repetidos.

La fase y el reloj se evalúan en un solo lugar, `ElectionGuard`, detrás de `IElectionGuard`. Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. Por eso "abrir" en CONFIGURACION responde 409 con un mensaje que dice qué falta. Los cambios de estructura pasan por `StructureChangeGuard`, que toma `FOR UPDATE` sobre la elección para no cruzarse con quien programa o registra una alcaldía.

![02 Elección y centros](diagramas/31-http-eleccion-y-centros.svg)

## 9.3 Partidos y revisión · 03 Partidos
`RegisterPartyUseCase` recibe el formulario con logo y documento. `FileKind.detect` valida el tipo real por la firma de los bytes y el tamaño. `RequestFiles` sube los archivos a S3 antes de la transacción y los borra si la escritura falla. El plazo se valida antes de subir y otra vez dentro de la transacción, bajo `FOR SHARE`.

Partidos y candidaturas comparten un mismo proceso de revisión, `ReviewProcess`, por composición. Cada transición queda en `review_records`.

![Estados de partidos y candidaturas](diagramas/05-estados-solicitud.svg)

La visibilidad la decide `RequestAccess`: el público solo ve lo aprobado y lo que no puede ver responde 404, para no revelar que existe. El logo de un partido aprobado es público; el documento legal solo lo descargan el representante, los revisores y el administrador. Cada decisión del revisor publica `PartyReviewed` y el correo sale después del commit (9.8).

![03 Partidos](diagramas/32-http-partidos.svg)

## 9.4 Candidaturas · 04 Candidaturas
`RegisterCandidacyUseCase` exige un partido aprobado del representante, valida al candidato en RENAP (habilitado y con 18 años al inicio de la jornada, una regla que vive en un solo lugar) y rechaza al propio representante como candidato. La alcaldía exige que el municipio tenga centros.

Aquí se ve la inversión de dependencia de D1. Para programar, `elections` necesita saber si hay candidaturas aprobadas, pero no puede depender de `partidos`. Por eso declara la SPI `ICandidacyFacts` en su contrato y `partidos` la implementa. Por la misma razón, borrar el último centro de un municipio con una alcaldía activa responde 409.

![04 Candidaturas](diagramas/33-http-candidaturas.svg)

## 9.5 Programar y empadronarse: modelo de consistencia · 05 Programación y padrón
**Programar.** `TransitionElectionUseCase` lee la elección con `FOR UPDATE` y llama a `Election.schedule`, que verifica las condiciones del enunciado. Después del commit publica `ElectionProgrammed`: `PadronListener` copia las mesas a `table_seats` y `VotingListener` copia las candidaturas aprobadas a `ballot_options`. Lo PENDIENTE u OBSERVADO queda fuera.

![Estados de la elección](diagramas/04-estados-eleccion.svg)

![Programar y cerrar](diagramas/08-secuencia-programar-cerrar.svg)

**Empadronarse sin pasarse del cupo.** El criterio de asignación, que el enunciado deja a nuestro criterio, es este: la mesa del municipio de residencia con más lugares libres primero, luego por código de centro y de mesa. Así la carga se reparte y el orden es predecible. El cupo se toma con un UPDATE condicional y la base serializa cada fila:

```sql
UPDATE padron.table_seats SET occupied = occupied + 1
WHERE id = :id AND occupied < capacity
```

Si devuelve 0 filas, se prueba la siguiente mesa; si ninguna tiene lugar, 422 "sin cupo". El lugar y el registro en el padrón se confirman en la misma transacción: si uno falla, ninguno se conserva. Con 50 solicitudes sobre 10 lugares quedan exactamente 10 empadronados.

![05 Programación y padrón](diagramas/34-http-padron.svg)

![Secuencia del empadronamiento](diagramas/06-secuencia-empadronamiento.svg)

**Modelo de consistencia en una tabla**

| Garantía | Mecanismo | Dónde |
|---|---|---|
| El cupo nunca se excede | UPDATE condicional + `CHECK (occupied <= capacity)` | `TableSeatJdbcAdapter.occupy` |
| Lugar y padrón juntos o nada | Una transacción con `transactionTemplate` | `EnrollCitizenUseCase` |
| Una papeleta por ciudadano | PK `(election_id, citizen_account_id)` en la misma transacción que la papeleta | `CastVoteUseCase` |
| Ninguna operación cruza un cambio de fase | `FOR SHARE` en las operaciones, `FOR UPDATE` en las transiciones | `ElectionGuard.lockAndCheck`, `TransitionElectionUseCase` |
| Unicidad entre solicitudes activas | Índices únicos parciales | `V4__partidos_crear_tablas.sql` |
| Reacciones entre módulos sin duplicar | `ON CONFLICT DO NOTHING`, marcas por elección y `ensure…` | `SeatCopier`, `BallotCopier`, `BallotShuffler`, `Scrutiny` |

Por qué no se tomó otro camino: `SKIP LOCKED` podía responder "sin cupo" con una sola mesa y lugares libres, y "consultar y luego guardar" pierde actualizaciones bajo Read Committed ([ADR-0003](adr/0003-consistencia-y-concurrencia.md)).

## 9.6 Jornada y voto: privacidad del voto · 06 Jornada y voto
Con la elección ABIERTA, la participación es pública (empadronados, papeletas, participación y abstención por nación, departamento y municipio), sin preferencias. El ciudadano consulta su papeleta: la presidencial y la alcaldía de su municipio. `CastBallot.cast` exige una opción por cargo, una candidatura o el blanco; omitir un cargo da 422.

![Secuencia del voto](diagramas/07-secuencia-voto.svg)

**Una sola papeleta.** Participación y papeleta se insertan en la misma transacción. Un segundo envío choca con la PK de participación y responde 409 "ya votó", aunque lleguen 10 a la vez.

![06 Jornada y voto](diagramas/35-http-voto.svg)

**Cómo se evita relacionar ciudadano y selecciones**

| Vector de correlación | Medida |
|---|---|
| Columna o FK entre participación y papeleta | No existe. La papeleta solo tiene id, elección, municipio y selecciones |
| Hora | Ninguna de las dos tablas guarda marca de tiempo |
| Secuencia del id | Papeleta con `UUID.randomUUID()` (v4, aleatorio), nunca v7 ni secuencias |
| Orden físico e id de transacción (`xmin`) | Al cerrar, `BallotShuffler` reescribe las papeletas en orden aleatorio |
| Eventos y correos | Votar no publica eventos ni envía correos |
| Logs | Ni el filtro HTTP ni `voting` registran usuario, cuerpo, id de papeleta o selecciones |
| Respuesta HTTP | 201 sin cuerpo, sin id ni `Location` |
| Reportes | `IBallotTally` solo entrega conteos; nunca sale una papeleta de `voting` |

**Riesgo residual, documentado.** Mientras la elección está abierta, alguien con credenciales de la base podría intentar unir filas por el id de transacción. Es inherente a la atomicidad que exige el enunciado y desaparece al cerrar ([ADR-0004](adr/0004-privacidad-del-voto.md)).

## 9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados
Cerrar toma `FOR UPDATE` sobre la elección y espera a los votos en curso, que tienen `FOR SHARE`: el escrutinio cuenta exactamente lo confirmado. Después del commit, `ElectionClosed` dispara dos reacciones: `BallotShuffler` reordena las papeletas y `Scrutiny` consolida los conteos de `IBallotTally` en `results.tally_rows`, con los ceros y los blancos.

Los resultados pasan por SIN_PUBLICAR, PRELIMINAR y DEFINITIVO sobre las mismas filas: preliminares y definitivos son el mismo conteo y solo cambia su estado de publicación. Publicar los definitivos antes de los preliminares responde 409. `Percentage` calcula sobre las papeletas del ámbito, incluido el blanco, con dos decimales. El mismo endpoint responde JSON o PDF (`OpenPdfResultsRenderer`) según el `Accept`, y el PDF solo existe con resultados definitivos.

![07 Cierre y resultados](diagramas/36-http-resultados.svg)

## 9.8 Correos y registro de notificaciones · 08 Correos
`NotificationsListener` atiende `PartyReviewed`, `CandidacyReviewed` y `CitizenEnrolled` después del commit y en otro hilo (`@Async`), para no retener la conexión del trámite: sin esto, 50 empadronamientos concurrentes agotaban el pool. `EmailNotifier` busca el correo de la cuenta con `IAccountLookup`, registra el aviso y lo envía por `SmtpEmailSender`.

Cada aviso queda en `notifications.notifications` con destinatario, trámite, estado (PENDIENTE, ENVIADA o FALLIDA), intentos y fecha. Si el SMTP falla, queda FALLIDA y el trámite no se revierte (C4). El correo de empadronamiento dice centro y mesa, nunca preferencias. El administrador consulta el registro en `GET /api/v1/notifications` y los correos se ven en Mailpit.

![08 Correos](diagramas/37-http-notificaciones.svg)

---

# Parte IV · Operación y evidencia

## 10. Levantar y configurar
Los pasos están en el [README](../README.md): arranque desde la imagen publicada, desarrollo local, pruebas y scripts.
- **Imagen.** `menwic/electoral-api:1.0.0` en Docker Hub, para amd64 y arm64. El `Dockerfile` compila en dos etapas y ejecuta con `eclipse-temurin:25-jre-alpine`, con un usuario sin privilegios y un `HEALTHCHECK` sobre la disponibilidad.
- **Compose.** `compose.demo.yaml` levanta la imagen publicada, y `compose.yaml` es para desarrollo. Los dos traen `postgres:17`, `mailpit` y `seaweedfs` en la red `electoral-net`, con volúmenes para la base y los archivos, y puertos que solo escuchan en `127.0.0.1`.
- **Configuración externa.** Todo llega por variables de entorno (`.env.example` las lista sin secretos). Perfiles: por defecto para desarrollo, `docker` con los nombres de servicio de Compose y `demo`, que agrega la elección `GT-2026-DEMO` ya publicada con los datos mínimos del enunciado ([detalle](renap-datos-demo.md#semilla-del-perfil-demo)).
- **Observabilidad.** Logs de texto en stdout con un `traceId` por petición, el mismo que viaja en cada Problem Details. `info` registra hechos de negocio, `warn` fallos tolerados y `error` solo lo inesperado.

## 11. Seguridad
- JWT HS256 sin estado, con un secreto de al menos 32 bytes (`JWT_SECRET`): la aplicación no arranca sin él. Contraseñas con BCrypt.
- Rutas públicas explícitas y mínimas en `SecurityConfig`: salud, documentación, login, registro y consultas públicas. Todo lo demás exige token, y el rol se declara en cada Endpoint (D8).
- Los listados anónimos solo muestran lo aprobado y nunca el CUI ni la fecha de nacimiento.
- Archivos: tipo real por firma, tamaño máximo, clave generada por el servidor y descarga solo por la ruta del recurso, con su autorización. Nada se guarda en el disco del backend.
- Secretos fuera de Git: variables de entorno o `.env`, que Git ignora.

## 12. Evidencia de funcionamiento
| Evidencia | Dónde |
|---|---|
| Colección por flujo, con casos negativos y entorno sin secretos | `postman/` (herramienta, orden y datos en [postman/README.md](../postman/README.md)). Corrida completa contra RENAP: 97 peticiones y 107 aserciones, sin fallos |
| Respuestas reales de cada flujo | Tarjetas de la [Parte III](#parte-iii--el-sistema-en-funcionamiento) |
| Correos recibidos | Mailpit en http://127.0.0.1:8025 |
| Archivos en el almacenamiento | Filer de SeaweedFS en http://127.0.0.1:8888, carpeta `buckets/electoral` |
| Registro de notificaciones con su estado | `GET /api/v1/notifications` con el administrador (carpeta 08) |
| Fallos controlados de RENAP | CUI reservados en [renap-datos-demo.md](renap-datos-demo.md) |
| Cobertura | [`docs/cobertura/index.html`](cobertura/index.html) |

El filer da acceso administrativo directo al contenido privado: por eso solo escucha en `127.0.0.1`, y en las capturas se ocultan las claves y se usan archivos ficticios.

---

# Parte V · Evolución y decisiones

## 13. Hacia el Proyecto 2
- Cada módulo ya tiene contrato, esquema y eventos propios: pasar a servicio es cambiar llamadas en proceso por HTTP o mensajería.
- Las consultas en vivo de `voting` a `elections` y `padron` se reemplazan por copias locales alimentadas por eventos, como ya ocurre con mesas y papeleta.
- Las reacciones idempotentes `AFTER_COMMIT` se trasladan a un broker; para no perder eventos entre el commit y el envío hará falta un *outbox*.
- El bloqueo compartido de la fila de la elección solo existe porque hay una base común: cada servicio pasará a validar con su copia del estado y la hora.
- Votación, padrón y resultados tienen picos de demanda en momentos distintos: son los primeros candidatos a escalar por separado.

## 14. Registro de decisiones (ADR)
| ADR | Decisión | En este manual |
|---|---|---|
| [0001](adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos (**ADR de límites**) | [D1](#d1--estilo-monolito-modular-de-8-módulos), [4.2](#42-módulos-y-contratos) |
| [0002](adr/0002-comunicacion-entre-modulos.md) | Llamadas a `moduleapi` y eventos después del commit | [D2](#d2--comunicación-llamar-para-decidir-publicar-para-reaccionar), [4.3](#43-eventos-entre-módulos) |
| [0003](adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia | [D4](#d4--concurrencia-que-la-base-de-datos-decida), [9.5](#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| [0004](adr/0004-privacidad-del-voto.md) | Privacidad del voto | [D5](#d5--privacidad-del-voto-separar-no-basta), [9.6](#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| [0005](adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores | [D3](#d3--datos-un-esquema-por-módulo), [4.4](#44-datos-modelo-físico) |
| [0006](adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP | [D6](#d6--renap-consulta-bajo-demanda-tras-una-capa-anticorrupción), [9.1](#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| [0007](adr/0007-servicios-de-correo-y-archivos.md) | Servicios externos de correo y archivos (**ADR de servicios externos**) | [D7](#d7--correo-y-archivos-servicios-en-contenedor-detrás-de-puertos), [9.8](#98-correos-y-registro-de-notificaciones--08-correos) |
