# ADR · índice

Formato: Fecha, Estado, Contexto, Alternativas, Decisión, Consecuencias positivas, Consecuencias negativas, Revisión, Cumplimiento.

Cada registro guarda una decisión con sus alternativas, lo que se acepta a cambio y la señal que la haría cambiar. El contraste con figuras está en la [Parte I del manual](../manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas).

## El monolito modular (0001 a 0008)
Se conservan como se escribieron para la versión 1.0.0, cuyo sistema completo está en la etiqueta [`v1.0.0`](../../../v1.0.0/docs/adr/README.md). Rigen dentro de `electoral-api`, salvo lo que cambió al separar los servicios:

| ADR | Decisión | Qué cambió con los servicios |
|---|---|---|
| [0001](0001-limites-de-modulos.md) | Monolito modular con 8 módulos por capacidad; ciclo elections↔partidos roto por inversión de dependencia | Tres módulos salieron a servicios: [0009](0009-extraccion-de-servicios.md) |
| [0002](0002-comunicacion-entre-modulos.md) | Llamada directa para decidir; entre módulos solo eventos AFTER_COMMIT con reacciones idempotentes y red de seguridad | Los eventos en proceso pasaron al Outbox y RabbitMQ: [0011](0011-datos-entre-servicios-y-eventos.md) |
| [0003](0003-consistencia-y-concurrencia.md) | Restricciones en BD + UPDATE condicional para el cupo + UNIQUE para la papeleta + bloqueo de la fila de la elección | El cupo se decide en el dominio, con una mesa bloqueada: [0014](0014-cupo-de-la-mesa.md) |
| [0004](0004-privacidad-del-voto.md) | Participación y papeleta sin vínculo ni hora; papeleta encerrada en `voting`; sin eventos ni logs correlacionables | Sigue; el rastro que queda en la base se precisa en [0011](0011-datos-entre-servicios-y-eventos.md) |
| [0005](0005-datos-esquemas-e-identificadores.md) | Esquema por módulo sin FK cruzadas; IDENTITY por defecto, UUID v4 en la papeleta | Además, una base y un usuario por servicio: [0009](0009-extraccion-de-servicios.md) |
| [0006](0006-estrategia-renap.md) | RENAP bajo demanda con fotografía; catálogos en caché en memoria; ACL en `civilregistry` | Sigue; la espera del token tiene límite: [0013](0013-resiliencia-entre-servicios.md) |
| [0007](0007-servicios-de-correo-y-archivos.md) | Mailpit para correo; SeaweedFS (S3) para archivos | El correo lo envía solo `notifications-service`: [0009](0009-extraccion-de-servicios.md) |
| [0008](0008-autorizacion-por-rol-y-recurso.md) | Rol con `@PreAuthorize` en el Endpoint; dueño del recurso en el caso de uso; 404 para lo que no se puede ver | Sigue, y se agrega el rol `SERVICE`: [0012](0012-comunicacion-y-seguridad-entre-servicios.md) |

## Los servicios (desde el 0009)
La separación del monolito en servicios. Cada ADR muestra solo la decisión vigente.

| ADR | Decisión | Estado |
|---|---|---|
| [0009](0009-extraccion-de-servicios.md) | Monolito, empadronamiento, votación y notificaciones, cada uno con su base; la ocupación se queda en el monolito | Aceptado |
| [0010](0010-saga-del-empadronamiento.md) | SAGA orquestada por empadronamiento, con respuesta directa y compensación idempotente | Aceptado |
| [0011](0011-datos-entre-servicios-y-eventos.md) | Copias locales por eventos, Outbox y consumidores idempotentes | Aceptado |
| [0012](0012-comunicacion-y-seguridad-entre-servicios.md) | Quien llama firma su propio token con clave exclusiva; cada servicio valida por sí mismo | Aceptado |
| [0013](0013-resiliencia-entre-servicios.md) | Circuit Breaker al reservar y *fallback* al consultar la ocupación | Aceptado |
| [0014](0014-cupo-de-la-mesa.md) | Reservar bloquea una sola mesa y `VotingTable` decide; reemplaza el `UPDATE` condicional del 0003 | Aceptado |
| [0015](0015-conexiones-del-gateway.md) | Un hilo virtual por petición y un cupo de conexiones por servicio, configurable | Aceptado |
