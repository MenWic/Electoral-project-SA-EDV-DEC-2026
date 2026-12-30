# Sistema electoral — reglas para agentes de código

Backend de un proceso electoral simulado: Java 25, Spring Boot 4.x, Spring MVC, Spring Data JPA + JdbcClient,
PostgreSQL 17 con Flyway, Spring Security con JWT, Spring Cloud (Gateway y Eureka) y RabbitMQ. Un monolito modular y
tres servicios extraídos de él, todos con Vertical Slice Architecture y REPR dentro de cada módulo. Paquete raíz en
todos: `gt.edu.cunoc.electoral`. Pruebas: `./mvnw test` dentro de la carpeta del servicio (Docker encendido: las de
integración usan Testcontainers). Decisiones de arquitectura en `docs/adr/`: 0001 a 0008 son del monolito modular
(versión 1.0.0), no se editan y rigen dentro de él salvo lo que indica el índice; desde la 0009 son de los servicios,
muestran solo la decisión vigente y se corrigen en su mismo archivo.
Si una regla de aquí choca con los requisitos del proyecto (`docs/enunciados/`), mandan los requisitos: avisar en lugar
de elegir. Los del primer documento siguen vigentes en lo que el segundo no modifica.

**Extracción.** El sistema funciona al cerrar cada bloque. Un módulo que sale del monolito se muda completo en un solo
bloque, con su base, sus eventos y su ruta; nunca a medias.

**Prioridades al decidir.** Anonimato del votante, después seguridad, después practicidad. Ante un fallo se mantiene la
funcionalidad que se pueda; si compromete el anonimato o la seguridad, se rechaza.

## Guías (léelas antes de escribir el primer archivo del bloque)
El detalle y las plantillas de cada regla viven en `docs/guias/` (índice en `docs/guias/README.md`): cómo razonar una
decisión y dónde somos flexibles (`criterios-de-arquitectura.md`), diseño con DDD y glosario (`diseno-con-ddd.md`),
slice y capas con plantillas (`slice-y-capas.md`), estilo de código (`estilo-de-codigo.md`), persistencia y migraciones
(`persistencia-y-migraciones.md`), pruebas (`pruebas.md`), qué contiene cada servicio y cómo extraerlo (`servicios.md`),
llamadas HTTP (`llamadas-entre-servicios.md`), mensajería (`eventos-entre-servicios.md`) y la checklist para cerrar un
bloque (`checklist-de-bloque.md`). Toda PR se revisa con los roles de `revision-de-pr.md` antes del merge. Arquitectura
en `docs/manual-tecnico.md` y `docs/adr/`.

## Servicios y módulos (detalle en `docs/guias/servicios.md`)
| Carpeta | Módulos | Es dueño de |
|---|---|---|
| `electoral-api` (monolito) | `identity`, `elections`, `partidos`, `civilregistry` | Cuentas, elecciones, centros, mesas y su ocupación, partidos, candidaturas |
| `enrollment-service` | `padron`, `civilregistry` (solo consulta de ciudadanos) | Padrón y ejecuciones de la SAGA |
| `voting-service` | `voting`, que absorbe `results` | Participación, papeletas, escrutinio y publicación |
| `notifications-service` | `notifications` | Notificaciones y contactos |
| `gateway`, `discovery-server` | Sin negocio | Nada |

- Dentro del monolito (A ← B = B usa `A.core.moduleapi`): `civilregistry` ← `identity`, `elections`, `partidos`;
  `elections` ← `partidos`, que implementa su SPI `ICandidacyFacts`.
- Entre servicios: HTTP solo de `enrollment-service` a `electoral-api` (reservar, liberar y consultar ocupación). Todo
  lo demás viaja por eventos. Una relación HTTP nueva necesita ADR.
- `shared` no depende de ningún módulo y cada servicio tiene su copia.

