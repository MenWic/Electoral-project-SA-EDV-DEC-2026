# Cómo se escribe la documentación

El README, el manual, los ADR y los diagramas presentan el sistema a quien no estuvo en su construcción. Deben permitirle
entenderlo, comprobarlo y ampliarlo.

## 1. La voz
- **Se describe lo que el sistema es**, en presente. El camino recorrido, los tropiezos con una herramienta y lo que
  «antes» fallaba quedan fuera.
- **Una decisión se sostiene por sí misma:** qué garantía cumple, qué gana, qué cuesta y qué se descartó. «Porque se pidió»
  no es una razón. La relación con los requisitos vive en un solo lugar: la tabla de trazabilidad del
  [manual](../manual-tecnico.md#trazabilidad-con-los-requisitos).
- **Lo construido y lo propuesto no se mezclan.** Un paso futuro va en
  [Cómo sigue creciendo](../manual/5-evolucion-y-decisiones.md#15-cómo-sigue-creciendo), con la señal que lo pediría.
- **Un número lleva su condición** y un límite conocido se dice. Reconocerlo da más confianza que callarlo.
- Frases completas y cortas, un término por idea y el [vocabulario](../manual-tecnico.md#vocabulario) al día.

## 2. Dónde va cada cosa
| Contenido | Lugar |
|---|---|
| Qué es, cómo arrancarlo y a dónde ir | [README](../../README.md) |
| Problema, decisiones y arquitectura | Manual, Parte I |
| Cómo está hecho el código | Manual, Parte II |
| Flujos de ejecución, con su secuencia y sus mediciones | Manual, Parte III |
| Operación, seguridad y evidencia | Manual, Parte IV |
| Evolución, criterio propio y crecimiento | Manual, Parte V |
| Eventos y contratos | Manual, Parte VI |
| Una decisión, breve | [ADR](../adr/README.md) |
| Cómo se trabaja en el repositorio | `AGENTS.md` y estas guías |

Cada tema tiene un solo lugar; los demás enlazan. Antes de mover o renombrar un título se buscan los enlaces a su ancla.

## 3. Diagramas
- Se agrega uno cuando muestra una relación que el texto obliga a imaginar: orden, tiempo, límites o una comparación. Si
  repite una tabla, sobra uno de los dos.
- Usan nombres reales de servicios, clases y tablas, y los colores de `docs/diagramas/src`: cada servicio conserva el suyo.
- Se editan en su fuente y se regeneran con `scripts/diagramas.sh <nombre>`. Deben leerse a 900 px de ancho.
