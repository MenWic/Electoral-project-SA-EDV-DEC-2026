# ADR-0003 · Consistencia bajo concurrencia

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [9.5 Modelo de consistencia](../manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |

## Contexto
El enunciado exige que el cupo de una mesa no se exceda y que haya una sola papeleta por ciudadano "aun con solicitudes simultáneas", además de unicidades entre solicitudes activas y una sola elección no publicada. También hay carreras entre operaciones y cambios de la elección (votar al cerrar; borrar un centro mientras se registra una alcaldía). Read Committed de PostgreSQL permite *lost updates* si se consulta y luego se guarda.

## Alternativas
1. Consultar y luego guardar con validación en Java (o `synchronized`).
2. Bloqueo optimista con versión y reintentos.
3. `SELECT … FOR UPDATE SKIP LOCKED` para elegir mesa.
4. **Restricciones en BD + UPDATE condicional + bloqueo de la fila de la elección.**

## Decisión
Alternativa 4.
- **Cupo:** `UPDATE … SET occupied = occupied + 1 WHERE id = :id AND occupied < capacity` sobre las mesas candidatas en orden (más lugares libres, luego código); 0 filas en todas → 422. `CHECK (occupied <= capacity)`. Empadronamiento con `UNIQUE (election_id, citizen)` en la misma transacción.
- **Papeleta:** `UNIQUE (election_id, citizen)` en participación; participación + papeleta + selecciones en una transacción; la violación → 409.
- **Unicidades entre activos y elección viva:** índices únicos parciales con nombre; chequeo previo solo para el mensaje.
- **Carreras con la elección:** el guard toma `FOR SHARE` sobre la elección dentro de la transacción; transiciones y cambios de estructura toman `FOR UPDATE`. El cierre espera a los votos en curso; el escrutinio corre después del commit (ADR-0002) y ve exactamente lo confirmado.

## Consecuencias positivas
- Garantías deterministas, verificables con Testcontainers; funcionan con varias instancias.
- El cierre espera a los votos en curso: el escrutinio cuenta exactamente lo confirmado.

## Consecuencias negativas
- Bloqueo entre módulos sobre la fila de `elections` (posible solo con una base compartida).
- 50 peticiones simultáneas a una mesa se serializan en su fila (aceptable para el volumen).
- Se descartó SKIP LOCKED: puede responder "sin cupo" con lugares libres si otra transacción revierte.

## Revisión
Proyecto 2: el bloqueo de la elección se sustituye por copia local del estado en cada servicio y validación de hora.

## Cumplimiento
Pruebas de integración con Testcontainers: 50 empadronamientos concurrentes sobre 10 lugares, 10 votos simultáneos del mismo ciudadano y unicidad de nombre o siglas de partido (Manual técnico §13).