## Reglas
1. Un slice por caso de uso: `<modulo>/usecases/<caso>/http` (un solo archivo `<Caso>Endpoint` con Request,
   Response y WebMapper como tipos internos privados) y `<modulo>/usecases/<caso>/core` (Command o Query,
   UseCase, Result y los puertos que solo usa ese caso). `<caso>` es el nombre de sus clases en minúsculas
   (`registerparty` → `RegisterPartyUseCase`). Un slice no llama a otro slice. Nombres de puertos,
   adaptadores, listeners (`<Modulo>Listener`) y piezas de `core`: tabla de `estilo-de-codigo.md`.
2. Lo compartido del módulo vive en `domain` (Java puro), `core/moduleapi` (contrato para otros módulos: interfaces
   `I<X>`, records, enums y eventos propios del contrato, nunca tipos de `domain`), `core/port/out` (lo que el módulo
   necesita de afuera) e `infrastructure/<persistence|renap|email|storage|pdf|http|messaging>`. Los paquetes
   `readmodel`, `event` y `exception` se crean solo cuando hacen falta; nada vacío "por si acaso".
3. Dependencias hacia adentro: `http` → `core` → `domain`; `infrastructure` → `core`, `domain`. El dominio no
   importa Spring, Jakarta Persistence ni Jakarta Validation. El core no conoce HTTP, JPA ni proveedores.
4. Entre módulos solo se importa `<otro>.core.moduleapi`. Sin ciclos. Nunca entidades JPA, repositorios,
   `domain` ni `usecases` ajenos. Una lectura que cruza módulos la sirve su dueño natural; `composition/` solo
   si aparece una lectura sin dueño. Entre servicios no se importa nada: reglas 23 a 28.
5. Interfaces (prefijo `I`) solo en `port/out` y `moduleapi`. El Endpoint usa la clase del UseCase. Sin `Impl`.
6. El Endpoint solo traduce HTTP. Validación de forma con Bean Validation en el Request (mensaje en español por
   restricción); reglas que dependen de datos o del estado, en el UseCase o el dominio. El actor
   (representante, ciudadano, revisor) sale del token con `Actor.from(authentication)`, nunca del cuerpo.
   Plantillas: `docs/guias/slice-y-capas.md`.
7. El UseCase es `@Service` con un único método público `execute(Command|Query)` → `Result` o readmodel. No usa
   `ResponseEntity`, `HttpStatus`, `MultipartFile` ni entidades JPA. `@Transactional` en `execute` si escribe.
   Si el caso llama a RENAP o sube archivos: sin `@Transactional`; `guard.check(...)` → RENAP o subida →
   `transactionTemplate.execute(...)` con `guard.lockAndCheck(...)` y las escrituras.
8. Dominio separado de la entidad JPA en **todos** los módulos (`<X>JpaEntity` + `<X>PersistenceMapper` `final` con
   métodos `static`). Comportamiento rico donde hay invariantes (`Election`, `ReviewProcess` compuesto por `Party` y
   `Candidacy`, `CastBallot`, `VotingTable`, `EnrollmentSaga`, `Notification`; en esos seis es obligatorio):
   métodos con nombre de negocio, sin setters. Estados como `enum` en español (`CONFIGURACION`, `PENDIENTE`…);
   transiciones como métodos que lanzan excepción si no aplican. Value objects solo si validan algo (`Cui`,
   `MunicipalityCode`, `ElectionCalendar`): el dominio los recibe ya construidos y el texto se convierte en el UseCase o
   el mapper; su `FORMAT` es la única expresión del formato y la usa el `@Pattern` del Request.
9. Tiempo: `Clock` inyectado; `now` se pasa al dominio. Una operación con límite vale si `now < límite`; venció
   si `now >= límite`. Edad: `birthDate.plusYears(18)` no posterior a la fecha local (`America/Guatemala`) del
   inicio de la jornada. Ambas reglas existen en un solo lugar.
