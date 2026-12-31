# Guías de desarrollo

Cada guía es la única fuente de verdad de su tema. `AGENTS.md` da las reglas cortas y apunta aquí para el detalle.
Si una guía y el código no coinciden, se corrige uno de los dos en el mismo PR; nunca se deja la diferencia.

| Guía | Léela cuando vayas a... |
|---|---|
| [criterios-de-arquitectura.md](criterios-de-arquitectura.md) | decidir algo que las reglas no cubren: preguntas, trade-offs, dónde somos flexibles y dónde no |
| [diseno-con-ddd.md](diseno-con-ddd.md) | modelar un caso de uso nuevo: qué preguntarse, dónde vive cada regla, cómo nombrar |
| [slice-y-capas.md](slice-y-capas.md) | crear un slice, un puerto, un adaptador, un contrato `moduleapi` o un listener (con plantillas) |
| [estilo-de-codigo.md](estilo-de-codigo.md) | escribir cualquier clase: nombres, visibilidad, constructores, Lombok, comentarios, excepciones |
| [persistencia-y-migraciones.md](persistencia-y-migraciones.md) | crear una tabla, una migración, una entidad JPA o una consulta con `JdbcClient` |
| [pruebas.md](pruebas.md) | escribir pruebas unitarias, de API, de integración o de concurrencia |
| [servicios.md](servicios.md) | ubicar algo en un servicio, crear uno o extraer un módulo del monolito |
| [llamadas-entre-servicios.md](llamadas-entre-servicios.md) | llamar por HTTP a otro servicio o publicar un endpoint interno |
| [eventos-entre-servicios.md](eventos-entre-servicios.md) | publicar o consumir un evento por RabbitMQ |
| [documentacion.md](documentacion.md) | escribir o cambiar el README, el manual, un ADR o un diagrama |
| [checklist-de-bloque.md](checklist-de-bloque.md) | cerrar un bloque o un PR: lo que se verifica antes de darlo por terminado |
| [revision-de-pr.md](revision-de-pr.md) | revisar el PR de otro: cinco roles, fuentes para contrastar, severidad y cómo se redactan PR, comentarios y commits |

Referencia de estilo: el repositorio didáctico `banking-api-pre-developed`. Las plantillas de estas
guías ya están adaptadas a nuestras reglas; donde el repositorio y `AGENTS.md` difieren, manda `AGENTS.md`.

La SAGA no tiene guía: es un solo caso y su fuente es el [ADR-0010](../adr/0010-saga-del-empadronamiento.md).
