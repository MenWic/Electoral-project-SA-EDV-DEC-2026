# Revisión de PR

Toda PR hacia `develop` se revisa con estos cinco roles antes del merge, la haya escrito quien la haya escrito.
La checklist de bloque ([checklist-de-bloque.md](checklist-de-bloque.md)) la recorre quien escribe.
Esta guía la usa quien revisa, para contrastar con criterio y no por impresión. Cada rol tiene una pregunta,
sus fuentes y cómo comprobarlo.

## 1. Preparación (una vez por PR)
1. Leer la descripción del PR. Lo que el PR dice que no hizo también se revisa.
2. Traer la rama y correr `./mvnw verify` en cada servicio que cambia. Si no está en verde, el PR no se fusiona.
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

## 4. Conversación en el PR
Los roles y las severidades ordenan la revisión, no lo que se publica. En el PR queda la conversación sobre el cambio:

1. **Quien lo sube** explica en la descripción qué resuelve y cómo probarlo.
2. **Quien revisa** comenta el problema concreto cuando lo encuentra: dónde está, qué efecto tiene y qué propone. Si es
   de una línea, comenta sobre esa línea.
3. **Quien corrige** responde con lo que cambió y el commit. Si decide no cambiarlo, dice por qué.
4. Si la corrección necesitaba una prueba, quien revisa cierra con el resultado.

Cómo se escribe:
- Con las palabras de ese cambio, sin una plantilla de secciones. Un comentario puede ser una frase.
- En afirmaciones, no en preguntas. El análisis de una decisión, con sus alternativas, va en el manual o en un ADR.
- Con el efecto antes que la regla: "el mismo empadronamiento puede enviarse dos veces" dice más que "incumple la regla 24".
- Las pruebas se cuentan si respaldan una corrección o muestran algo que la descripción no dice.
- Si no hay hallazgos ni nada que agregar, no se comenta. Nunca se escribe un hallazgo que no ocurrió.

## 5. Redacción de títulos, descripciones, comentarios y commits
Son lo primero que lee quien llega al repositorio. Responden a cuatro preguntas: qué cambia en el sistema, por qué,
cómo se comprueba y qué límites tiene.

- El título de un PR nombra el cambio en el sistema, sin códigos internos.
- El proceso de trabajo queda fuera: quién lo pidió o lo revisó, los roles, los nombres internos de etapas y lo
  que se habló fuera del PR.
- También las herramientas y el equipo de quien trabaja: máquina, sesión, proxy, asistentes.
- Un pendiente se escribe como tarea del proyecto ("falta publicar la imagen arm64"), no como límite de quien trabaja.
- Sin credenciales, datos personales ni detalles del entorno local más allá de lo que documenta el README.
- Si un hallazgo revela que una guía no cubría el caso, la guía se ajusta en el mismo PR o en uno `docs/...` inmediato.
