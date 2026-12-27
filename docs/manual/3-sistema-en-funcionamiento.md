# Parte III · El sistema en funcionamiento

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - La demo sigue la colección de Postman **carpeta por carpeta (00 a 08)**, en el mismo orden que la vida de una elección.
> - Cada sección dice **qué demuestra**, qué clase responde y **qué decisión de la Parte I** se ve en acción.
> - Las dos garantías críticas se demuestran aquí: **el cupo nunca se excede (9.5)** y **nadie puede relacionar al ciudadano con su voto (9.6)**.

La colección está en `postman/` ([cómo usarla](../../postman/README.md)). Las tarjetas de petición y respuesta copian respuestas reales de una corrida completa contra RENAP y terminan con la clase que responde. Al final de cada sección, **Evidencia en Postman** muestra la captura principal de esa carpeta y despliega los enlaces a las demás.

![Recorrido de la demostración](../diagramas/12-recorrido-de-la-demo.svg)

## 9.0 Arranque y salud · 00 Salud
> [!NOTE]
> **Qué demuestra:** la API arranca sola, se declara lista solo cuando la base responde y todos los errores tienen la misma forma.

Antes de la primera petición pasan tres cosas, en este orden:

1. **Flyway crea los esquemas.** Aplica `V1` a `V8` sobre los siete esquemas de `spring.flyway.schemas`. Con el perfil `demo` agrega `db/demo`, que siembra la elección `GT-2026-DEMO` ya publicada. Si una migración falla, la aplicación no arranca: nunca queda una base a medias.
2. **Se crean las cuentas del personal.** `StaffInitializer` lee `ADMIN_USERNAME`, `ADMIN_PASSWORD` y `REVIEWERS` y crea solo las cuentas que faltan, así reiniciar no duplica ni cambia contraseñas.
3. **La API se declara lista.** `GET /actuator/health/readiness` responde UP cuando la base contesta. RENAP, el correo y S3 no cuentan: si uno cae, la API sigue atendiendo lo que no depende de él y responde 503 solo en ese trámite (C4).

La carpeta 00 lo comprueba: salud en UP y una ruta protegida sin token que responde 401 con Problem Details, la misma forma que tiene cualquier error de la API.

**Evidencia en Postman · 00 Salud**

![Una ruta protegida exige autenticación.](../evidencia/flujos/00-02-ruta-protegida-sin-token-401.png)

<details>
<summary>La otra captura de esta carpeta</summary>

- [La API está lista para recibir tráfico.](../evidencia/flujos/00-01-lista-para-recibir-trafico.png)

</details>

---

## 9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas
> [!NOTE]
> **Qué demuestra:** RENAP se consulta bajo demanda, detrás de una capa anticorrupción, y sus fallos se convierten en 503 sin dejar nada a medias (D6).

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

**Evidencia en Postman · 01 Cuentas**

![La API comunica la indisponibilidad de RENAP.](../evidencia/flujos/01-04-renap-responde-503-503.png)

<details>
<summary>Las otras 4 capturas de esta carpeta</summary>

- [El representante obtiene su cuenta de ciudadano.](../evidencia/flujos/01-01-registrar-representante-201-o-409.png)
- [El inicio de sesión emite un token con vigencia limitada.](../evidencia/flujos/01-02-login-representante.png)
- [RENAP impide registrar un CUI inhabilitado.](../evidencia/flujos/01-03-cui-inhabilitado-en-renap-422.png)
- [La consulta se interrumpe al alcanzar el tiempo máximo de espera.](../evidencia/flujos/01-05-renap-lento-corta-por-timeout-503.png)

</details>

---

## 9.2 Elección, centros y mesas · 02 Elección y centros
> [!NOTE]
> **Qué demuestra:** la fase y el reloj se evalúan en un solo lugar, y la base impide datos inconsistentes aunque dos administradores actúen a la vez.

El administrador crea la elección con su calendario (`ElectionCalendar` valida el orden de los plazos) y arma la estructura de centros y mesas. `TerritoryVerifier` comprueba contra el catálogo de RENAP que el municipio pertenezca al departamento. La base impide una segunda elección sin publicar (409) y los códigos repetidos.

