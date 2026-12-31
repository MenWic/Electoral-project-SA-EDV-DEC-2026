# ADR-0009 · Extracción de servicios

| Campo | Valor |
|---|---|
| Fecha | 26-dic-2026 |
| Estado | **Aceptado** |
| Relación | Evoluciona el [ADR-0001](0001-limites-de-modulos.md), que sigue vigente dentro del monolito |

## Contexto
El padrón y la votación concentran la carga, cada uno en su propio periodo, y las notificaciones dependen de un proveedor externo que puede fallar. Los tres necesitan operar fuera del monolito, que conserva la ocupación de las mesas junto a su capacidad. Falta decidir si empadronamiento y votación son dos servicios o uno con dos módulos.
Se usan en etapas distintas: empadronamiento trabaja con la elección PROGRAMADA y votación con la elección ABIERTA. Votación depende del padrón, nunca al revés, y cuando lo usa ya no cambia: el límite de empadronamiento nunca es posterior al inicio de la jornada.

## Alternativas
1. Un servicio para empadronamiento y votación: una base, una imagen y una copia menos, pero el CUI y las papeletas comparten base.
2. **Empadronamiento y votación como servicios independientes.**
3. Extraer también partidos o archivos: más operación sin una necesidad que lo pida.

## Decisión
Alternativa 2. Cuatro servicios de negocio, cada uno con su base y sus credenciales:

| Servicio | Contiene | Es dueño de |
|---|---|---|
| Monolito electoral | `identity`, `elections`, `partidos`, `civilregistry` | Cuentas, elecciones, centros, mesas y su ocupación, partidos y candidaturas |
| Empadronamiento | `padron` | Padrón y ejecuciones de la SAGA |
| Votación | `voting`, unido con `results` | Participación, papeletas, escrutinio y publicación |
| Notificaciones | `notifications` | Registro de notificaciones y contactos |

- La ocupación vuelve a la mesa, en `elections`: la capacidad y su uso cambian juntos.
- `voting` y `results` se unen: contar es la consecuencia del cierre y ambos necesitan la misma copia de la elección.

## Consecuencias positivas
- Cada servicio se opera, configura o detiene en su etapa. Con la sesión iniciada, se puede votar aunque caiga el monolito.
- Cada servicio corre con una instancia, y el diseño admite más: ninguna guarda estado propio que otra necesite, y los bloqueos y las restricciones viven en PostgreSQL. Está comprobado con dos ([manual, 10](../manual/4-operacion-y-evidencia.md#crecer-más-instancias-de-un-servicio)).
- El CUI queda en una base distinta de la de papeletas.

## Consecuencias negativas
- Más piezas que desplegar y consistencia eventual entre servicios.
- Separar no protege por sí solo el secreto del voto: lo protege el diseño de [ADR-0004](0004-privacidad-del-voto.md).

## Revisión
Si una sola base no soportara las escrituras de un servicio con varias instancias: partir sus tablas, empezando por elección. Si votación necesitara el padrón mientras aún cambia, o si operar dos servicios costara más que su independencia: se unen como dos módulos de un mismo servicio.

## Cumplimiento
Una base y un usuario por servicio, sin permiso de conexión a las demás; ArchUnit en cada servicio.
