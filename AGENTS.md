# Sistema electoral (Proyecto 1) — reglas para agentes de código

Backend de un proceso electoral simulado: Java 25, Spring Boot 4.x, Spring MVC, Spring Data JPA + JdbcClient,
PostgreSQL 17 con Flyway, Spring Security con JWT. Monolito modular con Vertical Slice Architecture y REPR
dentro de cada módulo. Paquete raíz: `gt.edu.cunoc.electoral`. Pruebas: `./mvnw test` (Docker encendido:
las de integración usan Testcontainers). Decisiones de arquitectura en `docs/adr/` (ADR-0001 a 0007).
Si una regla de aquí choca con el enunciado del proyecto (`docs/enunciados/`), manda el enunciado: avisar en lugar de elegir.

## Guías (léelas antes de escribir el primer archivo del bloque)
El detalle y las plantillas de cada regla viven en `docs/guias/` (índice en `docs/guias/README.md`): cómo razonar
una decisión y dónde somos flexibles (`criterios-de-arquitectura.md`),
diseño con DDD y glosario (`diseno-con-ddd.md`), slice y capas con plantillas (`slice-y-capas.md`), estilo de código
(`estilo-de-codigo.md`), persistencia y migraciones (`persistencia-y-migraciones.md`), pruebas (`pruebas.md`) y la
checklist para cerrar un bloque (`checklist-de-bloque.md`). Toda PR se revisa con los roles de
`revision-de-pr.md` antes del merge. Arquitectura en `docs/manual-tecnico.md` y `docs/adr/`.

## Módulos y dependencias (A → B = A usa `B.core.moduleapi`)
- `civilregistry` (ACL a RENAP) ← `identity`, `elections`, `partidos`, `padron`.
- `elections` (elección, calendario, transiciones, publicación, centros y mesas) ← `partidos`, `padron`, `voting`, `results`.
- `partidos` (partidos, candidaturas, revisión, archivos) ← `voting`, `notifications`; implementa la SPI `ICandidacyFacts` de `elections`.
- `padron` (empadronamiento y ocupación) ← `voting`, `results`, `notifications`. `voting` (participación, papeleta, escrutinio en conteos) ← `results`.
- `identity` (cuentas, login, JWT) ← `notifications`. `notifications` escucha eventos de `partidos` y `padron`.
- Nadie depende de `results` ni de `notifications`. `shared` no depende de ningún módulo.

## Reglas
1. Un slice por caso de uso: `<modulo>/usecases/<caso>/http` (un solo archivo `<Caso>Endpoint` con Request,
   Response y WebMapper como tipos internos privados) y `<modulo>/usecases/<caso>/core` (Command o Query,
   UseCase, Result y los puertos que solo usa ese caso). `<caso>` es el nombre de sus clases en minúsculas
   (`registerparty` → `RegisterPartyUseCase`). Un slice no llama a otro slice. Nombres de puertos,
   adaptadores, listeners (`<Modulo>Listener`) y piezas de `core`: tabla de `estilo-de-codigo.md`.
2. Lo compartido del módulo vive en `domain` (Java puro), `core/moduleapi` (contrato para otros módulos:
   interfaces `I<X>`, records, enums y eventos propios del contrato, nunca tipos de `domain`), `core/port/out`
   (lo que el módulo necesita de afuera) e `infrastructure/<persistence|renap|email|storage|pdf>`. Los paquetes
   `readmodel`, `event` y `exception` se crean solo cuando hacen falta; nada vacío "por si acaso".
3. Dependencias hacia adentro: `http` → `core` → `domain`; `infrastructure` → `core`, `domain`. El dominio no
   importa Spring, Jakarta Persistence ni Jakarta Validation. El core no conoce HTTP, JPA ni proveedores.
4. Entre módulos solo se importa `<otro>.core.moduleapi`. Sin ciclos. Nunca entidades JPA, repositorios,
   `domain` ni `usecases` ajenos. Una lectura que cruza módulos la sirve su dueño natural; `composition/` solo
   si aparece una lectura sin dueño.
