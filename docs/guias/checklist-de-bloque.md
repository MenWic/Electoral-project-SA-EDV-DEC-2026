# Checklist de bloque (antes de dar por terminado)

Quien escribe el código la recorre completa antes de entregar. Lo que no se cumple se corrige o se declara como desviación.

## Requisitos
- [ ] Cada caso de uso del bloque cumple la frase del enunciado que lo origina (fase, plazo, actor, validaciones, códigos HTTP).
- [ ] Los errores devuelven Problem Details con el código de la tabla de la regla 10 y `detail` en español.
- [ ] La autorización está en dos niveles: rol en el Endpoint y dueño del recurso en el UseCase.

## Arquitectura
- [ ] Ningún módulo importa de otro algo fuera de su `core.moduleapi` (ArchUnit verde).
- [ ] El dominio no importa Spring ni Jakarta; el core no conoce HTTP ni JPA.
- [ ] RENAP y archivos fuera de la transacción; reacciones entre módulos AFTER_COMMIT e idempotentes.
- [ ] Ningún slice llama a otro slice; nada vacío "por si acaso".

## Estilo
- [ ] Nombres del glosario ([diseno-con-ddd.md](diseno-con-ddd.md)); verbos del negocio, sin `Impl/Helper/Utils/Dto`.
- [ ] Constructores explícitos, visibilidad mínima, guard clauses, métodos cortos.
- [ ] Comentario de una línea con el papel de cada clase; ningún comentario que repita el código.
- [ ] Sin código muerto, imports sin usar ni bloques comentados.

## Datos
- [ ] Migración nueva (nunca editar una aplicada), restricciones con nombre, esquema del módulo.
- [ ] Las unicidades y cupos los garantiza la base de datos, no solo el código.

## Seguridad y privacidad
- [ ] Sin secretos en código, propiedades, pruebas, `.http` ni Compose.
- [ ] Logs sin contraseñas, tokens, CUI completos ni datos del voto.
- [ ] Listados públicos solo con lo APROBADO y sin CUI ni fecha de nacimiento.

## Pruebas y evidencia
- [ ] Unitarias de dominio y UseCase para cada regla y excepción; `@WebMvcTest` para 400/401/403.
- [ ] Las pruebas de integración del bloque (si le tocan) pasan con Testcontainers.
- [ ] `./mvnw verify` en verde (incluye ArchUnit y JaCoCo).
- [ ] Peticiones del bloque en la colección `postman/` (carpeta de su flujo, al menos un caso negativo, variables sin secretos) y `scripts/postman.sh` en verde para esa carpeta.

## Documentación
- [ ] Si cambió una decisión: ADR nuevo o actualizado y el manual técnico al día.
- [ ] Si cambió un flujo, un contrato, una tabla o un mensaje de error: su fuente en `docs/diagramas/src/` al día (`.mmd`
      o `tarjetas.json`, con los nombres reales de clases y paquetes) y el SVG regenerado con `scripts/diagramas.sh <nombre>`.
- [ ] Si apareció una práctica nueva o un término nuevo: agregado a la guía que corresponde.
- [ ] Al final: lista de archivos creados, modificados y eliminados, y desviaciones de las reglas.
