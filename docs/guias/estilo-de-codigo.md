# Estilo de código

Modelo visual: el repositorio de referencia `banking-api-pre-developed`. Si dudas cómo se ve algo, imita la plantilla de
[slice-y-capas.md](slice-y-capas.md) antes de inventar.

## 0. Sencillez primero
El código se escribe para que otro dev lo lea una vez y lo entienda, como si lo hubiera escrito a mano.
- Cada caso de uso lee de arriba abajo en su `UseCase`: validar, consultar, decidir, guardar. Si dos casos se
  parecen, se repiten las pocas líneas antes de crear una clase "común" que los mezcle.
- Una clase compartida del módulo (`<modulo>/core/<X>`) solo para una pieza con nombre propio y una sola
  responsabilidad (`ElectionGuard`, `FileUploads`); nunca un servicio que hace el trabajo de varios casos.
- Sin `null` como bandera de comportamiento (`id == null ? crear : corregir`): dos métodos con nombre.
- Sin `Object`, `Map<String, Object>` ni tipos genéricos de relleno en firmas: un record por respuesta.
- Ternarios solo de una línea y sin anidar; si no cabe, `if` con retorno temprano.
- Ante la duda entre "más flexible" y "más claro", se elige más claro.

## 1. Idioma
- Código (clases, métodos, variables, rutas, campos JSON) en **inglés**.
- En **español**: mensajes al usuario (`detail`, validaciones), comentarios, logs, migraciones, estados (`enum`) y los módulos `partidos` y `padron`.

## 2. Nombres
| Elemento | Forma | Ejemplo |
|---|---|---|
| Caso de uso (paquete) | el nombre de sus clases en minúsculas, sin separadores: del paquete se deduce la clase y al revés | `usecases/registerparty` → `RegisterPartyUseCase`, `usecases/getmyballot` → `GetMyBallotUseCase` |
| Clases del slice | `<Verbo><Sustantivo>` + sufijo | `RegisterPartyCommand`, `RegisterPartyUseCase`, `RegisterPartyResult`, `RegisterPartyEndpoint` |
| Consultas | `<Get/List/Find...>Query` y resultado o readmodel | `ListApprovedPartiesQuery`, `PartyDetails` |
| Interfaces | prefijo `I`, solo en `port/out` y `moduleapi` | `IPartyRepository`, `IElectionGuard` |
| Puertos de datos | `I<X>Repository` para el agregado o la tabla; `I<X>QueryRepository` para lecturas armadas (readmodels) | `IPartyRepository`, `IRequestQueryRepository` |
| Adaptadores de datos | JPA: `<X>PersistenceAdapter`; `JdbcClient`: `<X>JdbcAdapter`; lecturas armadas: `<X>QueryJdbcAdapter` | `PartyPersistenceAdapter`, `CastBallotJdbcAdapter`, `EnrollmentQueryJdbcAdapter` |
| Otros adaptadores | tecnología + rol | `RenapCitizenRegistry`, `S3FileStorage`, `SmtpEmailSender`, `OpenPdfResultsRenderer` |
| Llamada a otro servicio | cliente declarado `I<X>Client` (package-private, junto a su adaptador) y adaptador `<X>HttpAdapter` | `ISeatReservationsClient`, `SeatReservationsHttpAdapter` |
| Listeners | `<Modulo>Listener`: uno por módulo que escucha una cola, en `infrastructure/messaging` | `VotingListener`, `PadronListener`, `NotificationsListener` |
| Piezas del módulo (`core/<X>`) | sustantivo de lo que hacen | `ElectionGuard`, `VotingDay`, `Scrutiny`, `NotificationDelivery` |
| Entidad JPA y mapper | `<X>JpaEntity`, `<X>PersistenceMapper` | `PartyJpaEntity` |
| Eventos | hecho en pasado; entre servicios, el `type` que viaja es el nombre del negocio en español | `ElectionProgrammed` → `EleccionProgramada` |
| Excepciones | lo que pasó + `Exception` | `PartyNameAlreadyTakenException` |
| Pruebas | clase + `Tests` / `IntegrationTests`; método en inglés que describe el comportamiento | `rejectsDuplicateNameWithoutSaving()` |

Prohibido: `Impl`, `Manager`, `Helper`, `Utils`, `Service`, `Reader`, `Data`, `Info`, `Dto` en nombres nuevos; abreviaturas (`elec`, `cand`)
y nombres de una letra fuera de lambdas cortas.

## 3. Forma de una clase
- Orden: constantes, campos, constructores, métodos públicos, métodos privados.
- **Constructor explícito** con todas las dependencias (`private final`), como en el repositorio de referencia. Sin inyección por campo ni por setter.
- **Visibilidad mínima:** Endpoints, entidades JPA, repositorios Spring Data, mappers y adaptadores son package-private. Público solo lo que otro paquete usa (UseCase, Command, Result, contratos, dominio).
- Métodos cortos con un propósito; **guard clauses** al inicio en lugar de `if/else` anidados.
- `var` solo cuando el tipo se lee en la misma línea.
- Records para Command, Query, Result, readmodels, contratos, eventos y value objects. Un value object valida en el constructor compacto.
- Clases de dominio con estado: campos `private`, sin setters; los cambios entran por métodos con nombre de negocio. Getters de una línea (`public Long getId() { return id; }`) o `@Getter` de Lombok.
- Clases de utilidad (`final`, constructor privado, métodos `static`) solo para mappers y normalizadores.