5. Interfaces (prefijo `I`) solo en `port/out` y `moduleapi`. El Endpoint usa la clase del UseCase. Sin `Impl`.
6. El Endpoint solo traduce HTTP. Validación de forma con Bean Validation en el Request (mensaje en español por
   restricción); reglas que dependen de datos o del estado, en el UseCase o el dominio. El actor
   (representante, ciudadano, revisor) sale del token con `Actor.from(authentication)`, nunca del cuerpo.
   Plantillas: `docs/guias/slice-y-capas.md`.
7. El UseCase es `@Service` con un único método público `execute(Command|Query)` → `Result` o readmodel. No usa
   `ResponseEntity`, `HttpStatus`, `MultipartFile` ni entidades JPA. `@Transactional` en `execute` si escribe.
   Si el caso llama a RENAP o sube archivos: sin `@Transactional`; `guard.check(...)` → RENAP o subida →
   `transactionTemplate.execute(...)` con `guard.lockAndCheck(...)` y las escrituras.
8. Dominio separado de la entidad JPA en **todos** los módulos (`<X>JpaEntity` + `<X>PersistenceMapper`
   `final` con métodos `static`). Comportamiento rico donde hay invariantes (`Election`, `ReviewProcess`
   compuesto por `Party` y `Candidacy`, `CastBallot`): métodos con nombre de negocio, sin setters. Estados como
   `enum` en español (`CONFIGURACION`, `PENDIENTE`…); transiciones como métodos que lanzan excepción si no
   aplican. Value objects solo si validan algo (`Cui`, `MunicipalityCode`, `ElectionCalendar`).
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
    | 503 | RENAP o almacenamiento no disponible |

11. Persistencia (detalle en `docs/guias/persistencia-y-migraciones.md`): un esquema por módulo; sin FK, JOIN ni
    `@ManyToOne` entre esquemas (solo ids). JPA para escribir agregados; `JdbcClient` con parámetros con nombre para
    lecturas y SQL específico. Restricciones con nombre (`pk_`, `uk_`, `ck_`, `ix_`). Flyway
    `V<n>__<descripcion>.sql`, nunca editar una aplicada, `ddl-auto=validate`. Datos demo solo en `db/demo` con el
    perfil `demo`.
12. Concurrencia (no cambiar sin ADR): cupo con `UPDATE ... SET occupied = occupied + 1 WHERE id = :id AND
    occupied < capacity` sobre las mesas candidatas en orden; papeleta única por la PK de participación y la
    misma transacción; `lockAndCheck` toma `FOR SHARE` sobre la elección y las transiciones `FOR UPDATE`.
    Nada de "consultar y luego guardar" sin protección, ni `synchronized`.
13. **Secreto del voto (no negociable):** participación y papeleta sin vínculo y sin hora; papeleta con
    `UUID.randomUUID()` (nunca v7 ni IDENTITY); votar no publica eventos ni envía correos y responde 201 sin
    `Location` ni id; en `voting` no se registran ciudadano, id de papeleta ni selecciones; al cerrar, las
    papeletas se reescriben en orden aleatorio antes de entregar conteos; `voting` solo expone conteos.
14. Una transacción por módulo. Entre módulos: llamada a `moduleapi` para decidir; para reaccionar (programar,
    cerrar, correos) `@TransactionalEventListener` (AFTER_COMMIT) + `REQUIRES_NEW`. Las reacciones son
    idempotentes (`ON CONFLICT DO NOTHING`, marcas por elección) y, si faltan al usarse, el módulo las completa
    (`ensure…`). Nadie escribe en el esquema de otro módulo. Un fallo de correo queda FALLIDA sin revertir nada.
15. Servicios externos solo detrás de su puerto: `ICitizenRegistry`/`ITerritoryCatalog` (RENAP: token en
    caché, `QUERY` con el CUI en el cuerpo, timeouts configurables, fallo → 503), `IEmailSender` (SMTP a
    Mailpit), `IFileStorage` (S3 a SeaweedFS). Ningún adaptador de consola o simulado fuera de las pruebas.
16. Archivos: `multipart/form-data`; tipo real por firma (PNG, JPEG, PDF), tamaño (2 MB / 5 MB) y autorización;
    key generada por el servidor; descarga solo por la ruta del recurso; nada en el disco del backend.
