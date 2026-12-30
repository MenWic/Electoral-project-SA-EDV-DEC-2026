# Parte III · El sistema en funcionamiento

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - El recorrido sigue **la vida de una elección**, de su creación a sus resultados, en el mismo orden que las carpetas 00 a 09 de la colección de Postman.
> - Cada sección dice **qué demuestra**, qué servicio y clase responden y **qué decisión de la Parte I** se ve en acción.
> - Los momentos difíciles se provocan a propósito: **una SAGA que se compensa (9.5)**, **un circuito que se abre y se cierra (9.5b)**, **un evento repetido (9.8)** y **peticiones que se saltan el Gateway (9.9)**.

La colección está en `postman/` ([cómo usarla](../../postman/README.md)) y todas sus peticiones entran por el Gateway, salvo las de la carpeta 09. Las tarjetas de petición y respuesta copian respuestas reales de una corrida completa contra RENAP y terminan con la clase que responde.

Casi todas las secciones cierran con su **evidencia en Postman**: una captura a la vista y las demás en una lista. [docs/evidencia/flujos](../evidencia/flujos/README.md) dice qué muestra cada una y con qué versión se tomó.

![Recorrido de la demostración](../diagramas/12-recorrido-de-la-demo.svg)

## 9.0 Arranque y salud · 00 Salud
> [!NOTE]
> **Qué demuestra:** cada servicio prepara su propia base, se anuncia en Eureka y se declara listo solo cuando puede atender.

Antes de la primera petición, cada servicio hace lo mismo por su cuenta:

1. **Crea sus tablas.** Flyway aplica solo sus migraciones, en su base y con su usuario. Con el perfil `demo` agrega su parte de la elección `GT-2026-DEMO`, ya publicada. Si una migración falla, ese servicio no arranca: nunca queda una base a medias.
2. **Crea las cuentas del personal.** Solo `electoral-api`: `StaffInitializer` lee `ADMIN_USERNAME`, `ADMIN_PASSWORD` y `REVIEWERS` y crea las que faltan. Reiniciar no duplica ni cambia contraseñas.
3. **Declara sus colas.** `EventTopology` crea el exchange, la cola del servicio y la de fallidos si no existen, así el orden de arranque no importa.
4. **Se registra en Eureka.** Desde ahí lo encuentran el Gateway y los demás.

![Panel de Eureka con los cinco servicios registrados](../evidencia/08-eureka.png)

