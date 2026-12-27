# Manual técnico · Sistema Electoral (Proyecto 1)

> Software Avanzado · Proyecto 1 · versión de entrega 1.0.0 (21-dic-2026).
> Backend de un proceso electoral simulado de Guatemala, construido como monolito modular en Java 25 y Spring Boot 4.

## Cómo recorrer este manual
El manual se lee de principio a fin como una sola historia: **primero el problema, luego las decisiones que lo resuelven, después el código que las aplica y por último el sistema funcionando**. Cada parte vive en su propio archivo, abre con sus tres ideas clave y cierra con el enlace a la siguiente. Si solo tenés unos minutos, empezá por la parte que responde tu pregunta.

### [Parte I · El problema y las decisiones](manual/1-problema-y-decisiones.md)
**Por qué la arquitectura es esta.** Parte de las cinco frases del enunciado que obligan a decidir la estructura y enfrenta, para cada una, las alternativas posibles. Cada decisión termina en un **dictamen** destacado y en su ADR. Cierra con los diagramas C4, los módulos, los eventos y las tablas.
<br>[1 · El problema](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) · [2 · Las características](manual/1-problema-y-decisiones.md#2-las-características-que-mandan) · [3 · Las decisiones D1–D8](manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas) · [4 · La arquitectura resultante](manual/1-problema-y-decisiones.md#4-la-arquitectura-resultante)

### [Parte II · El blueprint del código](manual/2-blueprint-del-codigo.md)
**Cómo está construido el código.** Muestra el mapa del repositorio y un caso de uso de punta a punta, y presenta cada pieza (Endpoint, UseCase, dominio, puerto, adaptador y contrato) con código real y lo que debe y no debe tener. Termina con los errores HTTP y las pruebas.
<br>[5 · Un caso de punta a punta](manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta) · [6 · Qué hace cada pieza](manual/2-blueprint-del-codigo.md#6-qué-hace-cada-pieza) · [7 · Errores](manual/2-blueprint-del-codigo.md#7-errores-y-respuestas) · [8 · Pruebas](manual/2-blueprint-del-codigo.md#8-cómo-se-prueba)

### [Parte III · El sistema en funcionamiento](manual/3-sistema-en-funcionamiento.md)
**La demostración, paso a paso.** Recorre la colección de Postman carpeta por carpeta, en el orden de vida de una elección. Cada sección dice qué demuestra, qué clase responde y muestra su captura. Aquí están la **estrategia frente a RENAP (9.1)**, el **modelo de consistencia (9.5)** y la **privacidad del voto (9.6)**.
<br>[9.0 Salud](manual/3-sistema-en-funcionamiento.md#90-arranque-y-salud--00-salud) · [9.1 Cuentas y RENAP](manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) · [9.2 Elección](manual/3-sistema-en-funcionamiento.md#92-elección-centros-y-mesas--02-elección-y-centros) · [9.3 Partidos](manual/3-sistema-en-funcionamiento.md#93-partidos-y-revisión--03-partidos) · [9.4 Candidaturas](manual/3-sistema-en-funcionamiento.md#94-candidaturas--04-candidaturas) · [9.5 Padrón](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) · [9.6 Voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) · [9.7 Resultados](manual/3-sistema-en-funcionamiento.md#97-cierre-escrutinio-y-publicación--07-cierre-y-resultados) · [9.8 Correos](manual/3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-correos)

### [Parte IV · Operación y evidencia](manual/4-operacion-y-evidencia.md)
**Cómo se levanta y cómo se comprueba.** El despliegue con Docker Compose, la seguridad y la tabla de evidencia de cada requisito.
<br>[10 · Levantar y configurar](manual/4-operacion-y-evidencia.md#10-levantar-y-configurar) · [11 · Seguridad](manual/4-operacion-y-evidencia.md#11-seguridad) · [12 · Evidencia](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento)

### [Parte V · Evolución y decisiones](manual/5-evolucion-y-decisiones.md)
**Qué cambia en el Proyecto 2.** Muestra por qué los límites de hoy son los servicios de mañana y reúne los ocho ADR.
<br>[13 · Hacia el Proyecto 2](manual/5-evolucion-y-decisiones.md#13-hacia-el-proyecto-2) · [14 · Registro de decisiones](manual/5-evolucion-y-decisiones.md#14-registro-de-decisiones-adr)

### [Parte VI · Catálogo de eventos](manual/6-catalogo-de-eventos.md)
**Qué viaja entre los servicios del Proyecto 2.** Nombre, versión, productor, consumidores, campos y ejemplo de cada evento.

---

## Entregables que pide el enunciado

El documento completo está en [enunciado-1.pdf](enunciados/enunciado-1.pdf).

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

## Vocabulario

| Término | Significado en el código |
|---|---|
| Módulo | Capacidad de negocio con paquete, esquema de base y contrato propios (`elections`, `partidos`, `padron`…) |
| `moduleapi` | Lo único de un módulo que otro puede importar: interfaces `I<X>`, records y eventos |
| Slice | Carpeta de un caso de uso: `usecases/<caso>/http` y `usecases/<caso>/core` |
| Solicitud | Partido o candidatura en revisión (PENDIENTE, OBSERVADO, APROBADO, RECHAZADO) |
| Copia congelada | Datos que un módulo copia de otro al programar la elección (mesas, papeleta) |
| Participación / papeleta | Quién votó / qué votó. Viven separadas y sin vínculo |

