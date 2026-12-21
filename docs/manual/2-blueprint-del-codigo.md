# Parte II · El blueprint del código

> [← Parte I · El problema y las decisiones](1-problema-y-decisiones.md) · [Índice del manual](../manual-tecnico.md) · [Parte III · El sistema en funcionamiento →](3-sistema-en-funcionamiento.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - **Todos los casos de uso se construyen igual**: un slice por operación (VSA + REPR), con las dependencias apuntando hacia adentro.
> - Cada pieza tiene **una sola responsabilidad**: el Endpoint traduce HTTP, el UseCase orquesta, el dominio decide y el adaptador habla con afuera.
> - Las reglas se **comprueban solas**: ArchUnit vigila los límites y `./mvnw verify` corre 154 pruebas con 90,6 % de cobertura.

Esta parte enseña a leer y a escribir el código. Empieza por el mapa: dónde está cada cosa en el repositorio y cómo se ve un módulo completo por dentro.

![Cómo está organizado el repositorio](../diagramas/38-mapa-del-repositorio.svg)

![Un módulo completo](../diagramas/39-mapa-de-un-modulo.svg)

El mismo orden, visto como componentes (C4 nivel 3) en `padron`: quién llama a quién dentro del módulo, qué puertos implementa la infraestructura y qué contrato ven los demás módulos.

![C4 · Componentes del módulo padron](../diagramas/arquitectura/04-componentes-padron.svg)

Los colores son los mismos en todo el blueprint: azul para HTTP, verde para el núcleo del caso, amarillo para el dominio, gris para la infraestructura y violeta para el contrato que ven otros módulos.

## 5. Un caso de uso de punta a punta
Todos los módulos se construyen igual, así que quien entiende un caso de uso entiende todos. La figura recorre el empadronamiento en el orden en que conviene leerlo en el IDE: los números siguen el camino de la petición, desde el Endpoint hasta el error que vuelve al cliente.

![Un caso de uso de punta a punta](../diagramas/10-anatomia-de-un-slice.svg)

Cualquier módulo sigue esta plantilla:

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

**Por qué así.** El slice reúne todo lo de un caso en una carpeta (VSA) y el Endpoint expone una sola operación (REPR). Cambiar una funcionalidad no obliga a tocar capas lejanas. Las dependencias apuntan hacia adentro: el dominio no conoce Spring ni la base, y por eso se prueba sin levantar nada. Un módulo nunca importa el dominio de otro, porque esa dependencia impediría separarlo en el Proyecto 2.

---

## 6. Qué hace cada pieza
Cada pieza se muestra con código real del módulo `elections` y, debajo, lo que debe y lo que no debe tener. Sirven de plantilla: un caso de uso nuevo se parece a estas clases.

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
- ✔ `@Transactional` si escribe. Si llama a RENAP o sube archivos: `guard.check`, después la llamada y al final `transactionTemplate` con las escrituras.
- ✔ Comprueba el dueño del recurso y publica los eventos del caso.
- ✘ `ResponseEntity`, `HttpStatus`, `MultipartFile`, entidades JPA o servicios comunes que hagan el trabajo de varios casos.

### 6.4 Dominio · las reglas viven aquí
![Dominio](../diagramas/24-codigo-dominio.svg)

- ✔ Java puro, con métodos que se llaman como la acción del negocio y sin setters.
- ✔ Los estados son `enum` en español y la transición que no aplica lanza una excepción.
- ✔ Recibe `now` como parámetro: el `Clock` se inyecta afuera.
- ✔ Un value object solo si valida algo, como `ElectionCalendar`, que exige plazos en orden.
- ✘ Spring, JPA o Jakarta Validation.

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

### 6.8 Contrato y reacción · lo único que cruza entre módulos
![Contrato y reacción](../diagramas/27-codigo-contrato.svg)

- ✔ Otro módulo solo importa `core/moduleapi`: interfaces `I<X>`, records y eventos en pasado.
- ✔ Los eventos llevan solo ids; quien reacciona consulta lo que necesita.
- ✔ Un `<Modulo>Listener` por módulo, después del commit y en su propia transacción, que delega en un `ensure…` idempotente.
- ✘ Tipos de `domain`, entidades o slices de otro módulo.

### 6.9 Cómo se relacionan
Las piezas encajan siempre igual: la petición entra por el Endpoint, el UseCase decide con el dominio y pide lo de afuera por puertos, y solo el contrato y los eventos salen del módulo.

![Cómo se relacionan las piezas](../diagramas/28-relacion-de-las-piezas.svg)

### 6.10 Nombres y acuerdos de estilo
Con los nombres de esta tabla, el rol de cada clase se reconoce sin abrirla.

| Pieza | Nombre | Ejemplo |
|---|---|---|
| Paquete del slice | nombre del caso en minúsculas | `enrollcitizen`, `castvote` |
| Endpoint, UseCase y tipos | `<Caso>Endpoint`, `<Caso>UseCase`, `<Caso>Command`/`Query`, `<Caso>Result` | `CastVoteEndpoint`, `CastVoteUseCase` |
| Puerto de escritura / de lectura | `I<X>Repository` / `I<X>QueryRepository` | `IEnrollmentRepository`, `IEnrollmentQueryRepository` |
| Adaptadores | `<X>PersistenceAdapter` (JPA), `<X>QueryJdbcAdapter` o `<X>JdbcAdapter` (JdbcClient) | `TableSeatJdbcAdapter` |
| Entidad y mapeo | `<X>JpaEntity` + `<X>PersistenceMapper` (final, métodos static) | `ElectionJpaEntity` |
| Contrato | `I<X>` en `moduleapi`; eventos en pasado | `IBallotTally`, `ElectionClosed` |
| Reacciones | un `<Modulo>Listener` por módulo | `VotingListener` |

Acuerdos de estilo de todo el código: interfaces solo en puertos y contratos (sin `Impl`), constructores explícitos, Lombok solo `@Getter` y `@Slf4j`, records para Command, Result, contratos y eventos, y una línea al inicio de cada clase con su papel. El código está en inglés; mensajes, comentarios y migraciones, en español. `partidos` y `padron` conservan su nombre porque son términos del proceso electoral guatemalteco. La guía completa está en [`docs/guias/`](../guias/README.md).


### 6.11 Cómo se agrega un caso de uso nuevo
Con las piezas claras, construir un caso nuevo es seguir siempre el mismo orden: primero las preguntas que ubican el caso y después las piezas, de adentro hacia afuera. El detalle está en [slice-y-capas.md](../guias/slice-y-capas.md) y [diseno-con-ddd.md](../guias/diseno-con-ddd.md).

![Cómo se desarrolla un caso de uso nuevo](../diagramas/40-desarrollar-un-slice.svg)

---

## 7. Errores y respuestas
Las excepciones no conocen HTTP: heredan de `shared/errors` y un único `GlobalExceptionHandler` las traduce a Problem Details con `traceId`.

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
| 503 | `ExternalServiceException` | RENAP o almacenamiento no disponible |

La frontera entre 409 y 422 es deliberada: 409 dice "el estado del sistema no lo permite ahora" y 422 dice "esta persona o este dato no cumple la regla".

---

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

**Cobertura.** JaCoCo mide la lógica de negocio que define el enunciado: `domain` y `usecases/*/core`, sin controladores, infraestructura, configuración ni DTO. Resultado de la entrega: **90,6 % de líneas** (mínimo 50 %). Reporte en [`docs/cobertura/index.html`](../cobertura/index.html).

---

> [← Parte I · El problema y las decisiones](1-problema-y-decisiones.md) · [Índice del manual](../manual-tecnico.md) · [Parte III · El sistema en funcionamiento →](3-sistema-en-funcionamiento.md)
