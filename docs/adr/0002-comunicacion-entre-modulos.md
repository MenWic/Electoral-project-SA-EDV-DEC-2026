# ADR-0002 · Comunicación entre módulos

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [4.3 Eventos](../manual/1-problema-y-decisiones.md#43-eventos-entre-servicios) |

## Contexto
Los módulos se consultan para decidir, y dos transiciones de la elección tienen consecuencias en otros módulos: al programar, `padron` y `voting` necesitan su copia de lo congelado (mesas, opciones de la papeleta); al cerrar, `voting` reordena las papeletas y `results` consolida el escrutinio. Los correos no deben revertir un trámite. El material del curso (#21, #22) enseña: **una transacción ACID dentro de un módulo; entre módulos, AFTER_COMMIT**. El enunciado pide que los datos queden congelados y que el escrutinio se ejecute al cerrar, pero no que esas escrituras compartan la transacción de la transición.

## Alternativas
1. Solo llamadas directas entre `moduleapi`.
2. Evento atendido **en la misma transacción** de la transición (todo o nada, pero escribe en varios módulos a la vez).
3. **Llamada directa para decidir + eventos AFTER_COMMIT con reacciones idempotentes y red de seguridad.**
4. Interfaz `IElectionLifecycleListener` implementada por los módulos que reaccionan (mismo efecto que 2 con un contrato más).
5. Broker de mensajes.

## Decisión
Alternativa 3.
- **Consulta para decidir:** llamada en proceso al `moduleapi` del dueño.
- **Reacción de otro módulo** (programar, cerrar, correos): evento en pasado publicado por el dueño y escuchado con `@TransactionalEventListener` (AFTER_COMMIT) + `@Transactional(propagation = REQUIRES_NEW)`. Cada módulo escribe solo en su esquema y en su propia transacción.
- **Reacciones idempotentes:** las copias usan `INSERT … ON CONFLICT DO NOTHING`; el reordenamiento y el escrutinio se marcan como hechos por elección y no se repiten.
- **Red de seguridad:** si la aplicación cae entre el commit y la reacción, el módulo la completa al usarla: `padron` y `voting` crean su copia si falta antes de empadronar, mostrar la papeleta o votar; `voting` reordena antes de entregar conteos de una elección cerrada; `results` consolida el escrutinio si falta al consultarlo.
- **Votos en curso al cerrar:** el cierre toma `FOR UPDATE` sobre la elección y espera a los votos que tienen `FOR SHARE` (ADR-0003); cuando corre la reacción AFTER_COMMIT, todos están confirmados.

## Consecuencias positivas
- Fiel al material: transacciones por módulo, consistencia eventual entre módulos.
- Ningún módulo escribe en dos esquemas a la vez; prepara el Proyecto 2 (consumidores idempotentes ante entregas repetidas o tardías).
- Un fallo de correo no afecta los trámites.

## Consecuencias negativas
- Ventana breve (milisegundos) en que la elección ya está PROGRAMADA o CERRADA y la copia o el conteo aún no existen; la red de seguridad la cubre.
- Más casos que probar: reacción normal, reacción repetida y reacción perdida.
- Sin outbox: un correo puede perderse si la app cae entre el commit y el listener (reintentos opcionales en el enunciado).

## Revisión
En el Proyecto 2: los eventos en proceso pasan a mensajería entre servicios, conservando la idempotencia.

## Cumplimiento
- Integración: tras programar existen `table_seats` y `ballot_options`; ejecutar la reacción dos veces no duplica filas; sin la reacción, el primer empadronamiento crea la copia.
- Integración: tras cerrar, el escrutinio existe (con ceros) y ningún `xmin` de papeleta coincide con uno de participación.
- Integración: con el correo caído, el trámite responde 2xx y la notificación queda FALLIDA.
