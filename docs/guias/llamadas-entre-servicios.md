# Llamadas HTTP entre servicios

Decisiones en los ADR [0012](../adr/0012-comunicacion-y-seguridad-entre-servicios.md) (seguridad) y
[0013](../adr/0013-resiliencia-entre-servicios.md) (resiliencia). Hoy existe una sola relación: `enrollment-service` llama
a `electoral-api` para reservar, liberar y consultar la ocupación. Una segunda relación necesita ADR.

## 1. Las piezas
| Lado | Pieza | Lugar |
|---|---|---|
| Quien llama | Puerto con nombre del negocio: `ISeatReservations` | `core/port/out` |
| Quien llama | Cliente declarado con `@HttpExchange` y su adaptador | `infrastructure/http` |
| Quien responde | Un slice normal con ruta `/internal/v1/...` y rol `SERVICE` | `usecases/<caso>` |

El caso de uso no sabe que hay una red: conoce el puerto y sus resultados. El cliente no lleva host ni puerto; el nombre
del servicio se resuelve en Eureka.

```java
// Cliente de las reservas que publica electoral-api
@HttpExchange("/internal/v1/seat-reservations")
interface ISeatReservationsClient {
    @PutExchange("/{sagaId}")
    ReservedSeat reserve(@PathVariable UUID sagaId, @RequestBody SeatRequest request);
}
```
```java
// Adaptador de salida: pide el lugar al monolito y traduce cada respuesta a un resultado del negocio
var mayHaveArrived = new AtomicBoolean();
try {
    return toTable(retry.executeSupplier(circuit.decorateSupplier(() -> attempt(sagaId, request, mayHaveArrived))));
} catch (CallNotPermittedException | RestClientException | IllegalStateException failure) {
    throw mayHaveArrived.get() ? new UncertainSeatReservationException() : translate(failure);
}
```
Una consulta usa la anotación `@Retry` con su método alterno (`TableOccupancyHttpAdapter`), sin circuito (ADR-0013). Una
operación que cambia algo va en código, como arriba: hay que recordar si **algún** intento pudo llegar, y las anotaciones
solo entregan el último fallo. La compensación no pasa por el circuito: liberar no puede esperar a otro que lo cierre.

`PUT` con el id de la SAGA en la ruta: repetir la llamada da el mismo resultado. El reintento va por fuera y el circuito
por dentro, así cada intento cuenta para el circuito.

## 2. Tiempos y reintentos
- Toda llamada tiene tiempo máximo de conexión y de lectura. Tiempos, intentos, circuito y conexiones van juntos en la sección de límites del servicio (`resilience.properties` en `enrollment-service`), como `${VARIABLE:valor}` y con su porqué. Una variable nueva se agrega también a `compose.yaml` y a `.env.example`.
- **Presupuesto:** llamadas, reintentos y pausas caben en los 12 s de la operación, y esta en los 15 s del Gateway. No se inicia una llamada que ya no cabe.
- La llamada va **fuera de la transacción**: esperar a otro servicio no retiene una conexión de la base.
- Se reintenta en una sola capa, la del adaptador, con espera creciente.
- El cliente Apache repite por su cuenta una petición sin cuerpo que recibe 503 o 429. Todo servicio que llama a otro lo
  desactiva, como `HttpClientConfig` en el Gateway; si no, un `PUT` o `POST` saldría dos veces sin que nadie lo decida.
- Toda espera tiene límite, también la de un candado (`tryLock`, como en `RenapTokenProvider`) o la de una conexión libre: una fila sin tope suma esperas hasta agotar la solicitud.
- El mensaje de una excepción HTTP trae la URL completa. Al log va solo la causa: una ruta puede delatar un voto.

| Respuesta | ¿Se reintenta? | ¿Cuenta para el circuito? |
|---|---|---|
| 503, tiempo agotado, conexión rechazada | Sí, si la operación es idempotente | Sí |
| Otro 5xx | No | Sí |
| 400, 401, 403, 404, 409, 422 | Nunca | No: el servicio respondió bien |
| Circuito abierto | No | — |

## 3. Qué significa cada resultado
Quien llama debe poder distinguir estos tres casos; el adaptador nunca los mezcla en una sola excepción.

| Resultado | Cuándo | En la SAGA |
|---|---|---|
| **Rechazo** | El destino respondió que no (sin cupo, fuera de plazo) | `FALLIDA`, nada que deshacer |
| **No salió** | Conexión rechazada o circuito abierto, y **ningún intento anterior** salió | `FALLIDA`, se puede volver a intentar |
| **Incierto** | Tiempo agotado o 5xx en cualquier intento | Se compensa |

Un tiempo agotado no prueba que la operación no ocurrió. Si un intento quedó incierto, un rechazo posterior no lo borra.

**Sin dato, se dice.** Una consulta puede responder sin la parte que falta si lo declara en el contrato. Nunca se inventa
un valor, ni se supone un permiso o un cupo con un dato viejo.

## 4. Seguridad
- Quien llama firma un token de un minuto: `iss` y `sub` con su nombre, `aud` con el destino, rol `SERVICE`. No reenvía el del usuario.
- La clave (`SERVICE_JWT_SECRET`) es distinta de `JWT_SECRET` y solo la tienen los dos servicios de la relación.
- Quien responde elige la clave por `iss`, valida firma, vigencia y `aud`, y después exige el rol y el `sub`.

| Petición | Respuesta |
|---|---|
| `/internal/**` sin token o con uno inválido | 401 |
| `/internal/**` con un token de usuario válido | 403 |
| Ruta de usuario con un token `SERVICE` válido, también en las públicas | 403 |

- Cada clave concede solo sus roles, diga lo que diga el token: la de servicio, `SERVICE`; `JWT_SECRET`, los de usuario.
  Si no, cualquier servicio que valida usuarios podría firmarse un token `SERVICE`.
- Las rutas de usuario exigen un rol de usuario: `authenticated()` a secas dejaría pasar un token de servicio.
- Nunca se confía en encabezados como `X-User-Id`, ni en que la petición ya pasó por el Gateway.
- `X-Trace-Id` viaja en cada llamada. Si falta, el servicio crea uno.

## 5. Cambiar un contrato
Agregar un campo a la respuesta o aceptar uno opcional es compatible. Renombrar, cambiar un tipo o un significado, o exigir
un campo nuevo no lo es: se agrega lo nuevo, se migra a quien llama y después se retira lo viejo.
Los endpoints internos aparecen en el OpenAPI de su servicio con la etiqueta `Interno`.