## 4. Lombok (solo esto)
`@Getter` en dominio y entidades JPA, y `@Slf4j`. Nada de `@Data`, `@Setter`, `@Builder`, `@AllArgsConstructor`, `@RequiredArgsConstructor` ni `@Value`: los constructores se escriben, se leen como documentación de dependencias.

## 5. Comentarios
- Cortos y directos, **sin punto final**: `// Solo el representante corrige su solicitud`.
- Una línea al inicio de cada clase con comportamiento (UseCase, Endpoint, adaptador, listener, dominio, pieza de `core`) con su papel, como en la referencia: `// Caso de uso "registrar partido": ...`, `// REPR: ...`, `// Adaptador de salida: ...`. Nunca repetir el nombre (`// Caso de uso RegisterParty`). Los records `Command`/`Query`/`Result` y las excepciones cuyo nombre lo dice todo no lo necesitan, igual que en la referencia.
- Dentro del código, solo el **porqué** que no se ve (una restricción del negocio, una decisión de concurrencia o de privacidad). Nunca repetir lo que el código dice.
- `package-info.java` solo en `core/moduleapi` (qué publica y para quién).

## 6. Excepciones y errores
- Cada error del negocio es una clase que hereda de la base de `shared/errors` según el código HTTP que corresponde (tabla en `AGENTS.md`, regla 10). Un error de otro servicio se traduce a uno propio: su detalle va al log, no al usuario. El mensaje en español, listo para el usuario, sin datos personales ni del voto.
- Excepciones que lanza el dominio: en `<modulo>/domain` (el dominio puede usar `shared.errors` y `shared.time`, nunca `core`). Las que lanza solo el core: `<modulo>/core/exception`. Las que otro módulo necesita: en su `moduleapi`.
- Nunca capturar `Exception` para ocultarla. Se captura solo para traducir (por ejemplo la violación de una restricción con nombre a `PartyNameAlreadyTakenException`) o en un listener de correo para marcar FALLIDA.

## 7. Logs
`@Slf4j`. `info` para hechos de negocio (`"Partido {} registrado"` con id, nunca CUI ni correo completo), `warn` para fallos tolerados (RENAP caído, correo fallido), `error` solo para lo inesperado. En `voting` no se registra nada que identifique al votante o su elección, ni que se aceptó una papeleta: la hora y el orden de los logs, junto al orden de las filas, podrían unirlas.

## 8. Formato
- Indentación de 4 espacios; líneas de hasta ~120 columnas; continuación con 8 espacios.
- Imports explícitos (sin `*`), sin imports sin usar.
- Una línea en blanco entre métodos; sin bloques de código comentado.

## 9. OpenAPI
Swagger es la documentación viva de la API, así que cada Endpoint la deja clara sin llenarla de texto:
- `@Tag(name = "...")` por módulo y `@Operation(summary = "...", description = "...")` en cada Endpoint: qué
  hace, quién puede (rol) y en qué fase o plazo.
- `@ApiResponse` solo para los códigos que el caso devuelve de verdad (201, 404, 409, 422...). Si se declara
  un error, se declara también el de éxito: springdoc deja de añadirlo por su cuenta. Si
  dos endpoints comparten ruta y cambian solo el formato (JSON y PDF de resultados), cada uno declara su `content`.
- Nombre único en todo el servicio para cada record del contrato, también los anidados (`LoginRequest`,
  `PartyHistoryEntry`; nunca `Request` o `HistoryEntry`): springdoc identifica el esquema por su nombre simple
  y, si dos coinciden, documenta uno de los dos en ambos endpoints.
- `@Schema(description = "...", example = "...")` en los campos del Request y del Response, con ejemplos
  reales del dominio (`GT-2027`, `0101`, CUI de 13 dígitos ficticio).
- `@Parameter(description = "...", example = "...")` en cada parámetro de ruta o de consulta.
- Las rutas con token muestran el candado (`@SecurityRequirement(name = "bearer")`). Con `permitAll()`, el servicio
  atiende también sin token y quien lo envía ve más. Si el Gateway lo exige en esa ruta, el Endpoint declara su propio
  401 y el token deja de mostrarse como opcional.
- `OpenApiConfiguration` agrega los errores comunes (400 si hay datos que validar, 401 y 403 con token) y describe todos
  como Problem Details. El Endpoint declara uno de esos solo si su motivo es más preciso.
- Al cambiar un contrato, `scripts/openapi.sh` actualiza `docs/openapi` en el mismo PR.