10. Errores: excepciones sin HTTP que heredan de `shared/errors` (`InvalidInputException` 400,
    `NotFoundException` 404, `ConflictException` 409, `BusinessRuleException` 422, `ExternalServiceException`
    503). Un único `GlobalExceptionHandler` con `ProblemDetail` y `traceId`. 409 = conflicto con el estado
    (fase o plazo, transición, unicidad, "ya votó"); 422 = elegibilidad y reglas (CUI inexistente o
    inhabilitado, menor de edad, sin cupo, no empadronado). Los 500 no muestran el mensaje ni el stack.

    | HTTP | Motivo |
    |---|---|
    | 400 | Formato incorrecto |
    | 401 | Falta autenticación válida |
    | 403 | Rol o propietario incorrecto |
    | 404 | Recurso inexistente o no visible |
    | 409 | Fase, plazo, transición, edición fuera de OBSERVADO o unicidad |
    | 413 | Archivo demasiado grande |
    | 422 | Elegibilidad, municipio inválido o sin centros, representante postulado, partido sin aprobar o tipo no permitido |
    | 503 | RENAP, almacenamiento u otro servicio no disponible, circuito abierto o SAGA compensada |
    | 504 | La reserva no respondió y se está compensando; incluye el id para consultar la SAGA |

11. Persistencia (detalle en `docs/guias/persistencia-y-migraciones.md`): una base por servicio, con usuario y Flyway
    propios, y dentro un esquema por módulo; sin FK, JOIN ni `@ManyToOne` entre esquemas (solo ids). JPA para escribir
    agregados; `JdbcClient` con parámetros con nombre para lecturas y SQL específico. Restricciones con nombre (`pk_`,
    `uk_`, `ck_`, `ix_`). Flyway `V<n>__<descripcion>.sql`, nunca editar una aplicada, `ddl-auto=validate`. Datos demo
    solo en `db/demo` con el perfil `demo`.
12. Concurrencia (no cambiar sin ADR): reservar un lugar bloquea **una sola mesa** `FOR NO KEY UPDATE`, nunca el
    municipio;
    `VotingTable` decide y `CHECK (occupied <= capacity)` lo respalda; si se llenó, se prueba la siguiente en otra
    transacción corta. Reservar y liberar son idempotentes por el id de la SAGA. Papeleta única por la PK de
    participación y la misma transacción. En el monolito, `lockAndCheck` toma `FOR SHARE` sobre la elección y las
    transiciones un bloqueo exclusivo; en votación ocurre igual sobre su copia local: votar la comparte y procesar el
    cierre la toma en exclusiva. Un bloqueo nunca cruza servicios. Pasos en el ADR-0014 y en `docs/guias/persistencia-y-migraciones.md`.
    Nada de "consultar y luego guardar" sin protección, ni `synchronized`.
13. **Secreto del voto (no negociable):** participación y papeleta sin vínculo y sin hora; papeleta con
    `UUID.randomUUID()` (nunca v7 ni IDENTITY); votar no publica eventos, no escribe en el Outbox ni envía correos, y
    responde 201 sin `Location` ni id; en `voting` no se registran ciudadano, id de papeleta, selecciones ni que se
    aceptó una papeleta (tampoco en el log de acceso); al cerrar, las papeletas se reescriben en orden aleatorio antes
    de entregar conteos; `voting` solo expone conteos. La copia del padrón en votación no lleva CUI.
14. Una transacción por módulo. Entre módulos del mismo servicio: llamada a `moduleapi` para decidir. Las reacciones a
    un cambio ya confirmado (programar, abrir, cerrar) cruzan servicios y llegan por evento: reglas 23 a 28. Nadie
    escribe en el esquema de otro módulo. Un fallo de correo no revierte nada: se reintenta con espera creciente y,
    agotados los intentos, queda FALLIDA.
15. Servicios externos solo detrás de su puerto: `ICitizenRegistry`/`ITerritoryCatalog` (RENAP: token en
    caché, `QUERY` con el CUI en el cuerpo, timeouts configurables, fallo → 503), `IEmailSender` (SMTP a
    Mailpit), `IFileStorage` (S3 a SeaweedFS). Ningún adaptador de consola o simulado fuera de las pruebas.
