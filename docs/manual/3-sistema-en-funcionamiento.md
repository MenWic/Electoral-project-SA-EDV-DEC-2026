# Parte III · El sistema en funcionamiento

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - La demo sigue la colección de Postman **carpeta por carpeta (00 a 08)**, en el mismo orden que la vida de una elección.
> - Cada sección dice **qué demuestra**, qué clase responde y **qué decisión de la Parte I** se ve en acción.
> - Las dos garantías críticas se demuestran aquí: **el cupo nunca se excede (9.5)** y **nadie puede relacionar al ciudadano con su voto (9.6)**.

Esta parte sigue la colección de Postman en el orden en que se ejecuta (`postman/`, instrucciones en [postman/README.md](../../postman/README.md)). Cada sección dice qué demuestra la carpeta, qué clases responden y qué decisión de la Parte I se ve en acción. Las tarjetas de petición y respuesta son respuestas reales de una corrida completa contra RENAP: se leen como en el cliente HTTP y terminan con la clase que responde.

![Recorrido de la demostración](../diagramas/12-recorrido-de-la-demo.svg)

## 9.0 Arranque y salud · 00 Salud
**Qué demuestra:** la API arranca sola, se declara lista solo cuando la base responde y todos los errores tienen la misma forma.

Antes de la primera petición pasan tres cosas, en este orden:

1. **Flyway crea los esquemas.** Aplica `V1` a `V8` sobre los siete esquemas de `spring.flyway.schemas`. Con el perfil `demo` agrega `db/demo`, que siembra la elección `GT-2026-DEMO` ya publicada. Si una migración falla, la aplicación no arranca: nunca queda una base a medias.
2. **Se crean las cuentas del personal.** `StaffInitializer` lee `ADMIN_USERNAME`, `ADMIN_PASSWORD` y `REVIEWERS` y crea solo las cuentas que faltan, así reiniciar no duplica ni cambia contraseñas.
3. **La API se declara lista.** `GET /actuator/health/readiness` responde UP cuando la base contesta. RENAP, el correo y S3 no cuentan: si uno cae, la API sigue atendiendo lo que no depende de él y responde 503 solo en ese trámite (C4).

La carpeta 00 lo comprueba: salud en UP y una ruta protegida sin token que responde 401 con Problem Details, la misma forma que tiene cualquier error de la API.

