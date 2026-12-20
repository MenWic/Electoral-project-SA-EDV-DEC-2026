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
| [checklist-de-bloque.md](checklist-de-bloque.md) | cerrar un bloque o un PR: lo que se verifica antes de darlo por terminado |
| [revision-de-pr.md](revision-de-pr.md) | revisar el PR de otro: cinco roles, fuentes para contrastar, severidad y formato del comentario |

Referencia de estilo: el repositorio didáctico del curso (`banking-api-pre-developed`). Las plantillas de estas
guías ya están adaptadas a nuestras reglas; donde el repositorio y `AGENTS.md` difieren, manda `AGENTS.md`.