16. Archivos: `multipart/form-data`; tipo real por firma (PNG, JPEG, PDF), tamaño (2 MB / 5 MB) y autorización;
    key generada por el servidor; descarga solo por la ruta del recurso; nada en el disco del backend.
17. Seguridad: JWT HS256 sin estado, BCrypt. Cada servicio valida por sí mismo el token y el rol, aunque el Gateway ya
    lo haya hecho; las rutas de usuario exigen un rol de usuario, no solo estar autenticado. Rol de cada operación con
    `@PreAuthorize` en su Endpoint (el slice queda completo en su carpeta); `SecurityConfig` solo declara las rutas
    públicas, mínimas. Dueño del recurso en el UseCase. 401/403 con la misma estructura de Problem Details. Listados
    anónimos solo APROBADO y sin CUI ni fecha de nacimiento.
18. Secretos y configuración por variables de entorno o `.env` (ignorado); `.env.example` con valores ficticios. Cada
    servicio recibe solo los secretos que usa. La app no arranca sin `JWT_SECRET` (≥ 32 bytes). Nunca secretos en
    código, Compose, pruebas, colecciones `.http` ni imagen.
19. Logs SLF4J en JSON en todos los servicios, a stdout, con `traceId`: lo crea el Gateway, que descarta el del cliente,
    y viaja en `X-Trace-Id` y en los mensajes; `info` hechos de negocio, `warn` fallos tolerados, `error` solo lo
    inesperado (un 422 no es error). Nunca contraseñas, tokens, cuerpos completos ni datos del voto; de una violación de
    la base, solo el nombre de la restricción. `show-sql=false`.
20. Paginación `page`/`size` (tope 100)/`sort` (lista permitida, desempate por `id`); `Pageable` solo en el
    adaptador. Rutas `/api/v1/...`; la elección se identifica por su código.
21. Pruebas: unitarias de dominio y UseCase sin Spring (JUnit 5, AssertJ, Mockito), cada una verifica un resultado o
    efecto; API con `@WebMvcTest` (validación, errores, 401/403); integración con Testcontainers (`postgres:17`,
    `@ServiceConnection`, sin `@Transactional` en la clase): cupo concurrente, papeleta única concurrente, restricción
    por nombre, SAGA compensada, evento repetido y RabbitMQ caído; resiliencia con el destino lento y el circuito
    abierto. ArchUnit, en cada servicio, protege las reglas 3, 4 y "`shared` no depende de módulos". JaCoCo ≥ 50 % en
    `domain` y `usecases/*/core`. Detalle, plantilla de concurrencia y `TestTokens`: `docs/guias/pruebas.md`.
22. Código: nombres que se explican solos (código en inglés; mensajes, comentarios y migraciones en español;
    `partidos` y `padron` en español); guard clauses en lugar de `if/else` anidados; métodos cortos con un
    propósito; una línea al inicio de cada clase con comportamiento que diga su papel y, dentro, comentarios
    solo para el porqué, cortos y sin punto final. Sencillez primero: cada `UseCase` se lee de arriba abajo con su
    propia lógica (sin servicios "comunes" que hagan el trabajo de varios casos), sin `null` como bandera y sin
    `Object` en firmas.
    OpenAPI con `@Operation`, `@Parameter`, `@Schema` y ejemplos en cada Endpoint; tras cambiar un contrato,
    `scripts/openapi.sh`.
    Constructores explícitos (como el repositorio de referencia); Lombok solo `@Getter` y `@Slf4j`; records para
    Command, Query, Result, VO, contratos y eventos. Visibilidad mínima: Endpoints, JpaEntity y adaptadores
    package-private. Detalle: `docs/guias/estilo-de-codigo.md`.

