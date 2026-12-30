# ADR-0014 · Cupo de la mesa

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Reemplaza el mecanismo de cupo del [ADR-0003](0003-consistencia-y-concurrencia.md); completa la reserva del [ADR-0010](0010-saga-del-empadronamiento.md) |

## Contexto
La reserva de un lugar vive en el monolito y puede llegar repetida, tarde o junto con muchas otras. La capacidad es una regla del negocio y le corresponde decidirla al dominio, pero en el mecanismo del ADR-0003 vive en un `UPDATE` y `VotingTable` no conoce su ocupación. En el pico, muchos ciudadanos de un municipio se empadronan a la vez.

## Alternativas
1. Conservar el `UPDATE` condicional: rápido, pero la regla queda en SQL.
2. Bloquear todas las mesas del municipio: la regla está en el dominio, pero se forma una sola fila por municipio.
3. Versión optimista: nadie espera, pero con muchas solicitudes a la vez los choques obligan a reintentar y repetir trabajo.
4. **Bloquear una sola mesa por transacción.**

## Decisión
Alternativa 4.
- Se leen sin bloquear las mesas del municipio con lugar. Cada solicitud empieza por una posición calculada con el id de la SAGA, para repartir la espera. Ese es también el criterio de asignación.
- Se bloquea esa mesa con `FOR NO KEY UPDATE`, `VotingTable` decide y `CHECK (occupied <= capacity)` lo respalda.
- No es `FOR UPDATE` porque la reserva apunta a la mesa con una clave foránea: guardarla ya la comparte (`FOR KEY SHARE`), y dos reservas simultáneas que después pidieran el bloqueo completo se esperarían entre sí. `FOR NO KEY UPDATE` convive con ese bloqueo y sigue siendo exclusivo frente a otra reserva.
- Si se llenó entretanto, se prueba la siguiente en otra transacción corta. Solo tras probarlas todas se responde sin cupo.
- La reserva se guarda en la misma transacción con el id de la SAGA como clave única. Reservar y liberar toman primero la reserva y después la mesa.

## Consecuencias positivas
- Solo esperan entre sí quienes compiten por la misma mesa; más mesas, más solicitudes a la vez.
- Nunca se retienen dos mesas, así que no hay interbloqueos entre reservas.
- La regla se prueba sin base de datos.

## Consecuencias negativas
- Un municipio con una sola mesa atiende las reservas una por una, igual que con el `UPDATE`.
- Cerca de agotar el cupo, una solicitud puede probar varias mesas.
- Las mesas se llenan de forma pareja solo en promedio.

## Revisión
Si las mediciones mostraran esperas largas en una sola mesa.

## Cumplimiento
Pruebas: 50 reservas simultáneas sobre 10 lugares, con una y con varias mesas; la misma reserva dos veces a la vez ocupa un solo lugar.
