# ADR-0010 · SAGA del empadronamiento

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Reemplaza en el empadronamiento la transacción única del [ADR-0003](0003-consistencia-y-concurrencia.md) |

## Contexto
Reservar el lugar ocurre en el monolito y registrar el padrón, en empadronamiento. Si no se completan ambos, no debe quedar ninguno. Una reserva puede no responder y dejar un resultado incierto. Es el único flujo con algo que deshacer entre dos servicios.

## Alternativas
1. **Orquestación desde empadronamiento.**
2. Coreografía por eventos: cada servicio reacciona al evento del otro y nadie conoce el trámite completo. Acopla menos y conviene con pocos pasos sin condiciones, pero el estado hay que reconstruirlo y con RabbitMQ caído nadie termina de empadronarse.

Para responder al ciudadano: **respuesta directa con tiempo máximo**, o 202 con consulta posterior, que agrega un paso al caso normal.

Para consultar RENAP: **adaptador propio en empadronamiento**, o pasar por el monolito, que expondría datos personales en un endpoint interno y haría que un RENAP lento pareciera un monolito lento.

## Decisión
Orquestación con respuesta directa.
- **Pasos:** validar elección y plazo con la copia local → RENAP → reservar → registrar en el padrón. RENAP va antes porque es lo que más puede fallar y no modifica nada.
- **RENAP:** empadronamiento lo llama directo y pide solo el permiso `citizens:read`.
- **Estados:** INICIADA → COMPLETADA, FALLIDA o COMPENSANDO → COMPENSADA, con pasos y motivo. Una sola SAGA viva por ciudadano y elección; tras FALLIDA o COMPENSADA se puede volver a intentar.
- **Registrar** el padrón, marcar COMPLETADA y guardar el evento ocurre en una transacción local, con la fila de la SAGA bloqueada.
- **Punto sin retorno:** registrar el padrón. Antes, todo se puede deshacer; después, nada se deshace y solo falta avisar, que el Outbox reintenta hasta lograrlo. Por eso lo que puede rechazarse va primero.
- **Reservar y liberar** son idempotentes por el id de la SAGA. Liberar algo que nunca llegó deja una marca que rechaza la reserva tardía.
- **Resultado incierto:** se anota el intento antes del primer envío. FALLIDA solo si ningún intento salió o hubo un rechazo de negocio; lo demás se compensa sin preguntar antes si la reserva llegó: liberar da el mismo resultado en los dos casos, y consultar agregaría otra llamada que también puede fallar.
- **Sin estado de revisión manual:** liberar se acepta siempre, así que COMPENSANDO se reintenta hasta lograrlo y el administrador lo ve mientras tanto.
- **Recuperación:** una tarea compensa las ejecuciones vencidas. Nunca las continúa, para no competir con la ejecución viva.
- **Plazo:** el monolito lo revalida al reservar y su respuesta manda. Liberar se acepta siempre.

| Desenlace | Respuesta |
|---|---|
| COMPLETADA | 201 con centro y mesa |
| Sin cupo o no elegible | 422 |
| Ya empadronado, en curso o fuera de plazo | 409 |
| Dependencia no disponible, o COMPENSADA | 503 con id y motivo |
| Compensación en curso por falta de respuesta | 504 con id para consultar |

## Consecuencias positivas
- El estado se consulta en un solo lugar, por el ciudadano y por el administrador.
- El ciudadano conoce su mesa al instante en el caso normal.

## Consecuencias negativas
- El orquestador concentra el flujo: si `enrollment-service` cae, el trámite se detiene hasta que vuelve y la recuperación lo compensa. No decide reglas ajenas: el cupo lo decide el monolito.
- Empadronamiento depende del contrato de reserva y de que el monolito responda.
- Existe una ventana en la que un lugar está ocupado sin empadronamiento confirmado; la ocupación la incluye.
- El adaptador de RENAP se repite en dos servicios, que comparten su cuota por minuto.
- Una solicitud ocupa un hilo mientras espera, nunca una transacción.

## Revisión
Más participantes o varios equipos: coreografía. Picos sostenidos sobre las 60 consultas por minuto de RENAP: 202 con cola.

## Cumplimiento
Pruebas: fallo del registro → lugar liberado y COMPENSADA; liberar dos veces; liberar antes de reservar; 50 reservas simultáneas sobre 10 lugares.
