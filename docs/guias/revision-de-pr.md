# Revisión de PR

Toda PR hacia `develop` se revisa con estos cinco roles antes del merge, la haya escrito quien la haya escrito.
La checklist de bloque ([checklist-de-bloque.md](checklist-de-bloque.md)) la recorre quien escribe.
Esta guía la usa quien revisa, para contrastar con criterio y no por impresión. Cada rol tiene una pregunta,
sus fuentes y cómo comprobarlo.

## 1. Preparación (una vez por PR)
1. Leer la descripción del PR y el bloque del plan al que pertenece. Lo que el PR dice que no hizo también se revisa.
2. Traer la rama y correr `./mvnw verify` en cada servicio que cambia. Si no está en verde, el veredicto ya es "cambios necesarios".
3. Ver el diff completo contra `develop` (`git diff develop...<rama> --stat` y luego por archivo).
4. Identificar qué frases del enunciado toca el PR. Son la vara del rol 1.

## 2. Roles

### Rol 1 · Requisitos (¿hace lo que pide el enunciado, ni más ni menos?)
- **Fuentes:** el enunciado, `docs/manual-tecnico.md` (casos de uso) y la tabla HTTP de la regla 10 de `AGENTS.md`.
- **Comprobar:**
  - cada caso de uso respeta fase, plazo, actor, validaciones y código HTTP;
  - los casos negativos existen (409 de fase, 422 de elegibilidad, 403 de dueño);
  - no se agregó funcionalidad que nadie pidió.
- **Señales de alarma:** reglas inventadas, un código HTTP distinto a la tabla, un caso del enunciado sin prueba ni petición en `postman/`.

### Rol 2 · Arquitectura (¿respeta los límites entre módulos y entre servicios?)
- **Fuentes:**
  - `AGENTS.md`, reglas 1 a 4, 11, 12, 14 y 23 a 28;
  - [servicios.md](servicios.md), [llamadas-entre-servicios.md](llamadas-entre-servicios.md) y
    [eventos-entre-servicios.md](eventos-entre-servicios.md);
  - `docs/adr/`;
  - [criterios-de-arquitectura.md](criterios-de-arquitectura.md).
- **Comprobar:**
  - entre módulos solo se importa `core.moduleapi`. Buscar con `git diff develop... | grep "^+import" | grep -v moduleapi`, mirando los imports de otros módulos;
  - nadie escribe en el esquema de otro módulo;
  - las reacciones llegan por evento, se aplican una sola vez y toleran llegar tarde o repetidas;
  - RENAP y la subida de archivos van fuera de la transacción;
  - la concurrencia usa los mecanismos de la regla 12;
  - entre servicios, HTTP para decidir y evento para avisar; ninguna relación HTTP nueva sin ADR;
  - la SAGA no deja un lugar ocupado sin empadronamiento en ningún camino de fallo.
- **Señales de alarma:**
  - un `moduleapi` que expone tipos de `domain`;
  - un slice que llama a otro;
  - una clase "común" que hace el trabajo de varios casos;
  - una decisión nueva sin ADR ni nota en el PR.

### Rol 3 · Legibilidad (¿un dev que entra con Cmd+clic encuentra todo donde espera?)
- **Fuentes:**
  - [estilo-de-codigo.md](estilo-de-codigo.md) (tabla de nombres);
  - [slice-y-capas.md](slice-y-capas.md) (plantillas);
  - el repositorio de referencia del curso.
- **Comprobar:**
  - el paquete del slice es el nombre de sus clases en minúsculas;
  - puertos, adaptadores y listeners siguen la tabla de nombres;
  - el `UseCase` se lee de arriba abajo: validar, consultar, decidir, guardar;
  - un comentario de papel en cada clase con comportamiento, y los demás comentarios solo para el porqué, sin punto final;
  - el código nuevo se parece al del módulo vecino que ya resolvió lo mismo (abrir uno y comparar);
  - el OpenAPI tiene ejemplos y `@SecurityRequirement` en lo protegido.
- **Señales de alarma:**
  - nombres `Service`, `Reader`, `Helper` o `Impl`;
  - variables de una letra;
  - `null` como bandera;
  - una forma distinta de hacer lo mismo que ya existe en otro módulo;
  - abstracciones "por si acaso".