17. Seguridad: JWT HS256 sin estado, BCrypt. Rol de cada operación con `@PreAuthorize` en su Endpoint (el slice
    queda completo en su carpeta); `SecurityConfig` solo declara las rutas públicas, mínimas. Dueño del recurso
    en el UseCase. 401/403 con la misma estructura de Problem Details. Listados anónimos solo APROBADO y sin
    CUI ni fecha de nacimiento.
18. Secretos y configuración por variables de entorno o `.env` (ignorado); `.env.example` con valores
    ficticios. La app no arranca sin `JWT_SECRET` (≥ 32 bytes). Nunca secretos en código, Compose, pruebas,
    colecciones `.http` ni imagen.
19. Logs SLF4J en texto legible, a stdout, con `traceId`; `info` hechos de negocio, `warn` fallos tolerados,
    `error` solo lo inesperado (un 422 no es error). Nunca contraseñas, tokens, cuerpos completos ni datos del
    voto. `show-sql=false`.
20. Paginación `page`/`size` (tope 100)/`sort` (lista permitida, desempate por `id`); `Pageable` solo en el
    adaptador. Rutas `/api/v1/...`; la elección se identifica por su código.
21. Pruebas: unitarias de dominio y UseCase sin Spring (JUnit 5, AssertJ, Mockito), cada una verifica un
    resultado o efecto; API con `@WebMvcTest` (validación, errores, 401/403); integración con Testcontainers
    (`postgres:17`, `@ServiceConnection`, sin `@Transactional` en la clase): cupo concurrente, papeleta única
    concurrente, restricción por nombre, programar y cerrar (reacción normal, repetida y perdida). ArchUnit protege
    las reglas 3, 4 y "`shared` no depende de módulos". JaCoCo ≥ 50 % en `domain` y `usecases/*/core`. Detalle,
    plantilla de concurrencia y `TestTokens`: `docs/guias/pruebas.md`.
22. Código: nombres que se explican solos (código en inglés; mensajes, comentarios y migraciones en español;
    `partidos` y `padron` en español); guard clauses en lugar de `if/else` anidados; métodos cortos con un
    propósito; una línea al inicio de cada clase con comportamiento que diga su papel y, dentro, comentarios
    solo para el porqué, cortos y sin punto final. Sencillez primero: cada `UseCase` se lee de arriba abajo con su
    propia lógica (sin servicios "comunes" que hagan el trabajo de varios casos), sin `null` como bandera y sin
    `Object` en firmas.
    OpenAPI con `@Operation`, `@Schema` y ejemplos en cada Endpoint.
    Constructores explícitos (como el repositorio de referencia); Lombok solo `@Getter` y `@Slf4j`; records para
    Command, Query, Result, VO, contratos y eventos. Visibilidad mínima: Endpoints, JpaEntity y adaptadores
    package-private. Detalle: `docs/guias/estilo-de-codigo.md`.

## Forma de trabajo
- Hacer solo el paso pedido; si algo queda fuera, mencionarlo al final en lugar de hacerlo.
- Antes de entregar: recorrer `docs/guias/checklist-de-bloque.md`, ejecutar `./mvnw verify`, listar los archivos
  creados, modificados y eliminados, e indicar cualquier desviación de estas reglas.
- Si aparece una práctica o un término nuevo, se agrega a la guía que corresponde en el mismo PR.
- Comandos del día a día en `scripts/` (cortos, uno por tarea) y colección de Postman en `postman/`: si un bloque
  agrega endpoints, agrega también sus peticiones a la colección con los casos del enunciado.
- Git: `main` guarda solo entregas y `develop` integra el trabajo. Cada avance nace de `develop` actualizado en
  una rama `feat/bN-<tema>` (o `fix/...`, `docs/...`, `chore/...`) y vuelve por PR hacia `develop`; fusionado
  el PR, la rama se cierra. `develop` pasa a `main` por PR al cerrar una entrega. Nunca commits directos en
  `main` ni en `develop`. Mensajes convencionales (`feat(partidos): ...`). Autor: la cuenta del dueño del
  repositorio, sin coautores ni menciones a asistentes de IA en commits ni PR. El merge lo hace el dueño.