**Capturas en Postman:** 2 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 00 Salud](../evidencia/flujos/README.md#00-salud).

---

## 9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas
**Qué demuestra:** RENAP se consulta bajo demanda, detrás de una capa anticorrupción, y sus fallos se convierten en 503 sin dejar nada a medias (D6).

El ciudadano se registra con CUI, correo y contraseña: `RegisterCitizenUseCase` consulta RENAP por medio de `ICitizenRegistry` y solo crea la cuenta si el CUI existe y está habilitado. El login no llama a RENAP.

Los casos negativos de la carpeta muestran la integración bajo fallo: los CUI reservados `9999999990001`, `9999999990002` y `9999999990003` producen un 503 inmediato, un 500 inmediato y un 503 tras 30 segundos en RENAP. La API responde siempre 503 en Problem Details, dentro de su propio tiempo de espera, y sin registrar nada.

![00 Salud y 01 Cuentas](../diagramas/30-http-salud-y-cuentas.svg)

**Estrategia de integración con RENAP** (D6)

| Tema | Cómo se resuelve |
|---|---|
| Estrategia | Consulta bajo demanda por CUI en el momento del trámite. Se guarda solo lo que una regla necesita: municipio y habilitación al empadronarse, nombre y fecha de nacimiento en la candidatura. Los catálogos territoriales se cargan al primer uso y vencen en 24 horas; si la renovación falla, se usa la última copia y se registra una advertencia |
| Duplicados | No hay copia del registro que pueda duplicarse. Las reglas de unicidad (una cuenta por CUI, un empadronamiento por elección, una candidatura activa por ciudadano) las imponen restricciones con nombre en la base |
| Vigencia | Cuenta: al crearla. Candidatura: al registrar y al reenviar. Empadronamiento: al empadronarse, y esa fotografía vale para toda la elección, como pide el enunciado |
| Errores de conexión | Tiempos de espera configurables: 2 s de conexión y 5 s de lectura por defecto (`RENAP_CONNECT_TIMEOUT`, `RENAP_READ_TIMEOUT`). 403, 429, 500, 503, red y timeout → 503. CUI inexistente → 422. Token vencido → se pide uno nuevo una sola vez. Sin reintentos automáticos y nunca dentro de una transacción: RENAP se consulta antes de abrirla, así no queda ninguna operación incompleta |
| Datos personales | Se guarda lo mínimo. El CUI viaja en el cuerpo de una petición `QUERY`, no en la URL, y no se escribe en los logs. Las credenciales solo llegan por variables de entorno |
| Aislamiento | Solo `civilregistry` conoce RENAP: `RenapClient` hace la petición, `RenapTokenProvider` mantiene el token OAuth 2.0 en caché hasta 1 minuto antes de vencer, y `RenapCitizenRegistry` y `RenapTerritoryCatalog` traducen su modelo al nuestro |

**Capturas en Postman:** 5 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 01 Cuentas](../evidencia/flujos/README.md#01-cuentas).

---

## 9.2 Elección, centros y mesas · 02 Elección y centros
**Qué demuestra:** la fase y el reloj se evalúan en un solo lugar, y la base impide datos inconsistentes aunque dos administradores actúen a la vez.

El administrador crea la elección con su calendario (`ElectionCalendar` valida el orden de los plazos) y arma la estructura de centros y mesas. `TerritoryVerifier` comprueba contra el catálogo de RENAP que el municipio pertenezca al departamento. La base impide una segunda elección sin publicar (409) y los códigos repetidos.

La fase y el reloj se evalúan en un solo lugar, `ElectionGuard`, detrás de `IElectionGuard`. Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. Por eso "abrir" en CONFIGURACION responde 409 con un mensaje que dice qué falta. Los cambios de estructura pasan por `StructureChangeGuard`, que toma `FOR UPDATE` sobre la elección para no cruzarse con quien programa o registra una alcaldía.

![02 Elección y centros](../diagramas/31-http-eleccion-y-centros.svg)

**Capturas en Postman:** 6 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 02 Elección y centros](../evidencia/flujos/README.md#02-elección-y-centros).

---

## 9.3 Partidos y revisión · 03 Partidos
**Qué demuestra:** los archivos viven fuera del backend, se validan por su contenido real y lo privado no se revela ni siquiera con un 403 (D7 y D8).

`RegisterPartyUseCase` recibe el formulario con logo y documento. `FileKind.detect` valida el tipo real por la firma de los bytes y el tamaño. `RequestFiles` sube los archivos a S3 antes de la transacción y los borra si la escritura falla. El plazo se valida antes de subir y otra vez dentro de la transacción, bajo `FOR SHARE`.

Partidos y candidaturas comparten un mismo proceso de revisión, `ReviewProcess`, por composición. Cada transición queda en `review_records`.

![Estados de partidos y candidaturas](../diagramas/05-estados-solicitud.svg)

La visibilidad la decide `RequestAccess`: el público solo ve lo aprobado y lo que no puede ver responde 404, para no revelar que existe. El logo de un partido aprobado es público; el documento legal solo lo descargan el representante, los revisores y el administrador. Cada decisión del revisor publica `PartyReviewed` y el correo sale después del commit (9.8).

![03 Partidos](../diagramas/32-http-partidos.svg)

**Capturas en Postman:** 9 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 03 Partidos](../evidencia/flujos/README.md#03-partidos).

---

## 9.4 Candidaturas · 04 Candidaturas
**Qué demuestra:** las reglas de la candidatura viven en el dominio y la inversión de dependencia rompe el ciclo entre `elections` y `partidos` (D1).

`RegisterCandidacyUseCase` exige un partido aprobado del representante, valida al candidato en RENAP (habilitado y con 18 años al inicio de la jornada, una regla que vive en un solo lugar) y rechaza al propio representante como candidato. La alcaldía exige que el municipio tenga centros.

Aquí se ve la inversión de dependencia de D1. Para programar, `elections` necesita saber si hay candidaturas aprobadas, pero no puede depender de `partidos`. Por eso declara la SPI `ICandidacyFacts` en su contrato y `partidos` la implementa. Por la misma razón, borrar el último centro de un municipio con una alcaldía activa responde 409.

![04 Candidaturas](../diagramas/33-http-candidaturas.svg)

**Capturas en Postman:** 6 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 04 Candidaturas](../evidencia/flujos/README.md#04-candidaturas).

---

## 9.5 Programar y empadronarse: modelo de consistencia · 05 Programación y padrón
**Qué demuestra:** con 50 solicitudes sobre 10 lugares quedan exactamente 10 empadronados: decide la base, no el código (D4).

**Programar.** `TransitionElectionUseCase` lee la elección con `FOR UPDATE` y llama a `Election.schedule`, que verifica las condiciones del enunciado. Después del commit publica `ElectionProgrammed`: `PadronListener` copia las mesas a `table_seats` y `VotingListener` copia las candidaturas aprobadas a `ballot_options`. Lo PENDIENTE u OBSERVADO queda fuera.

![Estados de la elección](../diagramas/04-estados-eleccion.svg)

![Programar y cerrar](../diagramas/08-secuencia-programar-cerrar.svg)

**Empadronarse sin pasarse del cupo.** El criterio de asignación, que el enunciado deja a nuestro criterio, es este: la mesa del municipio de residencia con más lugares libres primero, luego por código de centro y de mesa. Así la carga se reparte y el orden es predecible. El cupo se toma con un UPDATE condicional y la base serializa cada fila:

```sql
UPDATE padron.table_seats SET occupied = occupied + 1
WHERE id = :id AND occupied < capacity
```

Si devuelve 0 filas, se prueba la siguiente mesa; si ninguna tiene lugar, 422 "sin cupo". El lugar y el registro en el padrón se confirman en la misma transacción: si uno falla, ninguno se conserva. Con 50 solicitudes sobre 10 lugares quedan exactamente 10 empadronados.

![05 Programación y padrón](../diagramas/34-http-padron.svg)

![Secuencia del empadronamiento](../diagramas/06-secuencia-empadronamiento.svg)

**Modelo de consistencia en una tabla**

| Garantía | Mecanismo | Dónde |
|---|---|---|
| El cupo nunca se excede | UPDATE condicional + `CHECK (occupied <= capacity)` | `TableSeatJdbcAdapter.occupy` |
| Lugar y padrón juntos o nada | Una transacción con `transactionTemplate` | `EnrollCitizenUseCase` |
| Una papeleta por ciudadano | PK `(election_id, citizen_account_id)` en la misma transacción que la papeleta | `CastVoteUseCase` |
| Ninguna operación cruza un cambio de fase | `FOR SHARE` en las operaciones, `FOR UPDATE` en las transiciones | `ElectionGuard.lockAndCheck`, `TransitionElectionUseCase` |
| Unicidad entre solicitudes activas | Índices únicos parciales | `V4__partidos_crear_tablas.sql` |
| Reacciones entre módulos sin duplicar | `ON CONFLICT DO NOTHING`, marcas por elección y `ensure…` | `SeatCopier`, `BallotCopier`, `BallotShuffler`, `Scrutiny` |

Por qué no se tomó otro camino: `SKIP LOCKED` podía responder "sin cupo" con una sola mesa y lugares libres, y "consultar y luego guardar" pierde actualizaciones bajo Read Committed ([ADR-0003](../adr/0003-consistencia-y-concurrencia.md)).

**Capturas en Postman:** 5 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 05 Programación y padrón](../evidencia/flujos/README.md#05-programación-y-padrón).

---

## 9.6 Jornada y voto: privacidad del voto · 06 Jornada y voto
**Qué demuestra:** una sola papeleta por ciudadano y ningún camino entre quién votó y qué votó (D5).

Con la elección ABIERTA, la participación es pública (empadronados, papeletas, participación y abstención por nación, departamento y municipio), sin preferencias. El ciudadano consulta su papeleta: la presidencial y la alcaldía de su municipio. `CastBallot.cast` exige una opción por cargo, una candidatura o el blanco; omitir un cargo da 422.

![Secuencia del voto](../diagramas/07-secuencia-voto.svg)

**Una sola papeleta.** Participación y papeleta se insertan en la misma transacción. Un segundo envío choca con la PK de participación y responde 409 "ya votó", aunque lleguen 10 a la vez.

![06 Jornada y voto](../diagramas/35-http-voto.svg)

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

**Riesgo residual, documentado.** Mientras la elección está abierta, alguien con credenciales de la base podría intentar unir filas por el id de transacción. Es inherente a la atomicidad que exige el enunciado y desaparece al cerrar ([ADR-0004](../adr/0004-privacidad-del-voto.md)).

**Capturas en Postman:** 5 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 06 Jornada y voto](../evidencia/flujos/README.md#06-jornada-y-voto).

---

## 9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados
**Qué demuestra:** el escrutinio cuenta exactamente lo confirmado y los resultados se publican en orden, en JSON o PDF.

Cerrar toma `FOR UPDATE` sobre la elección y espera a los votos en curso, que tienen `FOR SHARE`: el escrutinio cuenta exactamente lo confirmado. Después del commit, `ElectionClosed` dispara dos reacciones: `BallotShuffler` reordena las papeletas y `Scrutiny` consolida los conteos de `IBallotTally` en `results.tally_rows`, con los ceros y los blancos.

Los resultados pasan por SIN_PUBLICAR, PRELIMINAR y DEFINITIVO sobre las mismas filas: preliminares y definitivos son el mismo conteo y solo cambia su estado de publicación. Publicar los definitivos antes de los preliminares responde 409. `Percentage` calcula sobre las papeletas del ámbito, incluido el blanco, con dos decimales. El mismo endpoint responde JSON o PDF (`OpenPdfResultsRenderer`) según el `Accept`, y el PDF solo existe con resultados definitivos.

![07 Cierre y resultados](../diagramas/36-http-resultados.svg)

**Capturas en Postman:** 6 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 07 Cierre y resultados](../evidencia/flujos/README.md#07-cierre-y-resultados).

---

## 9.8 Correos y registro de notificaciones · 08 Correos
**Qué demuestra:** el correo sale después del commit, queda registrado con su estado y, si falla, el trámite no se revierte (D7).

`NotificationsListener` atiende `PartyReviewed`, `CandidacyReviewed` y `CitizenEnrolled` después del commit y en otro hilo (`@Async`), para no retener la conexión del trámite: sin esto, 50 empadronamientos concurrentes agotaban el pool. `EmailNotifier` busca el correo de la cuenta con `IAccountLookup`, registra el aviso y lo envía por `SmtpEmailSender`.

Cada aviso queda en `notifications.notifications` con destinatario, trámite, estado (PENDIENTE, ENVIADA o FALLIDA), intentos y fecha. Si el SMTP falla, queda FALLIDA y el trámite no se revierte (C4). El correo de empadronamiento dice centro y mesa, nunca preferencias. El administrador consulta el registro en `GET /api/v1/notifications` y los correos se ven en Mailpit.

![08 Correos](../diagramas/37-http-notificaciones.svg)

**Capturas en Postman:** 2 pasos de la carpeta, con su petición y su respuesta, en [evidencia/flujos · 08 Correos en Mailpit](../evidencia/flujos/README.md#08-correos-en-mailpit).

---

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)
