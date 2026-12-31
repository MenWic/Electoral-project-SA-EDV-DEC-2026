# ADR-0013 · Resiliencia entre servicios

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Complementa el [ADR-0006](0006-estrategia-renap.md); las conexiones del Gateway están en el [ADR-0015](0015-conexiones-del-gateway.md) |

## Contexto
Empadronarse depende de RENAP y del monolito. Si uno está caído o lento, insistir agota hilos y multiplica la carga. Hacen falta un límite de tiempo, reintentos que no empeoren el problema y una forma de dejar de llamar a quien no responde. Reservar un lugar y consultar la ocupación son llamadas distintas: sin la primera no hay trámite; sin la segunda, el reporte todavía sirve.

## Alternativas
1. Solo tiempo máximo y reintentos: cada solicitud espera hasta agotarlos aunque el destino esté caído.
2. **Circuit Breaker al reservar y *fallback* al consultar la ocupación.**
3. Bulkhead o rate limiter en RENAP como segundo patrón: útil por su cuota, pero RENAP es un sistema externo y no otro servicio propio.

## Decisión
Alternativa 2.
- **Reservar:** Circuit Breaker. Cerrado, todo pasa; abierto, responde 503 sin llamar; semiabierto, unas pocas solicitudes reales deciden si se cierra. Una sola solicitud, con sus tres intentos, no lo abre; dos seguidas sin respuesta, sí. Cada cambio queda en el log.
- **Ocupación para el reporte del padrón:** si el monolito no responde, el reporte se entrega sin ese dato y lo declara. No inventa valores.
- **Tiempos:** 12 s para toda la solicitud y 15 s en el Gateway. La reserva, con sus reintentos y pausas, aparta 5.2 s y RENAP dispone de 6.8 s; no se inicia una llamada que ya no cabe.
- **Reintentos:** solo 503, tiempo agotado o conexión rechazada: hasta tres intentos, con pausas de 200 y 400 ms. Nunca 400, 401, 403, 404 ni 409. Reservar y liberar se pueden reintentar porque son idempotentes ([ADR-0010](0010-saga-del-empadronamiento.md)).
- **RENAP:** se conserva el tiempo máximo configurable; un 429 se traduce a 503. Una sola solicitud renueva el token; las demás esperan 2 s y, si no llega, responden 503 en vez de sumar su espera a la de RENAP.
- **Configuración:** tiempos, intentos y circuito son propiedades con su porqué al lado, y se ajustan por entorno sin compilar.

## Consecuencias positivas
- Un destino caído se detecta y se responde de inmediato, y se recupera sin intervención.

## Consecuencias negativas
- Mientras el circuito está abierto se rechazan solicitudes que quizá ya funcionarían.
- Una instancia que se detiene con orden avisa a Eureka y se retira en segundos. Si muere de golpe, Eureka la sigue ofreciendo entre 3 y 4 minutos, y las peticiones que le tocan reciben 503. Se conserva ese plazo: con una instancia por servicio acortarlo no ayuda, y podría retirar una sana por una pausa breve. Con varias, conviene bajarlo (`eureka.instance.lease-expiration-duration-in-seconds`).

## Revisión
Si la cuota de RENAP limitara el servicio: rate limiter.

## Cumplimiento
Pruebas con el destino lento y con el circuito abierto, verificando Problem Details; demostración de apertura y recuperación al detener y volver a iniciar el monolito.
