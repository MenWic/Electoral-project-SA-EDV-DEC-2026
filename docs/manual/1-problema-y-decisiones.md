# Parte I · El problema y las decisiones

> [Índice del manual](../manual-tecnico.md) · [Parte II · El blueprint del código →](2-blueprint-del-codigo.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - Una elección carga el sistema de forma distinta en cada fase. **La división en servicios sigue esas fases**, no las capas técnicas.
> - Separar quita algo que antes era gratis: **una sola transacción que lo confirma todo**. Casi todas las decisiones recuperan esa garantía de otra forma.
> - Son **siete decisiones (D9–D15)**, cada una con sus alternativas enfrentadas, su dictamen, lo que se acepta a cambio y su ADR.

## 1. El problema en una página
Una elección no le pide lo mismo al sistema todo el tiempo. Primero se revisan partidos y candidaturas, un trabajo pausado. Después llega un pico de empadronamiento y, el día de la jornada, un pico de votación. Mientras tanto, los correos dependen de un proveedor que puede fallar cualquier día. Una sola aplicación tendría que crecer completa para cada pico, y un fallo en una parte alcanzaría a todas.

Por eso el sistema se divide según cómo se usa: **empadronar**, **votar** y **enviar correos** operan por separado, y lo que cambia junto se mantiene junto en un monolito modular.

![C4 · Contexto](../diagramas/arquitectura/01-contexto.svg)

La elección pasa por CONFIGURACION, PROGRAMADA, ABIERTA, CERRADA y PUBLICADA, y cada fase le da trabajo a un servicio distinto:

| Fase | Quién trabaja | Qué pasa |
|---|---|---|
| CONFIGURACION | `electoral-api` | Se crean centros y mesas, y se revisan partidos y candidaturas |
| PROGRAMADA | `enrollment-service` | **Pico de empadronamiento** |
| ABIERTA | `voting-service` | **Pico de votación** |
| CERRADA y PUBLICADA | `voting-service` | Escrutinio y resultados |
| Todas | `notifications-service` | Correos de revisión y de empadronamiento |

Lo difícil no es dividir, sino que el sistema dividido siga cumpliendo cinco garantías:
- **El lugar en la mesa y el registro en el padrón, los dos o ninguno**, aunque vivan en dos bases distintas.
- **Cada dato tiene un solo dueño.** Ningún servicio lee ni escribe tablas de otro.
- **Un aviso repetido no tiene un segundo efecto.** La mensajería entrega al menos una vez, así que el mismo evento puede llegar dos veces.
- **Llegar directo a un servicio no abre nada**: cada uno se protege aunque la petición no pase por el Gateway.
- **El voto es secreto en todo el sistema.** Ninguna tabla, evento, log, encabezado ni reporte relaciona a un ciudadano con lo que eligió.

---

## 2. Las características que mandan
Cada garantía se traduce en una característica de arquitectura, y son estas cinco las que deciden la estructura. Se suman a las que el monolito ya cumplía: cupo exacto, autorización por recurso, tolerancia a los fallos de RENAP y modularidad.

| # | Característica | Qué significa aquí | Qué decide |
|---|---|---|---|
| C1 | Autonomía | Cada servicio arranca, crece y falla solo, con su base, sus credenciales y sus migraciones | Qué se separa y qué dato es de quién |
| C2 | Consistencia entre servicios | Un trámite repartido termina completo o no deja nada, y el cupo es exacto con solicitudes simultáneas | Quién conduce el trámite y cómo se deshace |
| C3 | Resiliencia | Un servicio caído o lento no arrastra a los demás, y quien llama recibe una respuesta clara | Qué hacer cuando el otro no responde |
| C4 | Seguridad sin confiar en la red | Cada servicio valida la credencial de quien llama, sea una persona u otro servicio | Con qué credencial se llaman los servicios |
| C5 | Privacidad del voto | Ni juntando los datos de todos los servicios se sabe quién votó por qué | Qué datos se copian y cuáles nunca viajan |

---

## 3. Las decisiones, enfrentadas
Cada decisión sigue el mismo camino: **la pregunta**, **las alternativas enfrentadas** en una tarjeta con lo que gana (▲) y pierde (▼) cada una, y **el dictamen** con lo que elegimos, por qué, qué aceptamos a cambio y su ADR.

El camino completo tiene seis pasos, y una decisión solo se da por buena cuando algo la comprueba. Así se recorrió con D10:

![De la idea a la arquitectura](../diagramas/conceptos/02-de-la-idea-a-la-arquitectura.svg)

Las decisiones D1 a D8 dieron forma al monolito modular del que parte el sistema; la [Parte V](5-evolucion-y-decisiones.md#13-las-decisiones-del-monolito-hoy) dice cómo sigue cada una. Esta figura une cada característica con las decisiones que provoca y con lo que las comprueba:

![De las características a las decisiones](../diagramas/13-de-caracteristicas-a-decisiones.svg)

---

### D9 · ¿Qué se separa y en cuántos servicios?
Separar cuesta: cada servicio nuevo es otra base, otra imagen y otra cosa que puede fallar. **La pregunta no es cuánto se puede separar, sino qué gana algo al separarse.**

![D9 · Decisión](../diagramas/14-d9-decision.svg)

> [!IMPORTANT]
> **Dictamen: salen empadronamiento, votación y notificaciones. El monolito conserva cuentas, elecciones, mesas y partidos.**
>
> **Por qué.** Empadronar y votar tienen su pico en fases distintas, así que cada uno se escala o se detiene en la suya. La dependencia va en un solo sentido (votación usa el padrón, nunca al revés) y sobre un dato que ya no cambia. Y el correo depende de un proveedor externo que no debe afectar a nadie.
>
> **Qué aceptamos.** Más piezas que operar y unos segundos de retraso en los datos copiados. Separar **no** es lo que protege el secreto del voto: eso lo hace el diseño interno de votación ([9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto)).
>
> Registro de la decisión: [ADR-0009](../adr/0009-extraccion-de-servicios.md)

**Cómo se ve.** La ocupación de las mesas se quedó en el monolito, junto a la capacidad, porque las dos cambian juntas. Votación y resultados quedaron en un mismo módulo, porque contar es la consecuencia de cerrar.

![D9 · Resultado](../diagramas/14b-d9-resultado.svg)

---

### D10 · ¿Quién conduce el empadronamiento?
Antes, tomar el lugar y anotar al ciudadano era una transacción: si algo fallaba, la base deshacía todo. Ahora el lugar está en `electoral-api` y el padrón en `enrollment-service`. **Ninguna base puede deshacer lo que confirmó la otra, así que hay que deshacerlo con una acción contraria: la compensación.** Un trámite hecho de pasos que se pueden compensar se llama SAGA.

![D10 · Decisión](../diagramas/15-d10-decision.svg)

> [!IMPORTANT]
> **Dictamen: una SAGA orquestada por `enrollment-service`.**
>
> **Por qué.** Participan dos servicios, y tanto el ciudadano como el administrador necesitan saber en qué va un trámite y por qué falló. Con un solo conductor, el trámite se lee en una clase (`EnrollCitizenUseCase`) y su estado vive en una tabla. Una coreografía, en la que cada servicio reacciona al evento del otro, acopla menos y va bien con pocos pasos sin condiciones; aquí nadie podría decir en qué va el trámite, y con RabbitMQ caído no terminaría.
>
> **Qué aceptamos.** Si `electoral-api` no responde, nadie se empadrona en ese momento. Y el orquestador podría acumular reglas ajenas: por eso solo ordena los pasos, y el cupo lo sigue decidiendo `VotingTable`.
>
> Registro de la decisión: [ADR-0010](../adr/0010-saga-del-empadronamiento.md)

Queda una decisión aparte dentro de la misma SAGA: **cómo se le responde al ciudadano**.

![D10 · Respuesta al ciudadano](../diagramas/15b-d10-respuesta.svg)

**Por qué hay una sola SAGA.** La señal no es que un flujo sea crítico, sino que haya **algo que deshacer entre dos servicios**. Programar, abrir, cerrar y publicar solo avanzan: les basta con que el aviso llegue (D12). Votar ocurre en una sola base. La SAGA completa, con sus estados y sus dos caminos, está en [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón).

---

### D11 · ¿De dónde saca votación los datos de otros?
Para aceptar un voto hay que saber si la elección está abierta, qué candidaturas hay y si la persona está empadronada. **Las tres cosas son de otros servicios.**

![D11 · Decisión](../diagramas/16-d11-decision.svg)

> [!IMPORTANT]
> **Dictamen: cada servicio guarda una copia pequeña de lo que necesita, alimentada por eventos.**
>
> **Por qué.** Se puede votar aunque los demás servicios estén caídos. Consultar por HTTP, además, dejaría en otro servicio un rastro de quién vota y a qué hora. La copia no envejece: el plazo para empadronarse nunca termina después del inicio de la jornada.
>
> **Qué aceptamos.** Datos duplicados y un retraso de uno o dos segundos. Qué copia cada servicio, con su vigencia y sus riesgos, está en [4.4](#44-de-quién-es-cada-dato-y-cómo-se-obtiene-el-ajeno).
>
> Registro de la decisión: [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md)

---

### D12 · ¿Cómo no perder un evento?
Guardar en la base y publicar en RabbitMQ son dos operaciones distintas. **Si el proceso cae justo entre una y otra, el cambio existe pero nadie se entera.**

![D12 · Decisión](../diagramas/17-d12-decision.svg)

> [!IMPORTANT]
> **Dictamen: Outbox. El evento se guarda en la misma transacción que el cambio y se envía después.**
>
> **Por qué.** Aquí perder un aviso no es un detalle: un empadronado no podría votar o una elección cerrada se quedaría sin escrutinio. Con una tabla y una tarea, RabbitMQ puede estar caído sin que nada se detenga ni se pierda.
>
> **Qué aceptamos.** Cerca de un segundo de retraso, y que un evento pueda enviarse dos veces. No es un problema: todo consumidor descarta los repetidos.
>
> Registro de la decisión: [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md)

**Cómo se ve.** Las dos transacciones hacen todo el trabajo. La primera impide avisar algo que no pasó o callar algo que sí pasó. La segunda impide aplicar dos veces el mismo aviso: anota el `eventId` y aplica el efecto a la vez, así que un fallo tampoco deja el evento marcado como hecho.

![D12 · Resultado](../diagramas/17b-d12-resultado.svg)

> [!NOTE]
> **Una solicitud nunca se encola.** "Quiero empadronarme" va por HTTP y, si no se puede atender, se rechaza de inmediato. "Ya quedó empadronado" es un hecho confirmado y va por evento. Por eso un ataque de solicitudes no llena el Outbox: una solicitud rechazada no genera ningún evento.

---

### D13 · ¿Con qué credencial se llaman los servicios?
`enrollment-service` le pide a `electoral-api` que reserve un lugar. Esa ruta es interna, pero una red privada no es una credencial. **Quien recibe la llamada necesita saber quién la hace.**

![D13 · Decisión](../diagramas/18-d13-decision.svg)

> [!IMPORTANT]
> **Dictamen: quien llama firma su propio token, con rol `SERVICE`, un minuto de vida y una clave distinta de la de los usuarios.**
>
> **Por qué.** Las dos claves quedan aisladas. Con `SERVICE_JWT_SECRET` solo se abren tres rutas internas, y con `JWT_SECRET` no se puede fabricar un token de servicio. Además sirve cuando no hay un ciudadano presente, como en la compensación automática.
>
> **Qué aceptamos.** Un secreto más que administrar. Los tokens de usuario se validan con un secreto compartido, así que un servicio comprometido podría firmar uno; la [Parte V](5-evolucion-y-decisiones.md#15-cómo-sigue-creciendo) dice cuándo conviene cambiarlo por un par de llaves.
>
> Registro de la decisión: [ADR-0012](../adr/0012-comunicacion-y-seguridad-entre-servicios.md)

Cómo se valida cada token en cada servicio está en [Seguridad](4-operacion-y-evidencia.md#11-seguridad).

---

### D14 · ¿Qué hacer cuando el otro no responde?
Un servicio lento es peor que uno caído: cada solicitud que espera ocupa un lugar y, cuando se acaban, **cae también el que estaba sano**.

![D14 · Decisión](../diagramas/19-d14-decision.svg)

> [!IMPORTANT]
> **Dictamen: tiempo máximo y dos reintentos en las llamadas a `electoral-api`, Circuit Breaker al reservar y *fallback* en el reporte del padrón.**
>
> **Por qué.** Cada pieza cubre un caso distinto. Los reintentos cubren un fallo de un instante; el circuito, una caída que dura; y el *fallback* salva una consulta que puede responderse a medias, siempre que lo diga. Reservar no tiene *fallback* porque no hay una respuesta a medias: o hay lugar o no lo hay.
>
> **Qué aceptamos.** Unos segundos de rechazo aunque el servicio ya haya vuelto.
>
> Registro de la decisión: [ADR-0013](../adr/0013-resiliencia-entre-servicios.md), y [ADR-0015](../adr/0015-conexiones-del-gateway.md) para las conexiones del Gateway

El circuito con sus valores, abriéndose y cerrándose de verdad, está en [9.5b](3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto).

---

### D15 · ¿Qué se bloquea para no pasarse del cupo?
La capacidad es una regla del negocio, así que la decide el dominio: la mesa sabe reservar y liberar sus lugares, en vez de dejar la regla escrita en un `UPDATE`. **Para que un objeto decida, su fila tiene que quedarse quieta mientras decide, y ahí aparece la pregunta de cuánto bloquear.**

![D15 · Decisión](../diagramas/20-d15-decision.svg)

> [!IMPORTANT]
> **Dictamen: se bloquea una sola mesa por transacción, y cada solicitud empieza por una distinta.**
>
> **Por qué.** Solo esperan entre sí quienes compiten por la misma mesa. `VotingTable.reserve` decide y `CHECK (occupied <= capacity)` lo respalda en la base. Como nunca se retienen dos mesas a la vez, dos reservas no pueden quedarse esperándose una a la otra.
>
> **Criterio de asignación.** La posición inicial se calcula con el id de la SAGA entre las mesas del municipio que tienen lugar. En promedio, las mesas se llenan parejo.
>
> **Qué aceptamos.** Un municipio con una sola mesa atiende de una en una.
>
> Registro de la decisión: [ADR-0014](../adr/0014-cupo-de-la-mesa.md)

---

### Otras decisiones, en una línea

| Decisión | Contra qué | Por qué |
|---|---|---|
| `enrollment-service` llama directo a RENAP | Pasar por el monolito | El CUI y la fecha de nacimiento no cruzan un servicio más, y un RENAP lento no parece un monolito lento. Su token solo pide `citizens:read` ([ADR-0010](../adr/0010-saga-del-empadronamiento.md)) |
| Evento adicional `CuentaRegistrada` | Poner el correo dentro de `EmpadronamientoConfirmado` | El correo llegaría también a votación, que no lo necesita ([ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md)) |
| Código de seguridad copiado en cada servicio | Un paquete Maven compartido | Quita la repetición, pero hay que publicarlo, versionarlo y actualizarlo en cada servicio. Son pocas clases, con sus pruebas de 401 y 403; con más servicios, el paquete convendría ([ADR-0012](../adr/0012-comunicacion-y-seguridad-entre-servicios.md)) |
| Los datos del ciudadano se consultan en RENAP cada vez | Una caché de ciudadanos | Ahorraría llamadas, pero serían datos personales guardados en otro lugar y con riesgo de envejecer. Los catálogos de territorio, que no son personales, sí se guardan en memoria ([ADR-0006](../adr/0006-estrategia-renap.md)) |
| El correo se reenvía solo; un evento fallido lo revisa una persona | Una pantalla de reprocesos | Es un caso excepcional y la consola de RabbitMQ alcanza |

---

## 4. La arquitectura resultante

### 4.1 Contenedores (C4 nivel 2)
Todo cliente entra por el `gateway`. RENAP, el proveedor de correo y el almacenamiento de archivos están **fuera** del límite porque el sistema los usa, pero no son parte de él. Dónde corre cada contenedor, con sus puertos, se ve en el [diagrama de despliegue](4-operacion-y-evidencia.md#10-levantar-y-configurar).

![C4 · Contenedores](../diagramas/arquitectura/02-contenedores.svg)

- **Una sola llamada HTTP interna:** `enrollment-service` → `electoral-api`, para reservar, liberar y consultar la ocupación.
- **Sin direcciones fijas:** el Gateway enruta a `lb://voting-service` y `enrollment-service` llama a `http://electoral-api`. Eureka traduce ese nombre a una instancia viva.

---

### 4.2 Módulos y contratos
Dentro de `electoral-api` se conserva el monolito modular: un módulo usa a otro solo por las interfaces de su `moduleapi`, y las flechas no forman ciclos. Lo comprueba ArchUnit, una biblioteca que lee las clases compiladas: si alguien importa el dominio de otro módulo, la prueba falla y el bloque no se integra.

![Módulos y contratos](../diagramas/arquitectura/03-modulos-y-contratos.svg)

`elections` necesita saber si hay candidaturas aprobadas, pero depender de `partidos` crearía un ciclo. Por eso **`elections` define la interfaz `ICandidacyFacts` y `partidos` la implementa**: la dependencia queda invertida.

---

### 4.3 Eventos entre servicios
Cada servicio tiene una cola propia. Si está caído, sus mensajes esperan ahí y los procesa al volver.

![Eventos entre servicios](../diagramas/arquitectura/03b-eventos.svg)

Los campos y un ejemplo de cada evento están en el [catálogo de eventos](6-catalogo-de-eventos.md).

---

### 4.4 De quién es cada dato y cómo se obtiene el ajeno
Cada servicio tiene su base, su usuario y sus migraciones. Las cuatro bases comparten el mismo servidor PostgreSQL, pero cada usuario solo tiene permiso de conectarse a la suya. El administrador de PostgreSQL crea las bases y ningún servicio lo usa.

| Servicio | Base | Es dueño de |
|---|---|---|
| `electoral-api` | `electoral` | Cuentas, elecciones y sus fases, centros, mesas y **su ocupación**, reservas, partidos, candidaturas y archivos |
| `enrollment-service` | `enrollment` | **Padrón** y ejecuciones de la SAGA |
| `voting-service` | `voting` | Participación, papeletas, selecciones, escrutinio y **estado de publicación** |
| `notifications-service` | `notifications` | Registro de avisos con sus estados e intentos |

Cuando un servicio necesita un dato de otro, la regla es: **si se decide ahora, se pide por HTTP; si ya pasó, llega por evento y se guarda una copia.**

![Cómo obtener un dato ajeno](../diagramas/conceptos/04-como-obtener-un-dato-ajeno.svg)

Aplicada a cada dato que cruza de un servicio a otro:

| Quién necesita | Qué | Cómo lo obtiene | Vigencia | Riesgo y cómo se cubre |
|---|---|---|---|---|
| `enrollment-service` | Elección, plazo e inicio de la jornada | Copia de `EleccionProgramada` | No cambia: el calendario queda congelado al programar | Si el evento tarda, empadronarse responde 404 hasta que llegue |
| `enrollment-service` | Un lugar en una mesa | HTTP, al momento | La reserva vale hasta que se libere | Respuesta incierta: la SAGA compensa. El plazo lo vuelve a validar `electoral-api`, y su respuesta manda |
| `enrollment-service` | Ocupación, para el reporte | HTTP, al momento | Solo esa respuesta | Si no hay respuesta, el reporte sale con `occupancyKnown: false` |
| `voting-service` | Papeleta y hora de cierre | Copia de `EleccionProgramada` | Congelada: es la papeleta oficial | Si otro evento se adelanta, se reintenta con espera; si agota los intentos, queda en la cola de fallidos y no se pierde |
| `voting-service` | Fase de la elección | `EleccionAbierta` y `EleccionCerrada` | Hasta el siguiente evento; nunca retrocede | Si el cierre se atrasa, **manda la hora**: desde `closesAt` no se acepta un voto |
| `voting-service` | Quién puede votar | Copia de `EmpadronamientoConfirmado`, sin CUI | No cambia durante la jornada | Quien se empadronó hace un segundo puede no estar todavía; la jornada nunca empieza antes de que venza el plazo |
| `notifications-service` | Correo del destinatario | Copia de `CuentaRegistrada` | El correo no se puede modificar hoy | Si el contacto no ha llegado, el aviso queda PENDIENTE y se reintenta |

---

### 4.5 Datos: modelo físico
Las migraciones de cada servicio (`<servicio>/src/main/resources/db/migration`) son la única fuente de su esquema; Hibernate solo valida (`ddl-auto=validate`). En cada figura, la línea continua une tablas de la misma base y la punteada es una referencia por id a otro módulo o servicio, que ninguna clave foránea puede cuidar.

**`electoral-api`**

![Esquema elections](../diagramas/09a-modelo-elections.svg)

![Esquema partidos](../diagramas/09b-modelo-partidos.svg)

![Esquemas identity y messaging](../diagramas/09e-modelo-identity-y-messaging.svg)

**`enrollment-service`**

![Base enrollment](../diagramas/09c-modelo-enrollment.svg)

**`voting-service`**

![Base voting: participación y papeletas](../diagramas/09d-modelo-voting-voto.svg)

![Base voting: copias y resultados](../diagramas/09f-modelo-voting-copias-y-resultados.svg)

**`notifications-service`**

![Base notifications](../diagramas/09g-modelo-notifications.svg)

**Reglas que protege la base.** El código decide primero; la restricción es la última palabra cuando dos solicitudes llegan a la vez.

| Regla | Restricción |
|---|---|
| Una cuenta por CUI; ciudadano con CUI y correo, personal con usuario | `uk_accounts_cui`, `uk_accounts_username`, `ck_accounts_identifier` |
| Calendario ordenado: partidos < candidaturas < empadronamiento ≤ inicio < cierre | `ck_elections_calendar_order` |
| Una sola elección sin publicar a la vez | índice único parcial `uk_elections_single_live` |
| Centro en un municipio de su departamento; códigos únicos | `ck_voting_centers_territory`, `uk_voting_centers_code`, `uk_voting_tables_code` |
| **La ocupación nunca excede la capacidad** | `ck_voting_tables_occupied` |
| **Una reserva por SAGA, aunque llegue repetida** | `pk_seat_reservations` |
| Nombre, siglas y representante únicos entre partidos activos | `uk_parties_name`, `uk_parties_acronym`, `uk_parties_representative` |
| Una candidatura activa por ciudadano, una presidencial por partido, una alcaldía por partido y municipio | `uk_candidacies_citizen`, `uk_candidacies_presidential`, `uk_candidacies_mayor` |
| Observar o rechazar exige motivo | `ck_review_records_reason` |
| Imagen hasta 2 MB y PDF hasta 5 MB | `ck_stored_files_type_size` |
| **Un empadronamiento por ciudadano y una sola SAGA viva** | `uk_enrollments_citizen`, índice parcial `uk_enrollment_sagas_live` |
| Una papeleta por ciudadano y una selección por cargo | `pk_participations`, `pk_ballot_selections` |
| **Un evento se aplica una vez** | `pk_processed_events`, en cada servicio |
| Solo un aviso pendiente conserva el cuerpo del correo | `ck_notifications_pending` |

---

### 4.6 Qué pasa si algo cae
Aquí se ve la razón de separar. La figura cruza cada caída con lo que una persona quiere hacer:

![Qué pasa si algo cae](../diagramas/conceptos/05-que-pasa-si-algo-cae.svg)

La tabla explica cada caso:

| Cae | Deja de funcionar | Sigue funcionando |
|---|---|---|
| `gateway` | La entrada: ninguna petición de afuera llega | Lo que ya estaba en camino: eventos, correos y compensaciones |
| `electoral-api` | Iniciar sesión, administrar la elección y empadronarse (503) | **Votar con la sesión ya iniciada**, resultados y participación; el reporte del padrón sale sin ocupación |
| `enrollment-service` | Empadronarse y consultar el padrón | Todo lo demás, incluida la votación |
| `voting-service` | Votar y ver resultados | Empadronarse. Los eventos de fase esperan en su cola |
| `notifications-service` o el SMTP | El envío de correos | Todos los trámites. Los avisos se envían al volver |
| RabbitMQ | Nada se rechaza, pero los cambios no se propagan | Los trámites confirman y sus eventos esperan en el Outbox |
| `discovery-server` | Descubrir instancias nuevas | Lo que cada servicio ya conocía de su última consulta |
| RENAP | Crear cuentas, postular candidaturas y empadronarse (503). También crear centros, si el catálogo de municipios todavía no se había cargado; después se usa la copia en memoria | Iniciar sesión, revisar, votar y publicar |
| Almacenamiento de archivos | Inscribir o corregir partidos y candidaturas, y descargar sus archivos | Todo lo que no lleva archivos: revisar, programar, empadronarse, votar y publicar |
| PostgreSQL | Todo: las cuatro bases comparten servidor | Nada. Si la caída dura unos minutos, un evento puede agotar sus reintentos y quedar en la [cola de fallidos](6-catalogo-de-eventos.md#colas), desde donde se reenvía a mano. Compartir servidor simplifica la operación; con uno por base, cada caída quedaría aislada |

---

> [Índice del manual](../manual-tecnico.md) · [Parte II · El blueprint del código →](2-blueprint-del-codigo.md)