La fase y el reloj se evalúan en un solo lugar, `ElectionGuard`, detrás de `IElectionGuard`. Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. Por eso "abrir" en CONFIGURACION responde 409 con un mensaje que dice qué falta. Los cambios de estructura pasan por `StructureChangeGuard`, que toma `FOR UPDATE` sobre la elección para no cruzarse con quien programa o registra una alcaldía.

![02 Elección y centros](../diagramas/31-http-eleccion-y-centros.svg)

**Evidencia en Postman · 02 Elección y centros**

![Solo puede existir una elección pendiente de publicación.](../evidencia/flujos/02-02-segunda-eleccion-sin-publicar-409.png)

<details>
<summary>Las otras 5 capturas de esta carpeta</summary>

- [El administrador crea la elección con sus plazos.](../evidencia/flujos/02-01-crear-eleccion-201.png)
- [Un ciudadano carece de permisos para crear elecciones.](../evidencia/flujos/02-03-crear-eleccion-como-ciudadano-403.png)
- [El municipio debe pertenecer al departamento indicado.](../evidencia/flujos/02-04-municipio-fuera-del-departamento-422.png)
- [La consulta agrupa las mesas por centro.](../evidencia/flujos/02-05-centros-y-mesas.png)
- [Una elección en configuración aún no admite apertura.](../evidencia/flujos/02-06-abrir-en-configuracion-409.png)

</details>

---

## 9.3 Partidos y revisión · 03 Partidos
> [!NOTE]
> **Qué demuestra:** los archivos viven fuera del backend, se validan por su contenido real y lo privado no se revela ni siquiera con un 403 (D7 y D8).

`RegisterPartyUseCase` recibe el formulario con logo y documento. `FileKind.detect` valida el tipo real por la firma de los bytes y el tamaño. `RequestFiles` sube los archivos a S3 antes de la transacción y los borra si la escritura falla. El plazo se valida antes de subir y otra vez dentro de la transacción, bajo `FOR SHARE`.

Partidos y candidaturas comparten un mismo proceso de revisión, `ReviewProcess`, por composición. Cada transición queda en `review_records`.

![Estados de partidos y candidaturas](../diagramas/05-estados-solicitud.svg)

La visibilidad la decide `RequestAccess`: el público solo ve lo aprobado y lo que no puede ver responde 404, para no revelar que existe. El logo de un partido aprobado es público; el documento legal solo lo descargan el representante, los revisores y el administrador. Cada decisión del revisor publica `PartyReviewed` y el correo sale después del commit (9.8).

![03 Partidos](../diagramas/32-http-partidos.svg)

**Evidencia en Postman · 03 Partidos**

![El contenido del archivo debe corresponder al formato del logo.](../evidencia/flujos/03-01-pdf-presentado-como-logo-422.png)

<details>
<summary>Las otras 8 capturas de esta carpeta</summary>

- [La API rechaza un logo de 3 MB.](../evidencia/flujos/03-02-logo-de-3-mb-413.png)
- [El representante inscribe el partido con su documentación.](../evidencia/flujos/03-03-inscribir-partido-201.png)
- [La consulta pública excluye las solicitudes pendientes.](../evidencia/flujos/03-04-pendiente-no-es-publico-404.png)
- [El revisor solicita una corrección motivada.](../evidencia/flujos/03-05-observar-200.png)
- [El representante corrige y reenvía la solicitud.](../evidencia/flujos/03-06-corregir-y-reenviar-200.png)
- [El revisor aprueba la versión corregida.](../evidencia/flujos/03-07-aprobar-200.png)
- [El historial conserva las decisiones sobre el partido.](../evidencia/flujos/03-08-estado-e-historial-200.png)
- [La consulta anónima no revela el documento legal.](../evidencia/flujos/03-09-documento-sin-sesion-404.png)

</details>

---

## 9.4 Candidaturas · 04 Candidaturas
> [!NOTE]
> **Qué demuestra:** las reglas de la candidatura viven en el dominio y la inversión de dependencia rompe el ciclo entre `elections` y `partidos` (D1).

`RegisterCandidacyUseCase` exige un partido aprobado del representante, valida al candidato en RENAP (habilitado y con 18 años al inicio de la jornada, una regla que vive en un solo lugar) y rechaza al propio representante como candidato. La alcaldía exige que el municipio tenga centros.

