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
| ADR de límites y ADR de servicios externos | [D1](#d1--cómo-partimos-el-sistema) ([ADR-0001](adr/0001-limites-de-modulos.md)) y [D7](#d7--qué-servicios-envían-correos-y-guardan-archivos) ([ADR-0007](adr/0007-servicios-de-correo-y-archivos.md)) |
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

---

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
El enunciado deja varias decisiones a nuestro criterio: el estilo y los límites, la comunicación entre módulos, la asignación de mesa, la estrategia frente a RENAP y los servicios de correo y archivos. Para cada una seguimos el mismo camino:

1. **La pregunta.** Qué hay que resolver y por qué no es obvio.
2. **Las alternativas, enfrentadas.** Una tarjeta muestra lo que gana (▲) y lo que pierde (▼) cada opción. La elegida va en verde.
3. **El dictamen.** Qué elegimos, por qué y qué aceptamos a cambio, con el enlace a su ADR.
4. **Cómo se ve.** Una figura muestra la alternativa elegida funcionando en el sistema.

El mapa resume el recorrido: de cada característica a su decisión y a la prueba que la demuestra.

![De las características a las decisiones](diagramas/13-de-caracteristicas-a-decisiones.svg)

---

### D1 · ¿Cómo partimos el sistema?
Hoy se entrega un solo despliegue, pero en el Proyecto 2 cada parte será un servicio. Los límites que pongamos ahora son los cortes de mañana.

![D1 · Decisión](diagramas/14-d1-decision.svg)

**Dictamen.** Elegimos un **monolito modular de 8 módulos, uno por capacidad de negocio**. Con una sola base, el cupo de la mesa y la papeleta única se resuelven en una transacción local (C1 y C2). Como cada módulo tiene su contrato y su esquema, ya es el servicio que vamos a separar (C5). [ADR-0001](adr/0001-limites-de-modulos.md)

**Cómo se ve.** Ocho módulos dentro de un mismo despliegue. En azul, los que tienen reglas del negocio; en violeta, el que habla con RENAP; en verde, las hojas de las que nadie depende.

![D1 · Resultado](diagramas/14b-d1-resultado.svg)

---

### D2 · ¿Cómo se hablan los módulos?
Al programar la elección, `padron` y `voting` necesitan su copia de mesas y papeleta. Al cerrar, `voting` reordena papeletas y `results` cuenta. Hay que decidir quién escribe esos datos y en qué transacción.

![D2 · Decisión](diagramas/15-d2-decision.svg)

**Dictamen.** Elegimos **llamar al contrato del otro módulo para decidir, y publicar eventos que se procesan después del commit para reaccionar**. Así cada transacción escribe en un solo módulo y no aparecen ciclos. Si una reacción se pierde, el módulo la completa la primera vez que necesita el dato. [ADR-0002](adr/0002-comunicacion-entre-modulos.md)

**Cómo se ve.** Tres transacciones separadas, una por módulo, unidas por un evento. La red de seguridad cubre la reacción que no llegó.

![D2 · Resultado](diagramas/15b-d2-resultado.svg)

---

### D3 · ¿De quién es cada dato?
Si dos módulos escriben la misma tabla, separarlos después es imposible. La base de datos tiene que dejar ver quién es el dueño.

![D3 · Decisión](diagramas/16-d3-decision.svg)

**Dictamen.** Elegimos **un esquema por módulo, con referencias solo por id y sin claves foráneas entre esquemas**. Donde un módulo necesita datos de otro para proteger su regla, guarda una copia congelada. Los ids son `IDENTITY`, salvo la papeleta, que usa UUID v4 (D5). [ADR-0005](adr/0005-datos-esquemas-e-identificadores.md)

**Cómo se ve.** Una base con siete esquemas. En amarillo, los que guardan copias congeladas.

![D3 · Resultado](diagramas/16b-d3-resultado.svg)

---

### D4 · ¿Cómo se evita pasarse del cupo?
Si 50 personas piden a la vez los 10 lugares de una mesa, deben quedar exactamente 10. Lo mismo con la papeleta: si alguien vota diez veces a la vez, solo una cuenta.

![D4 · Decisión](diagramas/17-d4-decision.svg)

**Dictamen.** Elegimos **que decida la base de datos**. El cupo se toma con un `UPDATE` que solo suma si queda lugar, la papeleta única la garantiza la clave primaria de la participación, y un bloqueo de la fila de la elección evita que una operación cruce un cambio de fase. El detalle está en [9.5](#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón). [ADR-0003](adr/0003-consistencia-y-concurrencia.md)

**Cómo se ve.** Arriba, lo que falla al consultar y luego guardar. Abajo, cómo el `UPDATE` condicional deja pasar solo a una de las dos solicitudes.

![D4 · Resultado](diagramas/17b-d4-resultado.svg)

---

### D5 · ¿Cómo se protege el secreto del voto?
Separar en dos tablas quién votó y qué votó no alcanza. La hora, un id secuencial, el orden en disco o una línea de log también pueden delatar a alguien.

![D5 · Decisión](diagramas/18-d5-decision.svg)

**Dictamen.** Elegimos **separar, encerrar la papeleta en `voting` y cerrar cada vector de correlación**. Hacia afuera solo salen conteos. El detalle está en [9.6](#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto). [ADR-0004](adr/0004-privacidad-del-voto.md)

**Cómo se ve.** Entre la participación y la papeleta no queda ningún camino.

![D5 · Resultado](diagramas/18b-d5-resultado.svg)

---

### D6 · ¿Copiamos RENAP o lo consultamos?
RENAP falla y se demora a propósito, y sus datos son personales. Hay que elegir entre traer una copia o preguntar cada vez.

![D6 · Decisión](diagramas/19-d6-decision.svg)

**Dictamen.** Elegimos **consultar RENAP en el momento del trámite, siempre antes de abrir la transacción, y solo desde `civilregistry`**. No guardamos datos personales que no usamos, y si RENAP falla no queda nada a medias. El detalle está en [9.1](#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas). [ADR-0006](adr/0006-estrategia-renap.md)

**Cómo se ve.** Primero RENAP, después la transacción. Si RENAP no responde, el trámite devuelve 503 sin haber escrito nada.

![D6 · Resultado](diagramas/19b-d6-resultado.svg)

---

### D7 · ¿Qué servicios envían correos y guardan archivos?
El enunciado pide un servicio externo para cada cosa y deja la elección a nuestro criterio.

![D7 · Decisión](diagramas/20-d7-decision.svg)

**Dictamen.** Elegimos **Mailpit para el correo y SeaweedFS para los archivos, en contenedores y cada uno detrás de su puerto**. Funcionan sin cuentas ni secretos y se pueden mostrar en la demo. Como hablan SMTP y S3, pasar a un proveedor real es cambiar variables de entorno. [ADR-0007](adr/0007-servicios-de-correo-y-archivos.md)

**Cómo se ve.** El caso de uso solo conoce el puerto. El proveedor de hoy y el de mañana se conectan al mismo adaptador.

![D7 · Resultado](diagramas/20b-d7-resultado.svg)

---

### D8 · ¿Dónde se decide quién puede qué?
"Representante" no es un rol: es quien registró el partido. El rol no alcanza para saber si alguien puede tocar un recurso.

![D8 · Decisión](diagramas/21-d8-decision.svg)

**Dictamen.** Elegimos **dos niveles**. El rol (`ADMIN`, `REVIEWER`, `CITIZEN`) se declara en cada Endpoint con `@PreAuthorize`. Si el recurso es de quien lo pide se comprueba en el caso de uso, con el actor que sale del token. Lo que alguien no puede ver responde 404 para no revelar que existe (`RequestAccess`).

**Cómo se ve.** Cada control puede cortar la petición con su código. Solo lo que pasa los tres llega a la regla de negocio.

![D8 · Resultado](diagramas/21b-d8-resultado.svg)

---

## 4. La arquitectura resultante

### 4.1 Contenedores (C4 nivel 2)
Una API, una base PostgreSQL y dos servicios de apoyo en Docker Compose. RENAP es el único sistema fuera de la red local.

![C4 · Contenedores](diagramas/02-contenedores.svg)

---

### 4.2 Módulos y contratos
Cada flecha dice qué interfaz de `moduleapi` usa un módulo de otro. Entre corchetes aparece la clase que la implementa: es adonde lleva Cmd+clic desde la interfaz. El grafo no tiene ciclos y ArchUnit lo comprueba en cada `./mvnw verify`.

![Módulos y contratos](diagramas/03-modulos.svg)

- `civilregistry` es la capa anticorrupción: nadie más habla con RENAP, así el token y la cuota se comparten.
- `elections` es el más consultado (fase y reloj), por eso su contrato es pequeño y estable.
- El posible ciclo `elections ↔ partidos` se rompe invirtiendo la dependencia: `elections` define la SPI `ICandidacyFacts` y `partidos` la implementa en `CandidacyFacts`.
- `results` y `notifications` son hojas: se pueden cambiar sin afectar a nadie.

---

### 4.3 Eventos entre módulos
Las reacciones ocurren después del commit de quien publica. Cada flecha lleva el evento y llega al `<Modulo>Listener` del módulo que reacciona, junto con el método que este llama.

![Eventos entre módulos](diagramas/03b-eventos.svg)

---

### 4.4 Datos: modelo físico
Las migraciones `V1` a `V8` (`src/main/resources/db/migration`) son la única fuente del esquema; Hibernate solo valida (`ddl-auto=validate`). Quedan **19 tablas en 7 esquemas**, uno por módulo con datos (D3). Hay una figura por esquema para que se pueda leer. En cada una, las claves foráneas (línea continua) unen tablas del mismo esquema, y las referencias a otros esquemas (línea punteada) son solo ids.

![Esquema elections](diagramas/09a-modelo-elections.svg)

![Esquema partidos](diagramas/09b-modelo-partidos.svg)

![Esquema padron](diagramas/09c-modelo-padron.svg)

![Esquema voting](diagramas/09d-modelo-voting.svg)

![Esquemas identity, results y notifications](diagramas/09e-modelo-identity-results-notifications.svg)

`padron.table_seats` y `voting.ballot_options` son las copias congeladas de D1 y D3: cada módulo protege su regla con datos propios y en su propia transacción.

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
Esta parte enseña a leer y a escribir el código. Empieza por el mapa: dónde está cada cosa en el repositorio y cómo se ve un módulo completo por dentro.

![Cómo está organizado el repositorio](diagramas/38-mapa-del-repositorio.svg)

![Un módulo completo](diagramas/39-mapa-de-un-modulo.svg)

Los colores son los mismos en todo el blueprint: azul para HTTP, verde para el núcleo del caso, amarillo para el dominio, gris para la infraestructura y violeta para el contrato que ven otros módulos.

## 5. Un caso de uso de punta a punta
Todos los módulos se construyen igual, así que quien entiende un caso de uso entiende todos. La figura recorre el empadronamiento en el orden en que conviene leerlo en el IDE: los números siguen el camino de la petición, desde el Endpoint hasta el error que vuelve al cliente.

![Un caso de uso de punta a punta](diagramas/10-anatomia-de-un-slice.svg)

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
![Endpoint](diagramas/22-codigo-endpoint.svg)

- ✔ Una sola operación por clase (REPR).
- ✔ El rol con `@PreAuthorize`, así el slice queda completo en su carpeta.
- ✔ El actor sale del token con `Actor.from(authentication)`, nunca del cuerpo.
- ✔ Request, Response y WebMapper como tipos internos privados, con validación de forma y ejemplos de OpenAPI.
- ✘ Reglas que dependen de datos o del estado, repositorios o transacciones.

### 6.2 Command y Result · lo que entra y lo que sale
![Command y Result](diagramas/22b-codigo-command-result.svg)

- ✔ `record` inmutables en `usecases/<caso>/core`, con tipos del negocio (`Instant`, códigos), ya traducidos del HTTP.
- ✔ El Command lleva el actor cuando importa quién pide; el Result solo lo que el Endpoint necesita para responder.
- ✔ Una consulta usa `<Caso>Query` y puede devolver un `readmodel` del módulo.
- ✘ Anotaciones de validación HTTP, `MultipartFile` o entidades del dominio expuestas hacia afuera.

### 6.3 UseCase · se lee de arriba abajo
![UseCase](diagramas/23-codigo-usecase.svg)

- ✔ Un único método público: `execute`.
- ✔ Guard clauses en lugar de `if` anidados.
- ✔ `@Transactional` si escribe. Si llama a RENAP o sube archivos: `guard.check`, después la llamada y al final `transactionTemplate` con las escrituras.
- ✔ Comprueba el dueño del recurso y publica los eventos del caso.
- ✘ `ResponseEntity`, `HttpStatus`, `MultipartFile`, entidades JPA o servicios comunes que hagan el trabajo de varios casos.

### 6.4 Dominio · las reglas viven aquí
![Dominio](diagramas/24-codigo-dominio.svg)

- ✔ Java puro, con métodos que se llaman como la acción del negocio y sin setters.
- ✔ Los estados son `enum` en español y la transición que no aplica lanza una excepción.
- ✔ Recibe `now` como parámetro: el `Clock` se inyecta afuera.
- ✔ Un value object solo si valida algo, como `ElectionCalendar`, que exige plazos en orden.
- ✘ Spring, JPA o Jakarta Validation.

### 6.5 Puerto · lo que el caso necesita de afuera
![Puerto](diagramas/25-codigo-puerto.svg)

- ✔ Una interfaz `I<X>Repository` en `core/port/out`, en tipos del dominio.
- ✔ El bloqueo forma parte del nombre: `ForShare`, `ForUpdate`.
- ✘ `Pageable`, SQL o tipos del proveedor.

### 6.6 Adaptador · habla con la base o el proveedor
![Adaptador](diagramas/26-codigo-adaptador.svg)

- ✔ Implementa el puerto con JPA o `JdbcClient`, con un mapper `final` de métodos `static`.
- ✔ Traduce cada restricción con nombre a una excepción del negocio: la base resuelve la carrera y el adaptador solo la nombra.
- ✘ Reglas de negocio o `@ManyToOne` hacia otro esquema.

### 6.7 Entidad JPA y mapper · la tabla, no el negocio
![Entidad JPA y mapper](diagramas/26b-codigo-entidad-mapper.svg)

- ✔ La entidad refleja la tabla de su esquema: visibilidad de paquete, constructor `protected` vacío para JPA y `@Getter` sin setters.
- ✔ El mapper es `final` con métodos `static` `toDomain` y `toEntity`: reconstruye los value objects del dominio.
- ✔ Las columnas de otro módulo se guardan como id, nunca como relación.
- ✘ Reglas, `@ManyToOne` hacia otro esquema o entidades que salgan del paquete `infrastructure`.

### 6.8 Contrato y reacción · lo único que cruza entre módulos
![Contrato y reacción](diagramas/27-codigo-contrato.svg)

- ✔ Otro módulo solo importa `core/moduleapi`: interfaces `I<X>`, records y eventos en pasado.
- ✔ Los eventos llevan solo ids; quien reacciona consulta lo que necesita.
- ✔ Un `<Modulo>Listener` por módulo, después del commit y en su propia transacción, que delega en un `ensure…` idempotente.
- ✘ Tipos de `domain`, entidades o slices de otro módulo.

### 6.9 Cómo se relacionan
![Cómo se relacionan las piezas](diagramas/28-relacion-de-las-piezas.svg)

| Pieza | Nombre | Ejemplo |
|---|---|---|
| Paquete del slice | nombre del caso en minúsculas | `enrollcitizen`, `castvote` |
| Endpoint, UseCase y tipos | `<Caso>Endpoint`, `<Caso>UseCase`, `<Caso>Command`/`Query`, `<Caso>Result` | `CastVoteEndpoint`, `CastVoteUseCase` |
| Puerto de escritura / de lectura | `I<X>Repository` / `I<X>QueryRepository` | `IEnrollmentRepository`, `IEnrollmentQueryRepository` |
| Adaptadores | `<X>PersistenceAdapter` (JPA), `<X>QueryJdbcAdapter` o `<X>JdbcAdapter` (JdbcClient) | `TableSeatJdbcAdapter` |
| Entidad y mapeo | `<X>JpaEntity` + `<X>PersistenceMapper` (final, métodos static) | `ElectionJpaEntity` |
| Contrato | `I<X>` en `moduleapi`; eventos en pasado | `IBallotTally`, `ElectionClosed` |
| Reacciones | un `<Modulo>Listener` por módulo | `VotingListener` |

Acuerdos de estilo de todo el código: interfaces solo en puertos y contratos (sin `Impl`), constructores explícitos, Lombok solo `@Getter` y `@Slf4j`, records para Command, Result, contratos y eventos, y una línea al inicio de cada clase con su papel. El código está en inglés; mensajes, comentarios y migraciones, en español. `partidos` y `padron` conservan su nombre porque son términos del proceso electoral guatemalteco. La guía completa está en [`docs/guias/`](guias/README.md).


### 6.10 Cómo se agrega un caso de uso nuevo
Con las piezas claras, construir un caso nuevo es seguir siempre el mismo orden: primero las preguntas que ubican el caso y después las piezas, de adentro hacia afuera. El detalle está en [slice-y-capas.md](guias/slice-y-capas.md) y [diseno-con-ddd.md](guias/diseno-con-ddd.md).

![Cómo se desarrolla un caso de uso nuevo](diagramas/40-desarrollar-un-slice.svg)

---

## 7. Errores y respuestas
Las excepciones no conocen HTTP: heredan de `shared/errors` y un único `GlobalExceptionHandler` las traduce a Problem Details con `traceId`.

![Excepción y traducción a HTTP](diagramas/29-codigo-excepcion.svg)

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

**Cobertura.** JaCoCo mide la lógica de negocio que define el enunciado: `domain` y `usecases/*/core`, sin controladores, infraestructura, configuración ni DTO. Resultado de la entrega: **90,6 % de líneas** (mínimo 50 %). Reporte en [`docs/cobertura/index.html`](cobertura/index.html).

---

# Parte III · El sistema en funcionamiento
Esta parte sigue la colección de Postman en el orden en que se ejecuta (`postman/`, instrucciones en [postman/README.md](../postman/README.md)). Cada sección dice qué demuestra la carpeta, qué clases responden y qué decisión de la Parte I se ve en acción. Las tarjetas de petición y respuesta son respuestas reales de una corrida completa contra RENAP: se leen como en el cliente HTTP y terminan con la clase que responde.

![Recorrido de la demostración](diagramas/12-recorrido-de-la-demo.svg)

## 9.0 Arranque y salud · 00 Salud
Antes de la primera petición pasan tres cosas, en este orden:

1. **Flyway crea los esquemas.** Aplica `V1` a `V8` sobre los siete esquemas de `spring.flyway.schemas`. Con el perfil `demo` agrega `db/demo`, que siembra la elección `GT-2026-DEMO` ya publicada. Si una migración falla, la aplicación no arranca: nunca queda una base a medias.
2. **Se crean las cuentas del personal.** `StaffInitializer` lee `ADMIN_USERNAME`, `ADMIN_PASSWORD` y `REVIEWERS` y crea solo las cuentas que faltan, así reiniciar no duplica ni cambia contraseñas.
3. **La API se declara lista.** `GET /actuator/health/readiness` responde UP cuando la base contesta. RENAP, el correo y S3 no cuentan: si uno cae, la API sigue atendiendo lo que no depende de él y responde 503 solo en ese trámite (C4).

La carpeta 00 lo comprueba: salud en UP y una ruta protegida sin token que responde 401 con Problem Details, la misma forma que tiene cualquier error de la API.

---

## 9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas
El ciudadano se registra con CUI, correo y contraseña: `RegisterCitizenUseCase` consulta RENAP por medio de `ICitizenRegistry` y solo crea la cuenta si el CUI existe y está habilitado. El login no llama a RENAP.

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

---

## 9.2 Elección, centros y mesas · 02 Elección y centros
El administrador crea la elección con su calendario (`ElectionCalendar` valida el orden de los plazos) y arma la estructura de centros y mesas. `TerritoryVerifier` comprueba contra el catálogo de RENAP que el municipio pertenezca al departamento. La base impide una segunda elección sin publicar (409) y los códigos repetidos.

La fase y el reloj se evalúan en un solo lugar, `ElectionGuard`, detrás de `IElectionGuard`. Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. Por eso "abrir" en CONFIGURACION responde 409 con un mensaje que dice qué falta. Los cambios de estructura pasan por `StructureChangeGuard`, que toma `FOR UPDATE` sobre la elección para no cruzarse con quien programa o registra una alcaldía.

![02 Elección y centros](diagramas/31-http-eleccion-y-centros.svg)

---

## 9.3 Partidos y revisión · 03 Partidos
`RegisterPartyUseCase` recibe el formulario con logo y documento. `FileKind.detect` valida el tipo real por la firma de los bytes y el tamaño. `RequestFiles` sube los archivos a S3 antes de la transacción y los borra si la escritura falla. El plazo se valida antes de subir y otra vez dentro de la transacción, bajo `FOR SHARE`.

Partidos y candidaturas comparten un mismo proceso de revisión, `ReviewProcess`, por composición. Cada transición queda en `review_records`.

![Estados de partidos y candidaturas](diagramas/05-estados-solicitud.svg)

La visibilidad la decide `RequestAccess`: el público solo ve lo aprobado y lo que no puede ver responde 404, para no revelar que existe. El logo de un partido aprobado es público; el documento legal solo lo descargan el representante, los revisores y el administrador. Cada decisión del revisor publica `PartyReviewed` y el correo sale después del commit (9.8).

![03 Partidos](diagramas/32-http-partidos.svg)

---

## 9.4 Candidaturas · 04 Candidaturas
`RegisterCandidacyUseCase` exige un partido aprobado del representante, valida al candidato en RENAP (habilitado y con 18 años al inicio de la jornada, una regla que vive en un solo lugar) y rechaza al propio representante como candidato. La alcaldía exige que el municipio tenga centros.

Aquí se ve la inversión de dependencia de D1. Para programar, `elections` necesita saber si hay candidaturas aprobadas, pero no puede depender de `partidos`. Por eso declara la SPI `ICandidacyFacts` en su contrato y `partidos` la implementa. Por la misma razón, borrar el último centro de un municipio con una alcaldía activa responde 409.

![04 Candidaturas](diagramas/33-http-candidaturas.svg)

---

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

---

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

---

## 9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados
Cerrar toma `FOR UPDATE` sobre la elección y espera a los votos en curso, que tienen `FOR SHARE`: el escrutinio cuenta exactamente lo confirmado. Después del commit, `ElectionClosed` dispara dos reacciones: `BallotShuffler` reordena las papeletas y `Scrutiny` consolida los conteos de `IBallotTally` en `results.tally_rows`, con los ceros y los blancos.

Los resultados pasan por SIN_PUBLICAR, PRELIMINAR y DEFINITIVO sobre las mismas filas: preliminares y definitivos son el mismo conteo y solo cambia su estado de publicación. Publicar los definitivos antes de los preliminares responde 409. `Percentage` calcula sobre las papeletas del ámbito, incluido el blanco, con dos decimales. El mismo endpoint responde JSON o PDF (`OpenPdfResultsRenderer`) según el `Accept`, y el PDF solo existe con resultados definitivos.

![07 Cierre y resultados](diagramas/36-http-resultados.svg)

---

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

---

## 11. Seguridad
- JWT HS256 sin estado, con un secreto de al menos 32 bytes (`JWT_SECRET`): la aplicación no arranca sin él. Contraseñas con BCrypt.
- Rutas públicas explícitas y mínimas en `SecurityConfig`: salud, documentación, login, registro y consultas públicas. Todo lo demás exige token, y el rol se declara en cada Endpoint (D8).
- Los listados anónimos solo muestran lo aprobado y nunca el CUI ni la fecha de nacimiento.
- Archivos: tipo real por firma, tamaño máximo, clave generada por el servidor y descarga solo por la ruta del recurso, con su autorización. Nada se guarda en el disco del backend.
- Secretos fuera de Git: variables de entorno o `.env`, que Git ignora.

---

## 12. Evidencia de funcionamiento
| Evidencia | Dónde |
|---|---|
| Colección por flujo, con casos negativos y entorno sin secretos | `postman/` (herramienta, orden y datos en [postman/README.md](../postman/README.md)). Corrida completa contra RENAP: 97 peticiones y 107 aserciones, sin fallos ([captura](evidencia/01-newman-resumen.png)) |
| Respuestas reales de cada flujo | Tarjetas de la [Parte III](#parte-iii--el-sistema-en-funcionamiento) |
| Correos recibidos | Mailpit en http://127.0.0.1:8025 ([bandeja](evidencia/02-mailpit-bandeja.png) y [confirmación de empadronamiento](evidencia/03-mailpit-empadronamiento.png)) |
| Archivos en el almacenamiento | Filer de SeaweedFS en http://127.0.0.1:8888, carpeta `buckets/electoral` ([captura](evidencia/04-seaweedfs-filer.png)) |
| Registro de notificaciones con su estado | `GET /api/v1/notifications` con el administrador (carpeta 08) ([captura](evidencia/05-notificaciones.png)) |
| Fallos controlados de RENAP | CUI reservados en [renap-datos-demo.md](renap-datos-demo.md) |
| Cobertura | [`docs/cobertura/index.html`](cobertura/index.html) |
| Resultados definitivos en PDF | `GET /api/v1/elections/{code}/results` con `Accept: application/pdf` ([captura](evidencia/06-resultados-pdf.png)) |
| Documentación interactiva | Swagger UI en http://127.0.0.1:8080/swagger-ui.html ([captura](evidencia/07-swagger.png)) |
| Imagen para amd64 y arm64 | `menwic/electoral-api:1.0.0` en Docker Hub ([captura](evidencia/08-imagen-multiplataforma.png)) |

Cada captura está descrita, con el requisito que cubre, en [docs/evidencia/README.md](evidencia/README.md).

El filer da acceso administrativo directo al contenido privado: por eso solo escucha en `127.0.0.1`, y en las capturas se ocultan las claves y se usan archivos ficticios.

---

# Parte V · Evolución y decisiones

## 13. Hacia el Proyecto 2
- Cada módulo ya tiene contrato, esquema y eventos propios: pasar a servicio es cambiar llamadas en proceso por HTTP o mensajería.
- Las consultas en vivo de `voting` a `elections` y `padron` se reemplazan por copias locales alimentadas por eventos, como ya ocurre con mesas y papeleta.
- Las reacciones idempotentes `AFTER_COMMIT` se trasladan a un broker; para no perder eventos entre el commit y el envío hará falta un *outbox*.
- El bloqueo compartido de la fila de la elección solo existe porque hay una base común: cada servicio pasará a validar con su copia del estado y la hora.
- Votación, padrón y resultados tienen picos de demanda en momentos distintos: son los primeros candidatos a escalar por separado.

---

## 14. Registro de decisiones (ADR)
| ADR | Decisión | En este manual |
|---|---|---|
| [0001](adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos (**ADR de límites**) | [D1](#d1--cómo-partimos-el-sistema), [4.2](#42-módulos-y-contratos) |
| [0002](adr/0002-comunicacion-entre-modulos.md) | Llamadas a `moduleapi` y eventos después del commit | [D2](#d2--cómo-se-hablan-los-módulos), [4.3](#43-eventos-entre-módulos) |
| [0003](adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia | [D4](#d4--cómo-se-evita-pasarse-del-cupo), [9.5](#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| [0004](adr/0004-privacidad-del-voto.md) | Privacidad del voto | [D5](#d5--cómo-se-protege-el-secreto-del-voto), [9.6](#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| [0005](adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores | [D3](#d3--de-quién-es-cada-dato), [4.4](#44-datos-modelo-físico) |
| [0006](adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP | [D6](#d6--copiamos-renap-o-lo-consultamos), [9.1](#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| [0007](adr/0007-servicios-de-correo-y-archivos.md) | Servicios externos de correo y archivos (**ADR de servicios externos**) | [D7](#d7--qué-servicios-envían-correos-y-guardan-archivos), [9.8](#98-correos-y-registro-de-notificaciones--08-correos) |
