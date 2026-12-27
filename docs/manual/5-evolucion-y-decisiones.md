# Parte V · Decisiones de las dos versiones

> [← Parte IV · Operación y evidencia](4-operacion-y-evidencia.md) · [Índice del manual](../manual-tecnico.md) · [Parte VI · Catálogo de eventos →](6-catalogo-de-eventos.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - Los límites entre módulos del Proyecto 1 **fueron los cortes del Proyecto 2**: salieron módulos completos, no pedazos.
> - De las ocho decisiones anteriores, **tres cambiaron de mecanismo** al cruzar la red y cinco siguen, algunas con más alcance.
> - Las decisiones de las dos versiones están en **quince ADR**, y ninguno se borró: el nuevo dice a cuál reemplaza.

## 13. Las decisiones del Proyecto 1, hoy
Cada módulo del Proyecto 1 tiene un lugar claro en el Proyecto 2. El color dice en qué servicio quedó.

![Del monolito a los servicios](../diagramas/conceptos/03-del-monolito-a-los-servicios.svg)

Los enlaces de la primera columna abren el manual de la versión 1.0.0, donde está el contraste completo de cada una.

| Decisión | Hoy | Qué cambió y por qué |
|---|---|---|
| [D1](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d1--cómo-partimos-el-sistema) · Monolito modular | **Evolucionó** | `padron`, `voting` con `results`, y `notifications` son servicios. Lo que comparte reglas y cambia junto sigue en `electoral-api`, con los mismos límites ([D9](1-problema-y-decisiones.md#d9--qué-se-separa-y-en-cuántos-servicios)) |
| [D2](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d2--cómo-se-hablan-los-módulos) · Llamadas y eventos en proceso | **Cambió entre servicios** | Dentro del monolito se sigue llamando a `moduleapi`. Entre servicios, un evento en memoria se perdería con una caída: ahora pasa por el Outbox y RabbitMQ ([D12](1-problema-y-decisiones.md#d12--cómo-no-perder-un-evento)) |
| [D3](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d3--de-quién-es-cada-dato) · Un esquema por módulo | **Se reforzó** | Cada servicio tiene su base y su usuario. Antes la regla se cumplía por disciplina; ahora PostgreSQL rechaza la conexión |
| [D4](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d4--cómo-se-evita-pasarse-del-cupo) · `UPDATE` condicional | **Cambió** | La regla pasó al dominio, sobre una sola mesa bloqueada ([D15](1-problema-y-decisiones.md#d15--qué-se-bloquea-para-no-pasarse-del-cupo)), y la transacción única se volvió SAGA ([D10](1-problema-y-decisiones.md#d10--quién-conduce-el-empadronamiento)) |
| [D5](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d5--cómo-se-protege-el-secreto-del-voto) · Voto sin vínculo | **Sigue, con más alcance** | Las mismas medidas, y ninguna copia, evento ni traza que lo reconstruya desde otro servicio ([9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto)) |
| [D6](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d6--copiamos-renap-o-lo-consultamos) · RENAP bajo demanda | **Sigue** | La usan dos servicios, cada uno con su adaptador y solo el permiso que necesita |
| [D7](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d7--qué-servicios-envían-correos-y-guardan-archivos) · Mailpit y SeaweedFS | **Sigue** | El correo lo envía `notifications-service`, ahora con reintentos |
| [D8](../../../v1.0.0/docs/manual/1-problema-y-decisiones.md#d8--dónde-se-decide-quién-puede-qué) · Rol en el Endpoint, dueño en el caso de uso | **Sigue** | El Gateway comprueba antes que el token sea válido, y se agrega el rol `SERVICE` ([D13](1-problema-y-decisiones.md#d13--con-qué-credencial-se-llaman-los-servicios)) |

**Lo que costó separar.** Antes, empadronar era una transacción. Hoy son dos bases, un estado guardado, una compensación y una tarea de recuperación para lograr lo mismo. A cambio, un pico de empadronamiento o una caída del monolito no detienen la votación. Ese intercambio solo vale donde la carga o los fallos son distintos, y por eso cuentas, elecciones, partidos y candidaturas siguen juntos.

---

## 14. Registro de decisiones (ADR)
**Proyecto 1 (0001 a 0008).** Se conservan como se entregaron; el [índice](../adr/README.md) dice qué cambió de cada uno.

| ADR | Decisión | En este manual |
|---|---|---|
| [0001](../adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos | [4.2](1-problema-y-decisiones.md#42-módulos-y-contratos) |
| [0002](../adr/0002-comunicacion-entre-modulos.md) | Llamadas a `moduleapi` y eventos después del commit | [4.2](1-problema-y-decisiones.md#42-módulos-y-contratos), [4.3](1-problema-y-decisiones.md#43-eventos-entre-servicios) |
| [0003](../adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia | [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| [0004](../adr/0004-privacidad-del-voto.md) | Privacidad del voto | [9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| [0005](../adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores | [4.5](1-problema-y-decisiones.md#45-datos-modelo-físico) |
| [0006](../adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP | [9.1](3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| [0007](../adr/0007-servicios-de-correo-y-archivos.md) | Servicios externos de correo y archivos | [9.8](3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) |
| [0008](../adr/0008-autorizacion-por-rol-y-recurso.md) | Autorización por rol y por recurso | [11](4-operacion-y-evidencia.md#11-seguridad) |

**Proyecto 2 (desde el 0009).** Cada ADR muestra solo la decisión vigente.

| ADR | Decisión | En este manual |
|---|---|---|
| [0009](../adr/0009-extraccion-de-servicios.md) | Extracción de servicios (**ADR de extracción**) | [D9](1-problema-y-decisiones.md#d9--qué-se-separa-y-en-cuántos-servicios) |
| [0010](../adr/0010-saga-del-empadronamiento.md) | SAGA orquestada, respuesta directa y compensación (**ADR de SAGA**) | [D10](1-problema-y-decisiones.md#d10--quién-conduce-el-empadronamiento), [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| [0011](../adr/0011-datos-entre-servicios-y-eventos.md) | Copias locales, Outbox y consumidores idempotentes | [D11](1-problema-y-decisiones.md#d11--de-dónde-saca-votación-los-datos-de-otros), [D12](1-problema-y-decisiones.md#d12--cómo-no-perder-un-evento), [4.4](1-problema-y-decisiones.md#44-de-quién-es-cada-dato-y-cómo-se-obtiene-el-ajeno) |
| [0012](../adr/0012-comunicacion-y-seguridad-entre-servicios.md) | Token de servicio y validación en cada uno (**ADR de comunicación y seguridad**) | [D13](1-problema-y-decisiones.md#d13--con-qué-credencial-se-llaman-los-servicios), [11](4-operacion-y-evidencia.md#11-seguridad) |
| [0013](../adr/0013-resiliencia-entre-servicios.md) | Circuit Breaker y *fallback* (**ADR de resiliencia**) | [D14](1-problema-y-decisiones.md#d14--qué-hacer-cuando-el-otro-no-responde), [9.5b](3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) |
| [0014](../adr/0014-cupo-de-la-mesa.md) | Una sola mesa bloqueada al reservar | [D15](1-problema-y-decisiones.md#d15--qué-se-bloquea-para-no-pasarse-del-cupo) |
| [0015](../adr/0015-conexiones-del-gateway.md) | Cupo de conexiones por servicio e hilos virtuales en el Gateway | [D14](1-problema-y-decisiones.md#d14--qué-hacer-cuando-el-otro-no-responde), [9.5b](3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) |

---

> [← Parte IV · Operación y evidencia](4-operacion-y-evidencia.md) · [Índice del manual](../manual-tecnico.md) · [Parte VI · Catálogo de eventos →](6-catalogo-de-eventos.md)
