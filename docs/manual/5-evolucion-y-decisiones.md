# Parte V · Evolución y decisiones

> [← Parte IV · Operación y evidencia](4-operacion-y-evidencia.md) · [Índice del manual](../manual-tecnico.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - Los límites de hoy **son los cortes del Proyecto 2**: cada módulo ya tiene contrato, esquema y eventos propios.
> - Pasar a servicios es **cambiar el transporte**, no el diseño: llamadas en proceso por HTTP y eventos por un broker con outbox.
> - Las **ocho decisiones** quedan registradas como ADR, enlazadas a la sección del manual que las explica.

## 13. Hacia el Proyecto 2
- Cada módulo ya tiene contrato, esquema y eventos propios: pasar a servicio es cambiar llamadas en proceso por HTTP o mensajería.
- Las consultas en vivo de `voting` a `elections` y `padron` se reemplazan por copias locales alimentadas por eventos, como ya ocurre con mesas y papeleta.
- Las reacciones idempotentes `AFTER_COMMIT` se trasladan a un broker; para no perder eventos entre el commit y el envío hará falta un *outbox*.
- El bloqueo compartido de la fila de la elección solo existe porque hay una base común: cada servicio pasará a validar con su copia del estado y la hora.
- Votación, padrón y resultados tienen picos de demanda en momentos distintos: son los primeros candidatos a escalar por separado.

---

## 14. Registro de decisiones (ADR)
| ADR | Decisión | En este manual |
|---|---|---|
| [0001](../adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos (**ADR de límites**) | [D1](1-problema-y-decisiones.md#d1--cómo-partimos-el-sistema), [4.2](1-problema-y-decisiones.md#42-módulos-y-contratos) |
| [0002](../adr/0002-comunicacion-entre-modulos.md) | Llamadas a `moduleapi` y eventos después del commit | [D2](1-problema-y-decisiones.md#d2--cómo-se-hablan-los-módulos), [4.3](1-problema-y-decisiones.md#43-eventos-entre-módulos) |
| [0003](../adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia | [D4](1-problema-y-decisiones.md#d4--cómo-se-evita-pasarse-del-cupo), [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| [0004](../adr/0004-privacidad-del-voto.md) | Privacidad del voto | [D5](1-problema-y-decisiones.md#d5--cómo-se-protege-el-secreto-del-voto), [9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| [0005](../adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores | [D3](1-problema-y-decisiones.md#d3--de-quién-es-cada-dato), [4.4](1-problema-y-decisiones.md#44-datos-modelo-físico) |
| [0006](../adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP | [D6](1-problema-y-decisiones.md#d6--copiamos-renap-o-lo-consultamos), [9.1](3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| [0007](../adr/0007-servicios-de-correo-y-archivos.md) | Servicios externos de correo y archivos (**ADR de servicios externos**) | [D7](1-problema-y-decisiones.md#d7--qué-servicios-envían-correos-y-guardan-archivos), [9.8](3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-correos) |
| [0008](../adr/0008-autorizacion-por-rol-y-recurso.md) | Autorización por rol y por recurso | [D8](1-problema-y-decisiones.md#d8--dónde-se-decide-quién-puede-qué), [11](4-operacion-y-evidencia.md#11-seguridad) |

---

> [← Parte IV · Operación y evidencia](4-operacion-y-evidencia.md) · [Índice del manual](../manual-tecnico.md)