### Rol 4 · Seguridad y privacidad (¿se puede abusar o filtrar algo?)
- **Fuentes:** `AGENTS.md`, reglas 13, 16 a 19, 25 y 26.
- **Comprobar:**
  - el rol va en el Endpoint con `@PreAuthorize` y el dueño en el UseCase;
  - el actor sale del token;
  - no hay secretos en código, propiedades, pruebas, `.http`, Postman ni Compose;
  - los logs no llevan CUI, tokens ni datos del voto;
  - cada servicio valida token y rol sin confiar en el Gateway, y `/internal/**` solo acepta `SERVICE`;
  - ningún evento, encabezado ni log permite unir a una persona con su papeleta;
  - los listados públicos no exponen CUI ni fecha de nacimiento;
  - en voting: sin vínculo participación–papeleta, sin hora, `UUID.randomUUID()` y 201 sin id.
- **Señales de alarma:**
  - `permitAll` nuevo en `SecurityConfig`;
  - un id de cuenta tomado del cuerpo o de la ruta;
  - un log con `{}` que recibe un objeto completo.

### Rol 5 · Pruebas y datos (¿la evidencia sostiene lo que el PR afirma?)
- **Fuentes:**
  - [pruebas.md](pruebas.md);
  - [persistencia-y-migraciones.md](persistencia-y-migraciones.md);
  - `AGENTS.md`, reglas 11 y 21.
- **Comprobar:**
  - cada regla nueva del dominio o del UseCase tiene su prueba unitaria, y cada prueba verifica un resultado;
  - `@WebMvcTest` cubre 400, 401 y 403;
  - la integración usa Testcontainers sin `@Transactional`;
  - lo que toca servicios tiene sus pruebas de [pruebas.md §4](pruebas.md#4-entre-servicios-pruebas-que-no-se-recortan);
  - las migraciones son nuevas (nunca se edita una aplicada), con restricciones con nombre y en el esquema del módulo;
  - las unicidades y los cupos los garantiza la base de datos.
- **Señales de alarma:**
  - pruebas que solo verifican que se llamó a un mock;
  - pruebas de "blindaje" para casos que no pasan;
  - una migración aplicada modificada;
  - una prueba desactivada.

## 3. Severidad
| Nivel | Significado | Efecto |
|---|---|---|
| Bloqueante | Rompe una regla no negociable (límites, secreto del voto, seguridad, enunciado), `verify` en rojo o un bug | No se fusiona hasta corregirlo |
| Menor | Se desvía de una guía sin romper nada (nombre, comentario, forma distinta a la del vecino) | Se corrige en el mismo PR si es barato, o queda anotado para el siguiente |
| Nota | Sugerencia u observación para más adelante | Solo informa |

## 4. Comentario en el PR
Un solo comentario de revisión, en español y en frases completas:

```text
Veredicto: listo para merge | cambios necesarios

Verificado: ./mvnw verify en verde (N pruebas), roles 1 a 5.

Bloqueantes
- archivo:línea · qué pasa · qué regla o frase del enunciado rompe · cómo corregirlo

Menores
- ...

Notas
- ...
```

- Si no hay bloqueantes, el veredicto es "listo para merge" aunque haya menores, siempre que queden anotados.
- Cada hallazgo cita su fuente (regla de `AGENTS.md`, guía, ADR o enunciado). Lo que no tiene fuente se marca como nota.
- La evidencia se cita por su resultado y su fuente (`verify` con N pruebas, Newman en la descripción del PR). Un
  pendiente se escribe como tarea del proyecto ("falta publicar la etiqueta multiplataforma"), no como límite de
  quien revisa.

## 5. Tono de descripciones y comentarios
Las descripciones, los comentarios y las revisiones son parte de la entrega: los lee quien califica. Hablan del
código, la evidencia y las decisiones, con tono profesional.
- No mencionan el equipo, el sistema operativo ni las herramientas de quien trabaja (máquina, sesión, contenedor,
  proxy, asistentes), ni a quién le toca probar algo.
- No dicen "no se pudo probar aquí" ni por qué: si algo queda pendiente, se nombra como tarea del proyecto o se
  coordina fuera del repositorio.
- No incluyen credenciales, datos personales ni detalles del entorno local más allá de lo que documenta el README.
- Si un hallazgo revela que una guía no cubría el caso, la guía se ajusta en el mismo PR o en uno `docs/...` inmediato.
