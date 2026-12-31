# Checklist de bloque (antes de dar por terminado)

Quien escribe el código la recorre completa antes de entregar. Lo que no se cumple se corrige o se declara como desviación.

## Requisitos
- [ ] Cada caso de uso del bloque cumple el requisito que lo origina (fase, plazo, actor, validaciones, códigos HTTP).
- [ ] Los errores devuelven Problem Details con el código de la tabla de la regla 10 y `detail` en español.
- [ ] La autorización está en dos niveles: rol en el Endpoint y dueño del recurso en el UseCase.

## Arquitectura
- [ ] Ningún módulo importa de otro algo fuera de su `core.moduleapi` (ArchUnit verde).
- [ ] El dominio no importa Spring ni Jakarta; el core no conoce HTTP ni JPA.
- [ ] RENAP y archivos fuera de la transacción; reacciones por evento, aplicadas una sola vez.
- [ ] Entre servicios: ninguna tabla ajena, ninguna URL fija y ninguna llamada HTTP dentro de una transacción o un consumidor.
- [ ] Toda llamada tiene tiempo máximo; solo se reintenta lo idempotente; los tiempos sumados caben en el tope de la operación.
- [ ] Todo evento sale por el Outbox y todo consumidor descarta repetidos.
- [ ] Ningún slice llama a otro slice; nada vacío "por si acaso".

## Estilo
- [ ] Nombres del glosario ([diseno-con-ddd.md](diseno-con-ddd.md)); verbos del negocio, sin `Impl/Helper/Utils/Dto`.
- [ ] Constructores explícitos, visibilidad mínima, guard clauses, métodos cortos.
- [ ] Comentario de una línea con el papel de cada clase; ningún comentario que repita el código.
- [ ] Sin código muerto, imports sin usar ni bloques comentados.

## Datos
- [ ] Migración nueva (nunca editar una aplicada), restricciones con nombre, esquema del módulo, base del servicio.
- [ ] Si se extrajo un módulo: su código y su esquema ya no están en el monolito.
- [ ] Las unicidades y cupos los garantiza la base de datos, no solo el código.

## Seguridad y privacidad
- [ ] Sin secretos en código, propiedades, pruebas, `.http` ni Compose.
- [ ] El servicio responde 401 y 403 por sí mismo, sin depender del Gateway; `/internal/**` solo acepta `SERVICE`.
- [ ] Ningún evento lleva CUI ni selecciones, y votar no genera ninguno.
- [ ] Logs sin contraseñas, tokens, CUI completos ni datos del voto.
- [ ] Listados públicos solo con lo APROBADO y sin CUI ni fecha de nacimiento.

## Pruebas y evidencia
- [ ] Unitarias de dominio y UseCase para cada regla y excepción; `@WebMvcTest` para 400/401/403.
- [ ] Las pruebas de integración del bloque (si le tocan) pasan con Testcontainers.
- [ ] `./mvnw verify` en verde en cada servicio tocado (incluye ArchUnit y JaCoCo).
- [ ] El sistema completo levanta con Docker Compose y lo que ya funcionaba sigue pasando por el Gateway.
- [ ] Peticiones del bloque en la colección `postman/` (carpeta de su flujo, al menos un caso negativo, variables sin secretos) y `scripts/postman.sh` en verde para esa carpeta.

## Documentación
- [ ] Los textos siguen la guía de [documentacion.md](documentacion.md): el sistema como es, sin crónica ni «se pidió».
- [ ] Si cambió una decisión: ADR nuevo o actualizado y el manual técnico al día.
- [ ] Si cambió un flujo, un contrato, una tabla o un mensaje de error: su fuente en `docs/diagramas/src/` al día (`.mmd`, `secuencias.json`
      o `tarjetas.json`, con los nombres reales de clases y paquetes) y el SVG regenerado con `scripts/diagramas.sh <nombre>`.
- [ ] Si cambió un endpoint o un evento: `docs/openapi/<servicio>.yaml` o el catálogo de eventos del manual, al día.
- [ ] En los diagramas C4, correo, archivos y RENAP van fuera del límite del sistema; Docker, solo en el de despliegue.
- [ ] Todo mecanismo poco común (bloqueo, transacción manual, circuito) tiene su porqué en palabras sencillas, en un comentario o en su ADR.
- [ ] Si apareció una práctica nueva o un término nuevo: agregado a la guía que corresponde.
- [ ] Al final: lista de archivos creados, modificados y eliminados, y desviaciones de las reglas.