### Entre servicios
23. **Pedir algo que se decide ahora va por HTTP; avisar algo que ya pasó va por evento.** Una solicitud nunca se encola:
    si el destino no está, 503. Ningún servicio lee ni escribe la base de otro; lo que necesita seguido lo guarda como
    copia local alimentada por eventos. Votar no llama a nadie.
24. Llamada HTTP (`docs/guias/llamadas-entre-servicios.md`): puerto en `core/port/out` y adaptador en
    `infrastructure/http`, directa y por nombre lógico de Eureka, sin host ni puerto. Siempre con tiempo máximo y fuera
    de la transacción. Se reintentan solo 503, tiempo agotado o conexión rechazada, y solo si la operación es
    idempotente; los reintentos propios del cliente HTTP van desactivados. Circuit Breaker al reservar; si falta la
    ocupación, el reporte lo declara y no inventa el dato. Todo límite (conexiones, tiempos, intentos) es una propiedad
    ajustable por entorno, reunida en la sección de límites de su servicio, con su porqué al lado y en el manual.
25. `/internal/v1/**` solo acepta el rol `SERVICE` del servicio autorizado y no tiene ruta en el Gateway. Quien llama
    firma un token de un minuto con una clave propia, distinta de `JWT_SECRET`. Las rutas de usuario rechazan ese token.
    Las internas también se documentan en OpenAPI.
26. Eventos (`docs/guias/eventos-entre-servicios.md`): se guardan en `outbox_events` en la transacción del cambio; ningún
    caso de uso habla con RabbitMQ. El consumidor registra el `eventId` y aplica el efecto en una sola transacción, sin
    HTTP ni correo dentro. Llevan solo lo que el consumidor necesita: nunca CUI, correo (salvo `CuentaRegistrada`),
    selecciones ni quién originó la acción.
27. SAGA solo en el empadronamiento, según el ADR-0010: estado guardado en cada paso y «reserva intentada» antes del
    primer envío; ante un resultado incierto se compensa; la tarea de recuperación compensa y nunca continúa. Los fallos
    provocados existen solo en el perfil `demo`.
28. El Gateway valida el token y enruta por nombre lógico; sin reglas de negocio ni de rol. Salud: la base y RabbitMQ
    donde aplique, nunca otro servicio, y sin que Eureka retire la instancia porque RabbitMQ esté caído.

## Forma de trabajo
- Hacer solo el paso pedido; si algo queda fuera, mencionarlo al final en lugar de hacerlo.
- Antes de entregar: recorrer `docs/guias/checklist-de-bloque.md`, ejecutar `./mvnw verify` en cada servicio tocado,
  listar los archivos creados, modificados y eliminados, e indicar cualquier desviación de estas reglas.
- Si aparece una práctica o un término nuevo, se agrega a la guía que corresponde en el mismo PR.
- Comandos del día a día en `scripts/` (cortos, uno por tarea) y colección de Postman en `postman/`: si un bloque
  agrega endpoints, agrega también sus peticiones a la colección con sus casos negativos.
- Git: `main` guarda solo entregas y `develop` integra el trabajo. Cada avance nace de `develop` actualizado en
  una rama `feat/cN-<tema>` (o `fix/...`, `docs/...`, `chore/...`) y vuelve por PR hacia `develop`; fusionado
  el PR, la rama se cierra. `develop` pasa a `main` por PR al cerrar una entrega. Nunca commits directos en
  `main` ni en `develop`. Mensajes convencionales (`feat(partidos): ...`). Autor: la cuenta del dueño del
  repositorio, sin coautores ni menciones a asistentes de IA en commits ni PR. El merge lo hace el dueño.
- Commits, PR y comentarios hablan del sistema: qué cambia, por qué, cómo se comprueba y qué límites tiene. Nunca del
  proceso de trabajo (`docs/guias/revision-de-pr.md`, sección 5).
- La documentación presenta el sistema como es y razona sus decisiones por lo que ganan y lo que cuestan, no por quién las
  pidió ni por el camino recorrido. Lo que no está construido se presenta como propuesta. Guía: `docs/guias/documentacion.md`.
