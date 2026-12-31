# Eventos entre servicios

Decisión en el [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md). Un evento cuenta un hecho confirmado que otro
servicio debe conocer; quien lo recibe decide qué hacer. Pedir algo es una [llamada HTTP](llamadas-entre-servicios.md).

## 1. Quién publica y quién consume
| `type` | Publica | Consume |
|---|---|---|
| `RevisionResuelta` | `electoral-api` | `notifications-service` |
| `CuentaRegistrada` | `electoral-api` | `notifications-service` |
| `EleccionProgramada` | `electoral-api` | `enrollment-service`, `voting-service` |
| `EleccionAbierta` | `electoral-api` | `voting-service` |
| `EleccionCerrada` | `electoral-api` | `voting-service` |
| `EmpadronamientoConfirmado` | `enrollment-service` | `voting-service`, `notifications-service` |
| `ResultadosDefinitivosPublicados` | `voting-service` | `electoral-api` |

Los campos y los ejemplos van en el
[catálogo de eventos](../manual/6-catalogo-de-eventos.md) del manual técnico, en el mismo PR que los publica.

## 2. Qué viaja
- **Sobre:** `eventId`, `type`, `version`, `occurredAt` y los datos. El `traceId` va en un encabezado del mensaje.
- Los datos que el consumidor necesita, completos: si tiene que volver a preguntar, el evento está incompleto.
- Nunca CUI, selecciones ni quién originó la acción. El correo viaja solo en `CuentaRegistrada`.
- **Votar no genera ningún evento** ni escribe en el Outbox.
- El productor usa su record (`ElectionProgrammed`); el consumidor declara el suyo con los campos que usa. No se comparte una clase. Agregar un campo es compatible; cambiar uno sube `version`.

## 3. Publicar: Outbox
1. El caso de uso guarda su cambio y publica con `ApplicationEventPublisher`, como siempre. No conoce RabbitMQ. El record del evento implementa `OutgoingEvent` y declara su `type`:
   ```java
   public record AccountRegistered(Long accountId, String email) implements OutgoingEvent {
       @Override
       public String type() {
           return "CuentaRegistrada";
       }
   }
   ```
2. `OutboxWriter` escucha con `@EventListener` y guarda el evento en `messaging.outbox_events`, **en la misma transacción**. Exige una transacción abierta (`MANDATORY`): publicar fuera de ella falla en lugar de perder la garantía en silencio.
3. `OutboxRelay`, una tarea cada segundo, envía los pendientes en orden y los marca cuando RabbitMQ confirma.

El relay no abre transacción: esperar a RabbitMQ no debe retener una conexión de la base. Si cae antes de marcar, envía
otra vez y el consumidor lo descarta.

`@TransactionalEventListener` no sirve aquí: corre después del commit, y una caída en ese instante perdería el evento.

## 4. Consumir
```java
// Todo lo que notifications escucha de otros servicios
@Component
class NotificationsListener {                                     // notifications/infrastructure/messaging
    @RabbitListener(queues = EventTopology.NOTIFICATIONS_QUEUE)
    void on(@Payload EventEnvelope event, @Header(name = "X-Trace-Id", required = false) String traceId) {
        incoming.handle(event, traceId, () -> dispatch(event));   // anota el eventId y aplica el efecto
    }
}
```
- `IncomingEvents.handle` abre la transacción, inserta el `eventId` en `messaging.processed_events` y aplica el efecto. Si ya estaba, lo descarta.
- Dentro **no hay HTTP ni correos**: retendrían la transacción y repetirían efectos que no se pueden deshacer.
- `dispatch` elige por `type`. El listener solo traduce y delega en un caso de uso o en una pieza de `core`.
- **Correo:** el consumidor guarda la notificación `PENDIENTE`; una tarea la envía después desde ese registro y lleva sus intentos. Una caída entre el envío y la marca de `ENVIADA` puede repetir ese correo: SMTP no ofrece cómo evitarlo.
- **Tarea con un efecto que no se puede descartar** (un correo): primero aparta la fila con `FOR UPDATE SKIP LOCKED` y un plazo, y después actúa, fuera de la transacción. Así dos instancias no hacen lo mismo y, si una cae, otra lo retoma. El plazo debe superar lo que tarda un envío.

### Orden y fallos
| Qué pasa | Qué se hace |
|---|---|
| Llega repetido | Se descarta por `eventId` |
| Llega un estado anterior al actual | El estado de la elección solo avanza; no se retrocede |
| La papeleta llega tarde | Se guarda siempre, sin tocar el estado |
| Habla de una elección que aún no se conoce | Se lanza un error: se reintenta y **no** queda como procesado |
| Falla | Tres reintentos con espera creciente y después la cola de fallidos, que se reenvía a mano |

## 5. Topología
- Vive en `shared/messaging/EventTopology`, la misma clase en cada servicio: una cola declarada con otros argumentos impide arrancar al segundo que la declara.
- Un exchange `topic` durable, `electoral.events`; la *routing key* es el `type`.
- Una cola durable por servicio, `<servicio>.events`, y una de fallidos común, `electoral.events.failed`. La cola se agrega en el bloque que crea su consumidor: antes, solo acumularía mensajes.
- **Todos los servicios declaran la topología completa al arrancar.** RabbitMQ confirma un mensaje aunque ninguna cola lo reciba: si faltara una, el Outbox daría por enviado un evento perdido.

Con varias instancias del relay, un evento puede salir dos veces: el consumidor lo descarta, así que no se coordinan.

Fuera, a propósito: limpieza de las tablas y pantalla para la cola de fallidos.