Aquí se ve la inversión de dependencia de [4.2](1-problema-y-decisiones.md#42-módulos-y-contratos): para programar, `elections` pregunta por candidaturas aprobadas a través de `ICandidacyFacts`, que implementa `partidos`. Por la misma razón, borrar el último centro de un municipio con una alcaldía activa responde 409.

![04 Candidaturas](../diagramas/33-http-candidaturas.svg)

**Evidencia en Postman · 04 Candidaturas**

![El partido solo admite una candidatura presidencial.](../evidencia/flujos/04-04-otra-presidencia-del-mismo-partido-409.png)

<details>
<summary>Las otras 5 capturas de esta carpeta</summary>

- [La candidatura requiere mayoría de edad.](../evidencia/flujos/04-01-candidato-menor-de-edad-422.png)
- [El representante no puede postularse por su partido.](../evidencia/flujos/04-02-el-representante-como-candidato-422.png)
- [Se registra la fórmula presidencial.](../evidencia/flujos/04-03-presidencia-201.png)
- [La candidatura municipal requiere conservar al menos un centro.](../evidencia/flujos/04-05-eliminar-el-ultimo-centro-del-municipio-409.png)
- [La consulta pública muestra la candidatura municipal aprobada.](../evidencia/flujos/04-06-alcaldias-del-municipio-publico.png)

</details>

---

## 9.5 Programar y empadronarse: modelo de consistencia · 05 Programación y padrón
> [!NOTE]
> **Qué demuestra:** con 50 solicitudes sobre 10 lugares quedan exactamente 10 empadronados: decide la base, no el código (D4).

**Programar.** `TransitionElectionUseCase` lee la elección con `FOR UPDATE` y llama a `Election.schedule`, que verifica las condiciones del enunciado. Después del commit publica `ElectionProgrammed`: `PadronListener` copia las mesas a `table_seats` y `VotingListener` copia las candidaturas aprobadas a `ballot_options`. Lo PENDIENTE u OBSERVADO queda fuera.

![Estados de la elección](../diagramas/04-estados-eleccion.svg)

![Programar y cerrar](../diagramas/08-secuencia-programar-cerrar.svg)

**Empadronarse sin pasarse del cupo.** El ciudadano recibe la mesa de su municipio con más lugares libres ([criterio de D4](1-problema-y-decisiones.md#d4--cómo-se-evita-pasarse-del-cupo)). El cupo se toma con un `UPDATE` condicional, y la base atiende de a una las solicitudes sobre la misma fila:

```sql
UPDATE padron.table_seats SET occupied = occupied + 1
WHERE id = :id AND occupied < capacity
```

Si devuelve 0 filas, se prueba la siguiente mesa; si ninguna tiene lugar, 422 "sin cupo". El lugar y el registro en el padrón se confirman en la misma transacción: si uno falla, ninguno se conserva.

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

**Evidencia en Postman · 05 Programación y padrón**

![La inscripción asigna centro y mesa al ciudadano.](../evidencia/flujos/05-02-empadronarse-201.png)

<details>
<summary>Las otras 4 capturas de esta carpeta</summary>

- [El administrador programa la elección al vencer el plazo de candidaturas.](../evidencia/flujos/05-01-programar-200.png)
- [La API impide un segundo empadronamiento.](../evidencia/flujos/05-03-empadronarse-otra-vez-409.png)
- [El ciudadano consulta su asignación.](../evidencia/flujos/05-04-mi-empadronamiento-200.png)
- [El administrador comprueba la ocupación de las mesas.](../evidencia/flujos/05-05-ocupacion-de-mesas-admin.png)

</details>

---

## 9.6 Jornada y voto: privacidad del voto · 06 Jornada y voto
> [!NOTE]
> **Qué demuestra:** una sola papeleta por ciudadano y ningún camino entre quién votó y qué votó (D5).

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

> [!WARNING]
> **Riesgo residual, documentado.** Mientras la elección está abierta, alguien con credenciales de la base podría intentar unir filas por el id de transacción. Es inherente a la atomicidad que exige el enunciado y desaparece al cerrar ([ADR-0004](../adr/0004-privacidad-del-voto.md)).

**Evidencia en Postman · 06 Jornada y voto**

![El voto se registra con una respuesta 201 sin cuerpo.](../evidencia/flujos/06-04-votar-201-sin-cuerpo.png)

<details>
<summary>Las otras 4 capturas de esta carpeta</summary>

- [La consulta pública muestra la participación de la jornada.](../evidencia/flujos/06-01-participacion-publica-200.png)
- [La papeleta contiene las opciones disponibles para el municipio.](../evidencia/flujos/06-02-mi-papeleta-200.png)
- [La API exige una selección para la alcaldía.](../evidencia/flujos/06-03-papeleta-sin-alcaldia-422.png)
- [La API rechaza un segundo voto del mismo ciudadano.](../evidencia/flujos/06-05-votar-otra-vez-409.png)

</details>

---

## 9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados
> [!NOTE]
> **Qué demuestra:** el escrutinio cuenta exactamente lo confirmado y los resultados se publican en orden, en JSON o PDF.

Cerrar toma `FOR UPDATE` sobre la elección y espera a los votos en curso, que tienen `FOR SHARE`: el escrutinio cuenta exactamente lo confirmado. Después del commit, `ElectionClosed` dispara dos reacciones: `BallotShuffler` reordena las papeletas y `Scrutiny` consolida los conteos de `IBallotTally` en `results.tally_rows`, con los ceros y los blancos.

Los resultados pasan por SIN_PUBLICAR, PRELIMINAR y DEFINITIVO sobre las mismas filas: preliminares y definitivos son el mismo conteo y solo cambia su estado de publicación. Publicar los definitivos antes de los preliminares responde 409. `Percentage` calcula sobre las papeletas del ámbito, incluido el blanco, con dos decimales. El mismo endpoint responde JSON o PDF (`OpenPdfResultsRenderer`) según el `Accept`, y el PDF solo existe con resultados definitivos.

![07 Cierre y resultados](../diagramas/36-http-resultados.svg)

**Evidencia en Postman · 07 Cierre y resultados**

![La publicación definitiva requiere resultados preliminares.](../evidencia/flujos/07-02-publicar-definitivos-antes-de-preliminares-409.png)

<details>
<summary>Las otras 5 capturas de esta carpeta</summary>

- [El administrador cierra la jornada.](../evidencia/flujos/07-01-cerrar-jornada-200.png)
- [La consulta pública muestra el escrutinio preliminar.](../evidencia/flujos/07-03-resultados-preliminares-200.png)
- [El PDF se habilita al publicar los resultados definitivos.](../evidencia/flujos/07-04-pdf-antes-de-definitivos-409.png)
- [La consulta muestra el escrutinio definitivo.](../evidencia/flujos/07-05-resultados-definitivos-200.png)
- [La API entrega el informe definitivo en PDF.](../evidencia/flujos/07-06-resultados-definitivos-en-pdf-200.png)

</details>

---

## 9.8 Correos y registro de notificaciones · 08 Correos
> [!NOTE]
> **Qué demuestra:** el correo sale después del trámite, queda registrado con su estado y, si falla, se reintenta sin revertir nada (D7).

La revisión guarda su cambio y el evento `RevisionResuelta` en la misma transacción. `OutboxRelay` lo envía a RabbitMQ y `NotificationsListener`, en `notifications-service`, anota su `eventId` y guarda el aviso PENDIENTE; si el evento llega repetido, no hace nada. `NotificationDelivery` busca el correo en su copia `contacts` y lo envía después. `CitizenEnrolled` sigue el mismo camino.

Cada aviso queda en `notifications.notifications` con destinatario, trámite, estado (PENDIENTE, ENVIADA o FALLIDA), intentos y fecha. Si el SMTP falla, el aviso sigue PENDIENTE y se reintenta con espera creciente; tras 5 intentos queda FALLIDA. El trámite nunca se revierte (C4), tampoco si RabbitMQ está caído: el evento espera en el Outbox. El correo de empadronamiento dice centro y mesa, nunca preferencias. El administrador consulta el registro en `GET /api/v1/notifications` y los correos se ven en Mailpit.

El diagrama y las capturas de esta sección son de la versión 1.0.0. Los eventos, en el [catálogo](6-catalogo-de-eventos.md).

![08 Correos](../diagramas/37-http-notificaciones.svg)

**Evidencia en Postman · 08 Correos en Mailpit**

![El administrador consulta el estado de los envíos.](../evidencia/flujos/08-02-registro-de-notificaciones-admin.png)

<details>
<summary>La otra captura de esta carpeta</summary>

- [Mailpit recibe las notificaciones de la elección.](../evidencia/flujos/08-01-correos-recibidos.png)

</details>

---

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)