`GET /actuator/health/readiness` responde UP cuando la base del servicio contesta. RENAP, RabbitMQ, el correo y S3 no cuentan: si uno cae, el servicio sigue atendiendo lo que no depende de él ([4.6](1-problema-y-decisiones.md#46-qué-pasa-si-algo-cae)).

La carpeta 00 comprueba la salud y que una ruta protegida sin token responda 401 con Problem Details. Ese 401 lo da el Gateway, antes de llamar a ningún servicio.

---

## 9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas
> [!NOTE]
> **Qué demuestra:** RENAP se consulta bajo demanda, detrás de una capa anticorrupción, y sus fallos se convierten en 503 sin dejar nada a medias.

El ciudadano se registra con CUI, correo y contraseña: `RegisterCitizenUseCase` consulta RENAP por medio de `ICitizenRegistry` y solo crea la cuenta si el CUI existe y está habilitado. El login no llama a RENAP.

Los casos negativos de la carpeta muestran la integración bajo fallo: los CUI reservados `9999999990001`, `9999999990002` y `9999999990003` producen un 503 inmediato, un 500 inmediato y un 503 tras 30 segundos en RENAP. La API responde siempre 503 en Problem Details, dentro de su propio tiempo de espera, y sin registrar nada.

![00 Salud y 01 Cuentas](../diagramas/30-http-salud-y-cuentas.svg)

**Estrategia de integración con RENAP.** Dos servicios la aplican. `electoral-api` consulta ciudadanos y territorio para cuentas, centros y candidaturas; `enrollment-service` consulta solo ciudadanos, para empadronar. Cada uno tiene su propio `civilregistry` y su propio token, y pide solo el permiso que necesita. Pasar por el monolito habría expuesto datos personales en una ruta interna y habría hecho que un RENAP lento pareciera un monolito lento ([ADR-0010](../adr/0010-saga-del-empadronamiento.md)).

| Tema | Cómo se resuelve |
|---|---|
| Estrategia | Consulta bajo demanda por CUI en el momento del trámite. Se guarda solo lo que una regla necesita: municipio y habilitación al empadronarse, nombre y fecha de nacimiento en la candidatura. Los catálogos territoriales se cargan al primer uso y vencen en 24 horas; si la renovación falla, se usa la última copia, se registra una advertencia y se vuelve a pedir en un minuto |
| Duplicados | No hay copia del registro que pueda duplicarse. Las reglas de unicidad (una cuenta por CUI, un empadronamiento por elección, una candidatura activa por ciudadano) las imponen restricciones con nombre en la base |
| Vigencia | Cuenta: al crearla. Candidatura: al registrar y al reenviar. Empadronamiento: al empadronarse, y esa fotografía vale para toda la elección |
| Errores de conexión | Tiempos de espera configurables: 2 s de conexión y 5 s de lectura en `electoral-api`; 1 s y 4 s en `enrollment-service`, para que el empadronamiento quepa en su límite de 12 s. Quien espera el token que renueva otra solicitud renuncia a los 2 s. 403, 429, 500, 503, red y timeout → 503. CUI inexistente → 422. Token vencido → se pide uno nuevo una sola vez. Sin reintentos automáticos y nunca dentro de una transacción: RENAP se consulta antes de abrirla, así un RENAP lento no retiene conexiones ni bloqueos |
| Datos personales | Se guarda lo mínimo. El CUI viaja en el cuerpo de una petición `QUERY`, no en la URL, y no se escribe en los logs. Las credenciales solo llegan por variables de entorno |
| Aislamiento | Solo `civilregistry` conoce RENAP: `RenapClient` hace la petición, `RenapTokenProvider` mantiene el token OAuth 2.0 en caché hasta 1 minuto antes de vencer, y `RenapCitizenRegistry` y `RenapTerritoryCatalog` (este, solo en `electoral-api`) traducen su modelo al nuestro |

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

La fase y el reloj se evalúan en un solo lugar, `ElectionGuard`, detrás de `IElectionGuard`. Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. Por eso "abrir" en CONFIGURACION responde 409 con un mensaje que dice qué falta. Los cambios de estructura pasan por `StructureChangeGuard`, que bloquea la elección en exclusiva para no cruzarse con quien programa o registra una alcaldía.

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
> **Qué demuestra:** los archivos viven fuera del backend, se validan por su contenido real y lo privado no se revela ni siquiera con un 403.

`RegisterPartyUseCase` recibe el formulario con logo y documento. `FileKind.detect` valida el tipo real por la firma de los bytes y el tamaño. `RequestFiles` sube los archivos a S3 antes de la transacción y los borra si la escritura falla. El plazo se valida antes de subir y otra vez dentro de la transacción, bajo `FOR SHARE`.

Partidos y candidaturas comparten un mismo proceso de revisión, `ReviewProcess`, por composición. Cada transición queda en `review_records`.

**Medido.** Ocho revisores deciden la misma solicitud a la vez: se acepta una decisión y las otras siete se rechazan. `ReviewProcess` decide siempre sobre el estado vigente, porque la fila se bloquea antes de leerla.

![Estados de partidos y candidaturas](../diagramas/05-estados-solicitud.svg)

La visibilidad la decide `RequestAccess`: el público solo ve lo aprobado y lo que no puede ver responde 404, para no revelar que existe. El logo de un partido aprobado es público; el documento legal solo lo descargan el representante, los revisores y el administrador. Sin token, el Gateway responde 401 antes. Cada decisión del revisor guarda el evento `RevisionResuelta` en el Outbox, en la misma transacción, y `notifications-service` envía el correo ([9.8](#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos)).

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
- [Sin token, el Gateway no entrega el documento legal.](../evidencia/flujos/03-09-documento-sin-sesion-401.png)

</details>

---

## 9.4 Candidaturas · 04 Candidaturas
> [!NOTE]
> **Qué demuestra:** las reglas de la candidatura viven en el dominio y la inversión de dependencia rompe el ciclo entre `elections` y `partidos`, que siguen juntos en `electoral-api`.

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
> **Qué demuestra:** un trámite repartido en dos servicios termina completo o no deja nada, y el cupo nunca se excede ([D10](1-problema-y-decisiones.md#d10--quién-conduce-el-empadronamiento) y [D15](1-problema-y-decisiones.md#d15--qué-se-bloquea-para-no-pasarse-del-cupo)).

**Programar.** `TransitionElectionUseCase` bloquea la elección y llama a `Election.schedule`, que verifica las condiciones para programarla. En la misma transacción guarda `EleccionProgramada` en el Outbox. Con ese evento `enrollment-service` abre el empadronamiento y `voting-service` arma la papeleta con las candidaturas aprobadas. Lo PENDIENTE u OBSERVADO queda fuera.

![Estados de la elección](../diagramas/arquitectura/08-estados-eleccion.svg)

**Empadronarse, cuando todo sale bien.** `EnrollCitizenUseCase` conduce el trámite. Guarda cada paso, y anota que va a reservar **antes** de llamar: así, una caída a la mitad deja escrito que quizá haya un lugar que devolver. Ninguna transacción queda abierta mientras se espera a RENAP o a `electoral-api`.

![SAGA del empadronamiento, camino exitoso](../diagramas/06-secuencia-saga-exitosa.svg)

**Cuando algo falla después de reservar.** No existe un `ROLLBACK` que cruce dos bases, así que el lugar se devuelve con otra operación: la compensación. Hay dos casos:

- **A.** El lugar quedó reservado y falla el registro en el padrón. Se libera en la misma petición y el ciudadano recibe 503.
- **B.** `electoral-api` no contestó. No se sabe si llegó a reservar, y suponer que no perdería un lugar. El ciudadano recibe 504 con el id de su solicitud, y `SagaRecovery` libera el lugar en segundo plano, cada 5 segundos hasta lograrlo.

![SAGA del empadronamiento, caminos compensados](../diagramas/06b-secuencia-saga-compensada.svg)

`electoral-api` no sabe que participa en una SAGA: solo reserva y libera lugares por un identificador. Repetir cualquiera de las dos no cambia el resultado, y si la liberación llega antes que su reserva, `ReleaseSeatUseCase` deja una marca que rechaza la reserva atrasada. Por eso, ante la duda, se libera sin preguntar primero: el resultado es el mismo si la reserva llegó o no.

**El orden de los pasos.** Primero va lo que puede rechazarse sin dejar nada (plazo y RENAP), luego lo que se puede deshacer (reservar) y al final lo que ya no se deshace (registrar el padrón). Después de registrar solo queda avisar, y ese aviso se reintenta hasta que llega.

![Estados de la SAGA](../diagramas/arquitectura/06-estados-saga.svg)

**Consultar cómo terminó.** El ciudadano ve la suya en `GET /api/v1/elections/{code}/enrollment-requests/me`, y el administrador, todas en `/enrollment-requests`, con su estado, sus pasos y el motivo.

![05 Programación y padrón](../diagramas/34-http-padron.svg)

Para verlo, el registro del ciudadano `electoral.demo.failing-cui` falla siempre después de reservar. Lo provoca `FailingEnrollmentDemoAdapter`, que solo existe con el perfil `demo`.

**El lugar reservado sin empadronamiento confirmado.** Entre que `electoral-api` reserva y `enrollment-service` registra, el lugar está ocupado y todavía no hay un empadronado. En la corrida de evidencia esa ventana dura unas decenas de milisegundos. Si hay que compensar, dura hasta que se libere: en la misma petición, o en la siguiente vuelta de `SagaRecovery`. Si el servicio cae a la mitad, la recuperación toma la SAGA cuando vencen sus 12 segundos.

![Ventana de la reserva](../diagramas/conceptos/06-ventana-de-la-reserva.svg)

| Reporte | Qué cuenta | Qué se ve durante la ventana |
|---|---|---|
| `GET /elections/{code}/table-occupancy`, de `electoral-api` | Lugares tomados, confirmados o no | El lugar ya aparece ocupado |
| `GET /elections/{code}/enrollments`, de `enrollment-service` | Empadronados en `totalEnrolled` y lugares libres en `totalAvailable` | `totalEnrolled` puede ser menor que los lugares ocupados, nunca mayor |

Se eligió contar de más y no de menos: el error posible es rechazar a alguien por un lugar que se está liberando, nunca asignar dos veces el mismo.

**El cupo con muchas solicitudes a la vez.** `ReserveSeatUseCase` bloquea una sola mesa con `FOR NO KEY UPDATE`, `VotingTable.reserve` decide si queda lugar y la base lo respalda con `CHECK (occupied <= capacity)`. Cada solicitud empieza por una mesa distinta según el id de su SAGA, así no forman una sola fila.

**Medido.** 120 ciudadanos se empadronan a la vez en dos mesas que suman 40 lugares ([condiciones](4-operacion-y-evidencia.md#121-lo-que-se-midió)):

| Dónde se cuenta | Resultado |
|---|---|
| Respuestas | 40 con 201 y 80 con 422 por falta de cupo, todas en 2.1 s |
| Lugares ocupados en `electoral-api` | 40 |
| Empadronados en `enrollment-service` | 40 |
| Copia del padrón en `voting-service` | 40 |

Sin competencia, empadronarse tarda unos 220 ms, y la mayor parte es la consulta a RENAP.

**Modelo de consistencia en una tabla**

| Garantía | Mecanismo | Dónde |
|---|---|---|
| El cupo nunca se excede | Una mesa bloqueada, regla en el dominio y `CHECK` | `ReserveSeatUseCase`, `VotingTable.reserve` |
| Lugar y padrón, los dos o ninguno | SAGA con compensación | `EnrollCitizenUseCase`, `SeatCompensation`, `SagaRecovery` |
| Padrón, fin de la SAGA y evento juntos | Una transacción local | `EnrollCitizenUseCase.register` |
| Un empadronamiento por ciudadano, aunque envíe dos a la vez | Restricción única e índice parcial de SAGA viva | `uk_enrollments_citizen`, `uk_enrollment_sagas_live` |
| Una papeleta por ciudadano | Clave primaria en la misma transacción que la papeleta | `CastVoteUseCase` |
| Ninguna operación cruza un cambio de fase | `FOR SHARE` en las operaciones y bloqueo exclusivo en las transiciones, en cada base | `ElectionGuard.lockAndCheck`, `VotingDay.close` |
| Ningún hecho confirmado se pierde | El evento se guarda con el cambio y se envía después | `OutboxWriter`, `OutboxRelay` |
| Ningún evento se aplica dos veces | Su `eventId` se guarda con el efecto | `IncomingEvents`, `pk_processed_events` |

Dentro de un servicio la consistencia es inmediata. Entre servicios es **eventual**: cerca de un segundo, lo que tarda el Outbox en enviar. Con RabbitMQ detenido la espera crece, pero no se pierde nada ([medido en 9.8](#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos)).

**Evidencia en Postman · 05 Programación y padrón**

![La solicitud quedó COMPENSADA, con su motivo y la hora de cada paso.](../evidencia/flujos/05-03-solicitud-compensada-200.png)

<details>
<summary>Las otras 4 capturas de esta carpeta</summary>

- [El registro en el padrón falla después de reservar: 503, y el aviso de que el lugar se liberó.](../evidencia/flujos/05-02-falla-despues-de-reservar-503.png)
- [El empadronamiento completo responde con el centro y la mesa asignados.](../evidencia/flujos/05-04-empadronarse-201.png)
- [Un ciudadano solo se empadrona una vez por elección.](../evidencia/flujos/05-06-empadronarse-otra-vez-409.png)
- [El reporte del administrador reúne empadronados y lugares libres.](../evidencia/flujos/05-07-reporte-del-padron.png)

</details>

---

## 9.5b Cuando electoral-api no responde · 05b Circuito abierto
> [!NOTE]
> **Qué demuestra:** un servicio caído se detecta, se deja de llamar y se vuelve a usar solo cuando responde ([D14](1-problema-y-decisiones.md#d14--qué-hacer-cuando-el-otro-no-responde)).

Se detiene `electoral-api` con la elección PROGRAMADA. Solo se protege la llamada que lo necesita: `SeatReservationsHttpAdapter` lleva por fuera los reintentos y por dentro el circuito, así que cada intento cuenta.

![Estados del circuito](../diagramas/arquitectura/07-circuito.svg)

| Qué | Valor | Por qué |
|---|---|---|
| Tiempo máximo por llamada | 500 ms para conectar y 1 s para leer | Reservar toma milisegundos: esperar más no ayuda |
| Reintentos | 2, tras 200 y 400 ms, solo ante 503, tiempo agotado o conexión rechazada | Cubre un fallo de un instante. Un 400, 401, 403, 404 o 409 daría lo mismo otra vez |
| Se abre | Con 60 % o más de fallos en las últimas 10 llamadas, desde la sexta | Una solicitud gasta hasta tres intentos: una sola nunca cierra el paso a las demás, y dos seguidas sin respuesta siempre lo abren |
| Espera abierto | 10 s | Da tiempo a reiniciar sin que nadie espere |
| Prueba | 2 llamadas reales | Si las dos responden, se cierra |

![05b Circuito abierto](../diagramas/34b-http-circuito.svg)

Con el circuito abierto el empadronamiento responde 503 sin llamar: `electoral-api` no recibe carga mientras se recupera. La SAGA queda FALLIDA y no compensada, porque ningún intento llegó a salir o a conectarse y no hay nada que devolver.

**Todos los límites, en un solo lugar.** Cada servicio reúne los suyos en una sección de su configuración, con el porqué al lado. Se ajustan desde `.env`, sin compilar; [`.env.example`](../../.env.example) los lista todos.

| Límite | Valor | Por qué |
|---|---|---|
| Conexiones del Gateway | 50 por servicio, 200 en total | La biblioteca abre 5 y atendería de cinco en cinco. Con un cupo por servicio, uno lento no deja sin conexiones a los demás ([ADR-0015](../adr/0015-conexiones-del-gateway.md)) |
| Espera por una conexión libre | 2 s | Con el cupo lleno conviene un 503 pronto que una fila que no avanza |
| Respuesta en el Gateway | 15 s | Más que los 12 s de empadronarse: el que decide rendirse es el servicio, que sabe qué quedó hecho. Excepción: una candidatura consulta RENAP y sube dos archivos; con ambos al límite, el Gateway responde 504 antes |
| Empadronarse, completo | 12 s | Una persona espera ese tiempo, no más. Lo que ya no cabe no se inicia |
| Reservar o liberar, con reintentos | 5.2 s | Tres intentos de hasta 1.5 s y sus dos pausas suman 5.1 s |
| Token de RENAP renovado por otra solicitud | 2 s | Sin tope, la espera ajena se sumaría a la propia |
| Subir o leer un archivo | 6 s | Una solicitud sube hasta dos: 12 s en total |

Los tiempos encajan uno dentro de otro. Empadronarse tiene un presupuesto de 12 s y la reserva aparta su parte desde el inicio: si RENAP se come el resto, se responde 503 sin haber pedido un lugar que después habría que devolver.

![Presupuesto de tiempo del empadronamiento](../diagramas/conceptos/11-presupuesto-de-tiempo.svg)

El **segundo patrón** es el *fallback* del reporte del padrón. Los empadronados son de `enrollment-service` y se entregan siempre; la ocupación es de `electoral-api` y, si no responde, va vacía con `occupancyKnown: false`. El reporte avisa que le falta un dato y no lo inventa.

![Log de enrollment-service con el circuito abriéndose y cerrándose](../evidencia/11-circuito.png)

El 422 del final también es una buena respuesta: la mesa ya estaba llena. Un rechazo del negocio no cuenta como fallo.

**Medido.** [Condiciones](4-operacion-y-evidencia.md#121-lo-que-se-midió) de cada prueba:

| Qué se provocó | Qué pasó |
|---|---|
| `electoral-api` detenido y encendido de nuevo durante la colección | El circuito estuvo abierto 14 s, probó y se cerró solo |
| `electoral-api` encendido pero sin contestar, con 6 solicitudes a la vez | Las 6 reciben 504 en 1.4 s y abren el circuito. Las 6 siguientes reciben 503 en 0.2 s, casi todo de la consulta a RENAP. Al volver a contestar, las 6 reservas dudosas quedaron COMPENSADAS y ningún lugar se perdió |
| Lo mismo, con solicitudes una tras otra | La primera gasta sus tres intentos y recibe 504 en 3.8 s, la segunda abre el circuito y la tercera recibe 503 en 0.2 s |
| 300 votos mientras `electoral-api` no contesta | 300 aceptados: votar no depende de él |
| 100 solicitudes a la vez por el Gateway a un servicio que tarda 1 s | 20.1 s con las 5 conexiones que abre la biblioteca y 2.2 s con 50 |

**Evidencia en Postman · 05b Circuito abierto**

![Sin electoral-api, el reporte entrega los empadronados y declara que no conoce la ocupación.](../evidencia/flujos/05b-04-reporte-sin-ocupacion-200.png)

<details>
<summary>Las otras 3 capturas de esta carpeta</summary>

- [Con electoral-api detenido, la primera solicitud agota sus tres intentos: 503 en 818 ms.](../evidencia/flujos/05b-01-sin-electoral-api-503.png)
- [Con el circuito abierto, el mismo 503 llega sin llamar, en 189 ms.](../evidencia/flujos/05b-02-circuito-abierto-503.png)
- [El circuito se cerró: electoral-api vuelve a contestar que no hay lugares.](../evidencia/flujos/05b-06-circuito-cerrado-422.png)

</details>

---

## 9.6 Jornada y voto: privacidad del voto · 06 Jornada y voto
> [!NOTE]
> **Qué demuestra:** una sola papeleta por ciudadano y ningún servicio donde se pueda leer quién votó por qué.

`voting-service` atiende la jornada solo. Tiene su copia de la elección, de la papeleta y de quién puede votar, así que votar no llama a ningún otro servicio ([D11](1-problema-y-decisiones.md#d11--de-dónde-saca-votación-los-datos-de-otros)). Con la elección ABIERTA, la participación es pública por nación, departamento y municipio, sin preferencias. `CastBallot.cast` exige una opción por cargo, una candidatura o el blanco; omitir un cargo da 422.

![Secuencia del voto](../diagramas/07-secuencia-voto.svg)

**Una sola papeleta.** Participación y papeleta se insertan en la misma transacción. Un segundo envío choca con la clave primaria de participación y responde 409.

**Medido.** La misma cuenta envía 50 papeletas a la vez: una recibe 201 y 49 reciben 409. Con 1000 votantes distintos, 50 a la vez, entran los 1000 en 3.1 s, con tantas participaciones como papeletas ([condiciones](4-operacion-y-evidencia.md#121-lo-que-se-midió)).

**Votar a tiempo.** Manda la hora de cierre de la copia: si `EleccionCerrada` se atrasa, desde `closesAt` tampoco se acepta un voto.

![06 Jornada y voto](../diagramas/35-http-voto.svg)

### Modelo de privacidad del voto
Repartir el sistema agrega lugares por donde se podría filtrar un voto: otras bases, mensajes, más logs y un `traceId` que une lo que pasa en varios servicios. La regla es que **quién votó y qué se votó solo existen en `voting-service`, separados, y nada que los una sale de ahí**.

**Qué sabe cada servicio**

| Servicio | Sabe quién es | Sabe que votó | Ve papeletas |
|---|---|---|---|
| `electoral-api` | Sí, cuenta y CUI | No | No |
| `enrollment-service` | Sí, padrón con CUI | No | No |
| `voting-service` | Guarda solo un número de cuenta. El CUI le llega en el token y no lo almacena | Sí | Sí, sin dueño |
| `notifications-service` | Cuenta y correo | No | No |
| `gateway` | La cuenta del token, de paso | Reenvía la petición y no la registra | No la guarda |

**Cómo se cierra cada camino**

| Camino para relacionarlos | Medida |
|---|---|
| Una columna o clave foránea | No existe. La papeleta solo tiene id, elección, municipio y selecciones |
| La hora | Ni participación ni papeleta la guardan |
| El orden del id | `UUID.randomUUID()` (v4, aleatorio), nunca una secuencia |
| Orden físico e id de transacción | Al cerrar, las papeletas se reescriben en orden aleatorio |
| Eventos | Votar no publica ninguno, y ningún evento lleva selecciones |
| Correos | Votar no envía ninguno |
| Logs y `traceId` | Ni el Gateway ni `voting-service` registran la petición de votar. PostgreSQL no escribe los valores de una fila que falla (`log_error_verbosity=terse`) |
| Respuesta | 201 sin cuerpo, id ni `Location` |
| Reportes | Solo conteos por municipio, departamento y nación |
| Otra base | Cada usuario de PostgreSQL solo se conecta a la suya |

**Por qué se reordena al cerrar.** PostgreSQL anota en cada fila, en una columna oculta llamada `xmin`, qué transacción la escribió. Participación y papeleta se escriben juntas para que nunca exista una sin la otra, y por eso comparten ese número. Al cerrar, `Scrutiny` copia las papeletas de la elección, las borra y las vuelve a insertar en orden aleatorio dentro de una sola transacción: todas quedan con el mismo `xmin`, distinto del de cualquier participación. El conteo ocurre en esa misma transacción, así que no hay resultados sin reordenamiento previo. Es un criterio propio de este diseño: que la separación entre quién votó y qué se votó también valga dentro de la base.

![Privacidad del voto](../diagramas/conceptos/07-privacidad-del-voto.svg)

> [!WARNING]
> **Lo que queda, documentado.** Las medidas protegen de cualquier usuario del sistema y de los demás servicios. No protegen del todo de alguien con acceso administrativo a la base o al disco de `voting-service`:
> - **Durante la jornada** podría unir una participación con su papeleta por `xmin`. Es el precio de escribirlas juntas, sin lo cual podría existir una participación sin papeleta.
> - **Después del cierre** las filas anteriores ya no aparecen en ninguna consulta, pero sus bytes pueden seguir en los archivos de la base hasta que otros datos los sobrescriban, y en el registro de transacciones hasta que PostgreSQL lo recicla. Limpiar la tabla con `VACUUM` no los borra.
> - **Con muy pocos votantes** en un municipio, el resultado publicado puede revelar un voto. Lo produce publicar resultados por municipio, no la forma de guardarlos.

El porqué está en [ADR-0004](../adr/0004-privacidad-del-voto.md) y, para el rastro tras el cierre, en [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md). Las pruebas lo vigilan: esquema sin columnas de ciudadano, logs sin rastro del voto, ningún evento al votar y ningún `xmin` común después del cierre.

**Evidencia en Postman · 06 Jornada y voto**

![La segunda papeleta del mismo ciudadano se rechaza.](../evidencia/flujos/06-05-votar-otra-vez-409.png)

<details>
<summary>Las otras 4 capturas de esta carpeta</summary>

- [La participación es pública y solo muestra conteos.](../evidencia/flujos/06-01-participacion-publica-200.png)
- [Cada ciudadano recibe las opciones de su municipio.](../evidencia/flujos/06-02-mi-papeleta-200.png)
- [La papeleta exige una opción por cargo.](../evidencia/flujos/06-03-papeleta-sin-alcaldia-422.png)
- [Votar responde 201 sin cuerpo: no hay nada que ligue al votante con su papeleta.](../evidencia/flujos/06-04-votar-201-sin-cuerpo.png)

</details>

---

## 9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados
> [!NOTE]
> **Qué demuestra:** dos servicios cambian de fase por eventos, el escrutinio cuenta exactamente lo confirmado y los resultados se publican en orden, en JSON o PDF.

Cerrar es de `electoral-api` y contar es de `voting-service`. El evento `EleccionCerrada` pasa la posta, y `ResultadosDefinitivosPublicados` la devuelve.

![Secuencia de las fases de la elección](../diagramas/08-secuencia-fases-de-la-eleccion.svg)

Al recibir el cierre, `VotingDay.close` toma `FOR UPDATE` sobre su copia de la elección y espera a los votos en curso, que tienen `FOR SHARE`. Después `Scrutiny` reordena las papeletas y guarda los conteos en `voting.tally_rows`, con los ceros y los blancos. Todo ocurre en una transacción: si algo falla, el evento se reintenta desde el principio.

Los resultados pasan por SIN_PUBLICAR, PRELIMINAR y DEFINITIVO sobre las mismas filas: es el mismo conteo y solo cambia su estado de publicación, en `ResultsPublication`. Publicar los definitivos antes de los preliminares responde 409. `Percentage` calcula sobre las papeletas del ámbito, incluido el blanco, con dos decimales. El mismo endpoint responde JSON o PDF según el `Accept`, y el PDF solo existe con resultados definitivos.

![07 Cierre y resultados](../diagramas/36-http-resultados.svg)

[El informe en PDF](../evidencia/06-resultados-pdf.png) de la elección de demostración.

**Evidencia en Postman · 07 Cierre y resultados**

![Los definitivos no se publican antes que los preliminares.](../evidencia/flujos/07-02-definitivos-antes-de-preliminares-409.png)

<details>
<summary>Las otras 3 capturas de esta carpeta</summary>

- [Los resultados preliminares, con votos y porcentajes.](../evidencia/flujos/07-03-resultados-preliminares-200.png)
- [La misma ruta con `Accept: application/pdf` se rechaza mientras los resultados son preliminares.](../evidencia/flujos/07-04-pdf-antes-de-definitivos-409.png)
- [Los mismos conteos, ya definitivos.](../evidencia/flujos/07-05-resultados-definitivos-200.png)

</details>

---

## 9.8 Correos y registro de notificaciones · 08 Notificaciones y eventos
> [!NOTE]
> **Qué demuestra:** el correo nunca detiene un trámite, se reintenta solo, y un evento repetido no produce un segundo correo ([D12](1-problema-y-decisiones.md#d12--cómo-no-perder-un-evento)).

La revisión guarda su cambio y el evento `RevisionResuelta` en la misma transacción. `OutboxRelay` lo envía a RabbitMQ y `NotificationsListener`, en `notifications-service`, anota su `eventId` y guarda el aviso PENDIENTE. `NotificationDelivery` busca el correo en su copia `contacts` y lo envía después. `EmpadronamientoConfirmado` sigue el mismo camino.

**Si `notifications-service` está detenido**, los mensajes esperan en su cola y se procesan al volver:

![Un mensaje espera en la cola de notifications-service](../evidencia/09-rabbitmq-cola-en-espera.png)

**Medido.** Con RabbitMQ detenido, 10 ciudadanos se empadronan y 200 votan sin un solo error. Los 10 eventos esperan en el Outbox, y 6.7 s después de reiniciar RabbitMQ los 10 ya están en la copia de `voting-service` ([condiciones](4-operacion-y-evidencia.md#121-lo-que-se-midió)).

**Si el correo no sale**, el aviso sigue PENDIENTE y se reintenta a los 10, 20, 40 y 80 segundos. Al quinto intento fallido queda FALLIDA. Esta respuesta de `GET /api/v1/notifications` se tomó apagando y encendiendo Mailpit, y muestra los tres estados: uno que todavía se reintenta, uno que se entregó al quinto intento y uno que los agotó.

![Registro de avisos con los tres estados y sus intentos](../evidencia/05-notificaciones.png)

**Con más de una instancia**, cada aviso lo toma una sola: `claimNextDue` lo aparta 30 segundos y las demás lo saltan. Si esa instancia cae antes de terminar, otra lo retoma al vencer el plazo. Medido con dos instancias: 40 empadronamientos, 40 avisos y 40 correos.

**Si el evento llega dos veces**, el segundo choca con `pk_processed_events` y se descarta. La colección lo comprueba publicando el mismo mensaje dos veces en RabbitMQ: queda un registro y [un solo correo](../evidencia/02-mailpit-bandeja.png).

![08 Notificaciones y eventos](../diagramas/37-http-notificaciones.svg)

El [correo de empadronamiento](../evidencia/03-mailpit-empadronamiento.png) dice centro y mesa, nunca preferencias. Cuando un aviso termina, su cuerpo se borra de la base. El reintento de la entrega y el del evento son distintos: un evento que falla se intenta de nuevo tres veces y pasa a la [cola de fallidos](6-catalogo-de-eventos.md#colas).

**Evidencia en Postman · 08 Notificaciones y eventos**

![El evento publicado dos veces dejó un solo aviso, el primero de la lista.](../evidencia/flujos/08-04-un-solo-registro-200.png)

<details>
<summary>La otra captura de esta carpeta</summary>

- [El administrador consulta cada aviso con su estado, sus intentos y sus fechas.](../evidencia/flujos/08-02-registro-de-notificaciones.png)

</details>

---

## 9.9 Seguridad de cada servicio · 09 Seguridad de cada servicio
> [!NOTE]
> **Qué demuestra:** saltarse el Gateway no sirve de nada: cada servicio valida por sí mismo ([D13](1-problema-y-decisiones.md#d13--con-qué-credencial-se-llaman-los-servicios)).

Esta carpeta es la única que llama directo a los puertos de los servicios. Sin token responden 401, y con un token válido de otro rol, 403. Una ruta interna rechaza incluso al administrador, porque solo acepta el rol `SERVICE`. Por el Gateway esa misma ruta responde 404: no está publicada.

![09 Seguridad de cada servicio](../diagramas/41-http-seguridad.svg)

Las reglas completas están en [11 · Seguridad](4-operacion-y-evidencia.md#11-seguridad).

**Evidencia en Postman · 09 Seguridad de cada servicio**

![Una ruta interna rechaza incluso al administrador.](../evidencia/flujos/09-05-ruta-interna-como-administrador-403.png)

<details>
<summary>Las otras 3 capturas de esta carpeta</summary>

- [electoral-api, llamado directo y sin token, responde 401.](../evidencia/flujos/09-01-directo-sin-token-401.png)
- [enrollment-service, llamado directo con otro rol, responde 403.](../evidencia/flujos/09-02-empadronamiento-directo-403.png)
- [El Gateway no publica las rutas internas.](../evidencia/flujos/09-06-gateway-no-publica-internas-404.png)

</details>

---

> [← Parte II · El blueprint del código](2-blueprint-del-codigo.md) · [Índice del manual](../manual-tecnico.md) · [Parte IV · Operación y evidencia →](4-operacion-y-evidencia.md)
