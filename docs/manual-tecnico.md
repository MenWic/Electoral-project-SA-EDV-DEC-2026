# Manual técnico · Sistema Electoral (Proyecto 1)

> Software Avanzado · Proyecto 1 · versión de entrega 1.0.0 (21-dic-2026).
> Backend de un proceso electoral simulado de Guatemala, construido como monolito modular en Java 25 y Spring Boot 4.

## Cómo leer este manual
El manual está dividido en cinco partes, una por archivo, y sigue el camino que recorre quien llega al proyecto por primera vez. Cada parte abre y cierra con enlaces a la anterior, a la siguiente y a este índice.

| Parte | Pregunta que responde | Para qué sirve |
|---|---|---|
| [I · El problema y las decisiones](manual/1-problema-y-decisiones.md) | ¿Qué hacía difícil este sistema y por qué la arquitectura es esta? | Entender las decisiones antes de ver el código |
| [II · El blueprint del código](manual/2-blueprint-del-codigo.md) | ¿Dónde está cada cosa y qué reglas sigue? | Abrir el IDE y encontrar todo donde se espera |
| [III · El sistema en funcionamiento](manual/3-sistema-en-funcionamiento.md) | ¿Qué pasa por dentro en cada paso de la demostración? | Seguir la colección de Postman y saber qué clase responde |
| [IV · Operación y evidencia](manual/4-operacion-y-evidencia.md) | ¿Cómo se levanta, se protege y se comprueba? | Arrancar desde la imagen y mostrar la evidencia |
| [V · Evolución y decisiones](manual/5-evolucion-y-decisiones.md) | ¿Qué cambia en el Proyecto 2? | Ver que los límites de hoy preparan los servicios de mañana |

Todas las figuras son SVG. Los diagramas de arquitectura de `docs/diagramas/arquitectura/` (contexto, contenedores, módulos, eventos, componentes y despliegue) se dibujaron a mano con los logos de cada tecnología. El resto se genera con `scripts/diagramas.sh` desde `docs/diagramas/src/`: los diagramas de flujo y de estados desde fuentes Mermaid, y las tarjetas de decisión, código, tablas, secuencias y petición desde `tarjetas.json`. Cada caja usa los nombres reales de clases, paquetes y métodos, así que cualquier nombre que aparezca aquí se puede buscar en el IDE.

## Guion para presentar el proyecto
El manual está pensado para exponer siguiéndolo de arriba abajo. Cada paso tiene **un mensaje que defender** y la sección que lo respalda.

