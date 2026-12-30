# Parte II · El blueprint del código

> [← Parte I · El problema y las decisiones](1-problema-y-decisiones.md) · [Índice del manual](../manual-tecnico.md) · [Parte III · El sistema en funcionamiento →](3-sistema-en-funcionamiento.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - **Todos los casos de uso se construyen igual, en los cuatro servicios**: un slice por operación (VSA + REPR), con las dependencias apuntando hacia adentro (Clean Architecture).
> - Cada pieza tiene **una sola responsabilidad**: el Endpoint traduce HTTP, el UseCase orquesta, el dominio decide y el adaptador habla con afuera.
> - Las reglas se **comprueban solas**: cada servicio tiene su ArchUnit, sus pruebas y su mínimo de cobertura en `./mvnw verify`.

Esta parte enseña a leer y a escribir el código. Empieza por el mapa: dónde está cada cosa en el repositorio y cómo se ve un módulo completo por dentro.

![Cómo está organizado el repositorio](../diagramas/38-mapa-del-repositorio.svg)

![Un módulo completo](../diagramas/39-mapa-de-un-modulo.svg)

El mismo orden, visto como componentes (C4 nivel 3) en `enrollment-service`: quién llama a quién y qué puertos implementa la infraestructura.

![C4 · Componentes de enrollment-service](../diagramas/arquitectura/04-componentes-empadronamiento.svg)

Los colores son los mismos en todo el blueprint: azul para HTTP, verde para el núcleo del caso, amarillo para el dominio, gris para la infraestructura y violeta para el contrato que ven otros módulos.

## 5. Un caso de uso de punta a punta
La figura recorre el empadronamiento en el orden en que conviene leerlo en el IDE: los números siguen el camino de la petición, desde el Endpoint hasta el error que vuelve al cliente.

![Un caso de uso de punta a punta](../diagramas/10-anatomia-de-un-slice.svg)

Cualquier módulo de cualquier servicio sigue esta plantilla:

```text
gt.edu.cunoc.electoral.<modulo>/
├── usecases/<caso>/http/    <Caso>Endpoint (Request, Response y WebMapper como tipos internos)
├── usecases/<caso>/core/    <Caso>Command o Query, <Caso>UseCase, <Caso>Result
├── domain/                  Java puro: agregados, value objects y reglas
├── core/moduleapi/          contrato para otros módulos del mismo servicio
├── core/event/              eventos que publica o recibe de otros servicios
├── core/port/out/           lo que el módulo necesita de afuera (I<X>Repository…)
└── infrastructure/          persistence, http, messaging, renap, email, storage, pdf
```

**Por qué así.** El slice reúne todo lo de un caso en una carpeta (VSA) y el Endpoint expone una sola operación (REPR). Cambiar una funcionalidad no obliga a tocar capas lejanas. Las dependencias apuntan hacia adentro: el dominio no conoce Spring ni la base, y por eso se prueba sin levantar nada. La prueba está en la propia historia del sistema: `padron`, `voting` y `notifications` salieron del monolito cambiando sus adaptadores, no sus reglas.

---

## 6. Qué hace cada pieza
Cada pieza se muestra con código real, casi siempre del módulo `elections`, y debajo lo que debe y lo que no debe tener. Sirven de plantilla: un caso de uso nuevo se parece a estas clases.

### 6.1 Endpoint · traduce HTTP y nada más
![Endpoint](../diagramas/22-codigo-endpoint.svg)

- ✔ Una sola operación por clase (REPR).
- ✔ El rol con `@PreAuthorize`, así el slice queda completo en su carpeta.
- ✔ El actor sale del token con `Actor.from(authentication)`, nunca del cuerpo.
- ✔ Request, Response y WebMapper como tipos internos privados, con validación de forma y ejemplos de OpenAPI.
- ✘ Reglas que dependen de datos o del estado, repositorios o transacciones.

### 6.2 Command y Result · lo que entra y lo que sale
![Command y Result](../diagramas/22b-codigo-command-result.svg)

- ✔ `record` inmutables en `usecases/<caso>/core`, con tipos del negocio (`Instant`, códigos), ya traducidos del HTTP.
- ✔ El Command lleva el actor cuando importa quién pide; el Result solo lo que el Endpoint necesita para responder.
- ✔ Una consulta usa `<Caso>Query` y puede devolver un `readmodel` del módulo.
- ✘ Anotaciones de validación HTTP, `MultipartFile` o entidades del dominio expuestas hacia afuera.

### 6.3 UseCase · se lee de arriba abajo
![UseCase](../diagramas/23-codigo-usecase.svg)

- ✔ Un único método público: `execute`.
- ✔ Guard clauses en lugar de `if` anidados.
- ✔ `@Transactional` si solo escribe en su base. Si además llama a otro sistema, `TransactionTemplate` alrededor de las escrituras y nada más.
- ✔ Comprueba el dueño del recurso y publica los eventos del caso.
- ✘ Una llamada de red con una transacción abierta.
- ✘ `ResponseEntity`, `HttpStatus`, `MultipartFile`, entidades JPA o servicios comunes que hagan el trabajo de varios casos.

> [!NOTE]
> **Por qué `TransactionTemplate`.** `@Transactional` abre la transacción al entrar al método y la cierra al salir: si en medio se espera 4 segundos a RENAP, la conexión y los bloqueos quedan retenidos esos 4 segundos, y con unas decenas de solicitudes la base se queda sin conexiones. `TransactionTemplate` permite abrirla solo alrededor de las líneas que escriben. Votar no llama a nadie, así que usa `@Transactional`; empadronar sí, y usa `TransactionTemplate`.

### 6.4 Dominio · las reglas viven aquí
![Dominio](../diagramas/24-codigo-dominio.svg)

- ✔ Java puro, con métodos que se llaman como la acción del negocio y sin setters.
- ✔ Los estados son `enum` en español y la transición que no aplica lanza una excepción.
- ✔ Recibe `now` como parámetro: el `Clock` se inyecta afuera.
- ✔ Un value object solo si valida algo, como `ElectionCalendar`, que exige plazos en orden.
- ✘ Spring, JPA o Jakarta Validation.

La SAGA también es dominio. Que nunca se dé por fallida una ejecución que pudo dejar un lugar ocupado no depende de que alguien lo recuerde: lo impide la clase.

![La SAGA protege su estado](../diagramas/24b-codigo-saga.svg)

**Modelo rico, donde hay algo que proteger.** El DDD táctico se aplica solo donde hay invariantes; donde un caso solo registra o consulta, el dominio es delgado. Estas son las clases y lo que ninguna permite:

| Clase | Servicio | Invariante que protege | Métodos |
|---|---|---|---|
| `VotingTable` | `electoral-api` | Nunca más ocupados que capacidad, ni menos de cero | `reserve`, `release`, `resize` |
| `SeatReservation` | `electoral-api` | Un lugar se libera una sola vez; una reserva liberada no revive | `reserve`, `release`, `releasedBeforeArriving` |
| `Election`, `ElectionCalendar` | `electoral-api` | Solo las transiciones válidas, a su hora; plazos en orden | `schedule`, `open`, `close`, `publish` |
| `ReviewProcess` | `electoral-api` | Observar y rechazar llevan motivo; lo resuelto no se vuelve a revisar | `submit`, `decide`, `resubmit` |
| `EnrollmentSaga` | `enrollment-service` | Con un lugar reservado se compensa, no se falla | `requestSeat`, `complete`, `fail`, `startCompensation`, `expire` |
| `Enrollment` | `enrollment-service` | Habilitado y con 18 años al inicio de la jornada | `request`, `assignTo` |
| `CastBallot` | `voting-service` | Una opción por cargo, y solo de su papeleta | `cast` |
| `ElectionCopy`, `ResultsPublication` | `voting-service` | La fase no retrocede; definitivos después de preliminares | `open`, `close`, `publishPreliminary`, `publishFinal` |
| `Notification`, `RetryPolicy` | `notifications-service` | Terminada, no se vuelve a enviar; máximo de intentos | `markSent`, `markFailedAttempt` |

### 6.5 Puerto · lo que el caso necesita de afuera
![Puerto](../diagramas/25-codigo-puerto.svg)

- ✔ Una interfaz `I<X>Repository` en `core/port/out`, en tipos del dominio.
- ✔ El bloqueo forma parte del nombre: `ForShare`, `ForUpdate`.
- ✘ `Pageable`, SQL o tipos del proveedor.

### 6.6 Adaptador · habla con la base o el proveedor
![Adaptador](../diagramas/26-codigo-adaptador.svg)

- ✔ Implementa el puerto con JPA o `JdbcClient`, con un mapper `final` de métodos `static`.
- ✔ Traduce cada restricción con nombre a una excepción del negocio: la base resuelve la carrera y el adaptador solo la nombra.
- ✘ Reglas de negocio o `@ManyToOne` hacia otro esquema.

### 6.7 Entidad JPA y mapper · la tabla, no el negocio
![Entidad JPA y mapper](../diagramas/26b-codigo-entidad-mapper.svg)

- ✔ La entidad refleja la tabla de su esquema: visibilidad de paquete, constructor `protected` vacío para JPA y `@Getter` sin setters.
- ✔ El mapper es `final` con métodos `static` `toDomain` y `toEntity`: reconstruye los value objects del dominio.
- ✔ Las columnas de otro módulo se guardan como id, nunca como relación.
- ✘ Reglas, `@ManyToOne` hacia otro esquema o entidades que salgan del paquete `infrastructure`.

### 6.8 Contrato, evento y consumidor · lo que cruza un límite
![Contrato, evento y consumidor](../diagramas/27-codigo-contrato.svg)

- ✔ Dentro de un servicio, otro módulo solo importa `core/moduleapi`: interfaces `I<X>` y records.
- ✔ Entre servicios no se comparte ninguna clase: cada uno declara el record con los campos que usa. Agregar un campo no obliga a los demás a actualizarse.
- ✔ Un evento lleva los datos que su consumidor necesita y ninguno más: nunca el CUI.
- ✔ Un solo `<Modulo>Listener` por consumidor, siempre a través de `IncomingEvents`, que descarta repetidos.
- ✘ Tipos de `domain`, entidades o slices de otro módulo.

### 6.9 Cómo se relacionan
Las piezas encajan siempre igual: la petición entra por el Endpoint, el UseCase decide con el dominio y pide lo de afuera por puertos, y solo el contrato y los eventos salen de él.

![Cómo se relacionan las piezas](../diagramas/28-relacion-de-las-piezas.svg)

### 6.10 Nombres y acuerdos de estilo
Con los nombres de esta tabla, el rol de cada clase se reconoce sin abrirla.

| Pieza | Nombre | Ejemplo |
|---|---|---|
| Paquete del slice | nombre del caso en minúsculas | `enrollcitizen`, `castvote` |
| Endpoint, UseCase y tipos | `<Caso>Endpoint`, `<Caso>UseCase`, `<Caso>Command`/`Query`, `<Caso>Result` | `CastVoteEndpoint`, `CastVoteUseCase` |
| Puerto de escritura / de lectura | `I<X>Repository` / `I<X>QueryRepository` | `IEnrollmentRepository`, `IEnrollmentQueryRepository` |
| Adaptadores | `<X>PersistenceAdapter` (JPA), `<X>JdbcAdapter` (JdbcClient), `<X>HttpAdapter` (otro servicio) | `SeatReservationsHttpAdapter` |
| Entidad y mapeo | `<X>JpaEntity` + `<X>PersistenceMapper` (final, métodos static) | `ElectionJpaEntity` |
| Contrato | `I<X>` en `moduleapi`; eventos en pasado | `IElectionGuard`, `ElectionClosed` |
| Consumidores | un `<Modulo>Listener` por módulo | `VotingListener` |

Acuerdos de estilo de todo el código: interfaces solo en puertos y contratos (sin `Impl`), constructores explícitos, Lombok solo `@Getter` y `@Slf4j`, records para Command, Result, contratos y eventos, y una línea al inicio de cada clase con su papel. El código está en inglés; mensajes, comentarios y migraciones, en español. `partidos` y `padron` conservan su nombre porque son términos del proceso electoral guatemalteco. La guía completa está en [`docs/guias/`](../guias/README.md).

### 6.11 Cómo se agrega un caso de uso nuevo
Con las piezas claras, construir un caso nuevo es seguir siempre el mismo orden: primero las preguntas que ubican el caso y después las piezas, de adentro hacia afuera. El detalle está en [slice-y-capas.md](../guias/slice-y-capas.md) y [diseno-con-ddd.md](../guias/diseno-con-ddd.md).

![Cómo se desarrolla un caso de uso nuevo](../diagramas/40-desarrollar-un-slice.svg)

---

## 7. Errores y respuestas
Las excepciones no conocen HTTP: heredan de `shared/errors` y un único `GlobalExceptionHandler` por servicio las traduce a Problem Details con `traceId`. El Gateway responde con la misma forma sus propios errores.

![Excepción y traducción a HTTP](../diagramas/29-codigo-excepcion.svg)

| HTTP | Excepción base | Cuándo |
|---|---|---|
| 400 | `InvalidInputException` | Formato incorrecto (Bean Validation en el Request) |
| 401 | `UnauthenticatedException` | Falta un token válido |
| 403 | `ForbiddenException` | Rol o propietario incorrecto |
| 404 | `NotFoundException` | Recurso inexistente o no visible para quien pregunta |
| 409 | `ConflictException` | Fase o plazo, transición, unicidad, "ya votó" |
| 413 | `PayloadTooLargeException` | Archivo demasiado grande |
| 422 | `BusinessRuleException` | Elegibilidad y reglas: CUI inhabilitado, menor de edad, sin cupo, no empadronado |
| 503 | `ExternalServiceException` | RENAP, el almacenamiento u otro servicio no está disponible |
| 503 | `OperationNotCompletedException` | El empadronamiento no se hizo **y no dejó nada pendiente**. Lleva `requestId` |
| 504 | `OperationPendingException` | El empadronamiento no se hizo **y se está deshaciendo**. Lleva `requestId` para consultarlo |

Dos fronteras deliberadas:
- **409 o 422.** 409 dice "el estado del sistema no lo permite ahora" y 422, "esta persona o este dato no cumple la regla".
- **503 o 504.** Con 503 se puede volver a intentar ya. Con 504 conviene consultar primero cómo terminó la solicitud.

---

## 8. Cómo se prueba
`scripts/test.sh` ejecuta `./mvnw verify` en cada servicio: pruebas, ArchUnit y JaCoCo. Falla si algo no se cumple.

| Servicio | Pruebas | Líneas cubiertas en dominio y casos de uso |
|---|---|---|
| `electoral-api` | 156 | 89.2 % |
| `enrollment-service` | 66 | 97.0 % |
| `voting-service` | 45 | 99.6 % |
| `notifications-service` | 32 | 96.6 % |
| `gateway` | 37 | No aplica: no tiene dominio |
| `discovery-server` | 1 | No aplica |

El mínimo exigido es 50 %. El detalle por clase está en [docs/cobertura](../cobertura/README.md).

| Tipo | Herramientas | Qué cubre |
|---|---|---|
| Unitarias | JUnit 5, Mockito, AssertJ | Dominio y casos de uso sin Spring; cada prueba verifica un resultado o un efecto |
| API | `@WebMvcTest` y MockMvc | Validaciones, códigos HTTP, Problem Details, 401 y 403 |
| Integración | Testcontainers con `postgres:17` y RabbitMQ, Flyway | Flujos contra una base y un broker reales, sin `@Transactional` en la clase |
| Entre servicios | Un `electoral-api` de prueba (`ElectoralApiStub`) que responde, tarda, falla o corta la conexión | Lo que no se puede provocar con el servicio real |
| Arquitectura | ArchUnit | Capas hacia adentro, solo `moduleapi` entre módulos, sin ciclos, `shared` sin depender de módulos |

**Lo que se comprueba entre servicios**

| Garantía | Prueba | Qué demuestra |
|---|---|---|
| SAGA: compensación | `DemoCompensationIntegrationTests.releasesTheSeatInTheSameRequest` | Falla el registro después de reservar: el lugar se libera y la SAGA queda COMPENSADA |
| SAGA: resultado incierto | `EnrollmentIntegrationTests.compensatesWhenTheReservationAnswersTooLate` y `keepsCompensatingUntilElectoralApiReturns` | Responde 504, y la recuperación insiste hasta liberar |
| Compensación idempotente | `SeatReservationIntegrationTests.releasingTwiceFreesOneSeat` | Liberar dos veces libera un lugar |
| Idempotencia de eventos | `NotificationsListenerIntegrationTests.aRepeatedEventProducesOneRecordAndOneEmail` | El mismo evento dos veces deja un registro y un correo |
| Un correo por aviso con varias instancias | `NotificationClaimIntegrationTests.eachNotificationIsClaimedByOnlyOneInstance` | Cuatro instancias a la vez se reparten 40 avisos y ninguno sale dos veces |
| Resiliencia | `SeatReservationsHttpAdapterTests.stopsCallingWithTheCircuitOpenAndRecovers` | Con el circuito abierto deja de llamar, y se recupera |

**Lo que se comprueba dentro de cada servicio**

| Regla | Prueba |
|---|---|
| Cupo concurrente | `SeatReservationIntegrationTests.assignsExactlyTheAvailableSeatsOfOneTable` y `…AcrossSeveralTables`: 50 solicitudes sobre 10 lugares dejan exactamente 10 |
| Papeleta única concurrente | `VotingIntegrationTests.acceptsOneBallotWhenTheSameCitizenVotesTenTimesAtOnce` |
| Restricción de integridad | `PartidosIntegrationTests.protectsNamesAndReleasesRejectedParty` |

**Cobertura.** JaCoCo mide la lógica de negocio: `domain` y `usecases/*/core`, sin controladores, infraestructura, configuración ni DTO. Cada servicio de negocio falla si baja del 50 %.

---

> [← Parte I · El problema y las decisiones](1-problema-y-decisiones.md) · [Índice del manual](../manual-tecnico.md) · [Parte III · El sistema en funcionamiento →](3-sistema-en-funcionamiento.md)