| # | Qué mostrar | Mensaje que defender | Dónde |
|---|---|---|---|
| 1 | El problema y sus cinco exigencias | **Lo difícil no son las pantallas: son la concurrencia, el secreto del voto y la evolución a servicios** | [§1 y §2](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) |
| 2 | El mapa de características a decisiones | **Cada decisión responde a una exigencia y tiene una prueba que la demuestra** | [§3](manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas) |
| 3 | D1 a D8, una por una | **Comparamos alternativas, elegimos con criterio y aceptamos un costo explícito** | [D1](manual/1-problema-y-decisiones.md#d1--cómo-partimos-el-sistema) a [D8](manual/1-problema-y-decisiones.md#d8--dónde-se-decide-quién-puede-qué) |
| 4 | Contenedores, módulos, eventos y tablas | **Ocho módulos sin ciclos, un esquema por módulo y 19 tablas que protegen las reglas** | [§4](manual/1-problema-y-decisiones.md#4-la-arquitectura-resultante) |
| 5 | Un caso de uso de punta a punta y sus piezas | **Todo el código se construye igual: quien entiende un slice entiende todos** | [§5 y §6](manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta) |
| 6 | Errores y pruebas | **409 es estado, 422 es regla; 154 pruebas y 90,6 % de cobertura lo vigilan** | [§7 y §8](manual/2-blueprint-del-codigo.md#7-errores-y-respuestas) |
| 7 | La demo en Postman, carpeta por carpeta | **El cupo nunca se excede y nadie puede relacionar al ciudadano con su voto** | [Parte III](manual/3-sistema-en-funcionamiento.md), sobre todo [9.5](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [9.6](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| 8 | Imagen, seguridad y evidencia | **Arranca con un comando y cada requisito tiene su evidencia** | [Parte IV](manual/4-operacion-y-evidencia.md) |
| 9 | Hacia el Proyecto 2 | **Los límites de hoy son los servicios de mañana** | [Parte V](manual/5-evolucion-y-decisiones.md) |

**Entregables del manual que pide el enunciado**

| Entregable | Sección |
|---|---|
| Diagrama de arquitectura | [4.2 Módulos y contratos](manual/1-problema-y-decisiones.md#42-módulos-y-contratos) |
| C4 de contexto y de contenedores | [1](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) y [4.1](manual/1-problema-y-decisiones.md#41-contenedores-c4-nivel-2) |
| Diagrama de tablas (modelo físico) | [4.4 Datos: modelo físico](manual/1-problema-y-decisiones.md#44-datos-modelo-físico) |
| ADR de límites y ADR de servicios externos (ocho ADR en total, uno por decisión) | [D1](manual/1-problema-y-decisiones.md#d1--cómo-partimos-el-sistema) ([ADR-0001](adr/0001-limites-de-modulos.md)) y [D7](manual/1-problema-y-decisiones.md#d7--qué-servicios-envían-correos-y-guardan-archivos) ([ADR-0007](adr/0007-servicios-de-correo-y-archivos.md)) · [índice de ADR](adr/README.md) |
| Estrategia de integración con RENAP | [9.1](manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) |
| Modelo de consistencia y privacidad del voto | [9.5](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [9.6](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| Diagramas adicionales | Secuencias de [empadronamiento](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto), estados de la elección y de las solicitudes, [componentes de un módulo](manual/2-blueprint-del-codigo.md), [despliegue](manual/4-operacion-y-evidencia.md#10-levantar-y-configurar), [eventos](manual/1-problema-y-decisiones.md#43-eventos-entre-módulos) y [blueprint del código](manual/2-blueprint-del-codigo.md) |
| Evidencia de funcionamiento | [12 Evidencia](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento): colección de Postman, capturas de cada flujo, correos, archivos y registro de notificaciones |

**Vocabulario**

| Término | Significado en el código |
|---|---|
| Módulo | Capacidad de negocio con paquete, esquema de base y contrato propios (`elections`, `partidos`, `padron`…) |
| `moduleapi` | Lo único de un módulo que otro puede importar: interfaces `I<X>`, records y eventos |
| Slice | Carpeta de un caso de uso: `usecases/<caso>/http` y `usecases/<caso>/core` |
| Solicitud | Partido o candidatura en revisión (PENDIENTE, OBSERVADO, APROBADO, RECHAZADO) |
| Copia congelada | Datos que un módulo copia de otro al programar la elección (mesas, papeleta) |
| Participación / papeleta | Quién votó / qué votó. Viven separadas y sin vínculo |

---

## Contenido

**[Parte I · El problema y las decisiones](manual/1-problema-y-decisiones.md)**

- [1. El problema en una página](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página)
- [2. Las características que mandan](manual/1-problema-y-decisiones.md#2-las-características-que-mandan)
- [3. Las decisiones, enfrentadas](manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas)
  - [D1 · ¿Cómo partimos el sistema?](manual/1-problema-y-decisiones.md#d1--cómo-partimos-el-sistema)
  - [D2 · ¿Cómo se hablan los módulos?](manual/1-problema-y-decisiones.md#d2--cómo-se-hablan-los-módulos)
  - [D3 · ¿De quién es cada dato?](manual/1-problema-y-decisiones.md#d3--de-quién-es-cada-dato)
  - [D4 · ¿Cómo se evita pasarse del cupo?](manual/1-problema-y-decisiones.md#d4--cómo-se-evita-pasarse-del-cupo)
  - [D5 · ¿Cómo se protege el secreto del voto?](manual/1-problema-y-decisiones.md#d5--cómo-se-protege-el-secreto-del-voto)
  - [D6 · ¿Copiamos RENAP o lo consultamos?](manual/1-problema-y-decisiones.md#d6--copiamos-renap-o-lo-consultamos)
  - [D7 · ¿Qué servicios envían correos y guardan archivos?](manual/1-problema-y-decisiones.md#d7--qué-servicios-envían-correos-y-guardan-archivos)
  - [D8 · ¿Dónde se decide quién puede qué?](manual/1-problema-y-decisiones.md#d8--dónde-se-decide-quién-puede-qué)
- [4. La arquitectura resultante](manual/1-problema-y-decisiones.md#4-la-arquitectura-resultante)

**[Parte II · El blueprint del código](manual/2-blueprint-del-codigo.md)**

- [5. Un caso de uso de punta a punta](manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta)
- [6. Qué hace cada pieza](manual/2-blueprint-del-codigo.md#6-qué-hace-cada-pieza)
- [7. Errores y respuestas](manual/2-blueprint-del-codigo.md#7-errores-y-respuestas)
- [8. Cómo se prueba](manual/2-blueprint-del-codigo.md#8-cómo-se-prueba)

**[Parte III · El sistema en funcionamiento](manual/3-sistema-en-funcionamiento.md)**

- [9.0 Arranque y salud · 00 Salud](manual/3-sistema-en-funcionamiento.md#90-arranque-y-salud--00-salud)
- [9.1 Cuentas y estrategia de integración con RENAP · 01 Cuentas](manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas)
- [9.2 Elección, centros y mesas · 02 Elección y centros](manual/3-sistema-en-funcionamiento.md#92-elección-centros-y-mesas--02-elección-y-centros)
- [9.3 Partidos y revisión · 03 Partidos](manual/3-sistema-en-funcionamiento.md#93-partidos-y-revisión--03-partidos)
- [9.4 Candidaturas · 04 Candidaturas](manual/3-sistema-en-funcionamiento.md#94-candidaturas--04-candidaturas)
- [9.5 Programar y empadronarse: modelo de consistencia · 05 Programación y padrón](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón)
- [9.6 Jornada y voto: privacidad del voto · 06 Jornada y voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto)
- [9.7 Cierre, escrutinio y publicación · 07 Cierre y resultados](manual/3-sistema-en-funcionamiento.md#97-cierre-escrutinio-y-publicación--07-cierre-y-resultados)
- [9.8 Correos y registro de notificaciones · 08 Correos](manual/3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-correos)

**[Parte IV · Operación y evidencia](manual/4-operacion-y-evidencia.md)**

- [10. Levantar y configurar](manual/4-operacion-y-evidencia.md#10-levantar-y-configurar)
- [11. Seguridad](manual/4-operacion-y-evidencia.md#11-seguridad)
- [12. Evidencia de funcionamiento](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento)

**[Parte V · Evolución y decisiones](manual/5-evolucion-y-decisiones.md)**

- [13. Hacia el Proyecto 2](manual/5-evolucion-y-decisiones.md#13-hacia-el-proyecto-2)
- [14. Registro de decisiones (ADR)](manual/5-evolucion-y-decisiones.md#14-registro-de-decisiones-adr)
