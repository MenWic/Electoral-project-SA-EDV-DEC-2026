# Manual técnico · Sistema electoral

> Versión 2.0.0 · diciembre de 2026
> Backend de un proceso electoral simulado de Guatemala, en Java 25 y Spring Boot 4: un monolito modular y tres servicios separados de él, empadronamiento, votación y notificaciones.

## El sistema en una imagen
Seis ideas sostienen la arquitectura. Cada rama dice dónde se decidió, en qué parte se ve funcionando y con qué se cumple.

![Mapa mental de la arquitectura](diagramas/conceptos/01-mapa-mental.svg)

## Por dónde empezar
El manual se lee de principio a fin como una sola historia: **el problema, las decisiones que lo resuelven, el código que las aplica y el sistema funcionando**. También se puede entrar por la pregunta que traes:

| Quiero… | Ve a |
|---|---|
| Entender qué hace el sistema y cómo está dividido | [1 · El problema](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) y [4 · La arquitectura resultante](manual/1-problema-y-decisiones.md#4-la-arquitectura-resultante) |
| Saber por qué se decidió así y qué se descartó | [3 · Las decisiones enfrentadas](manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas) y los [ADR](adr/README.md) |
| Seguir un flujo de ejecución completo | [9.5 · La SAGA del empadronamiento](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón), [9.6 · El voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) y [9.7 · El cierre](manual/3-sistema-en-funcionamiento.md#97-cierre-escrutinio-y-publicación--07-cierre-y-resultados) |
| Leer o ampliar el código | [Parte II](manual/2-blueprint-del-codigo.md) y las [guías](guias/README.md) |
| Ver qué pasa cuando algo falla | [4.6 · Qué pasa si algo cae](manual/1-problema-y-decisiones.md#46-qué-pasa-si-algo-cae) y [9.5b · El circuito](manual/3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) |
| Revisar la seguridad y el secreto del voto | [11 · Seguridad](manual/4-operacion-y-evidencia.md#11-seguridad) y [9.6 · Privacidad del voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| Operarlo o sumar instancias | [10 · Levantar y configurar](manual/4-operacion-y-evidencia.md#10-levantar-y-configurar) |
| Integrarme por HTTP o por eventos | [Parte VI](manual/6-catalogo-de-eventos.md) |
| Conocer sus números y sus pruebas | [12 · Evidencia](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento) y [8 · Pruebas](manual/2-blueprint-del-codigo.md#8-cómo-se-prueba) |
| Saber qué lo distingue y cómo puede crecer | [14 · Criterio propio](manual/5-evolucion-y-decisiones.md#14-criterio-propio-lo-que-el-diseño-agrega) y [15 · Cómo sigue creciendo](manual/5-evolucion-y-decisiones.md#15-cómo-sigue-creciendo) |

Los términos que se repiten están en el [vocabulario](#vocabulario).

## Las seis partes

### [Parte I · El problema y las decisiones](manual/1-problema-y-decisiones.md)
**Por qué la arquitectura es esta.** Parte de cómo se usa el sistema en cada fase de una elección, enfrenta las alternativas de cada decisión y termina con los diagramas C4, los eventos, los datos de cada servicio y qué pasa si algo cae.
<br>[1 · El problema](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) · [2 · Las características](manual/1-problema-y-decisiones.md#2-las-características-que-mandan) · [3 · Las decisiones D9 a D15](manual/1-problema-y-decisiones.md#3-las-decisiones-enfrentadas) · [4 · La arquitectura resultante](manual/1-problema-y-decisiones.md#4-la-arquitectura-resultante)

### [Parte II · El blueprint del código](manual/2-blueprint-del-codigo.md)
**Cómo está construido el código.** El mapa del repositorio, un caso de uso de punta a punta y cada pieza con código real. Termina con los errores HTTP y las pruebas.
<br>[5 · Un caso de punta a punta](manual/2-blueprint-del-codigo.md#5-un-caso-de-uso-de-punta-a-punta) · [6 · Qué hace cada pieza](manual/2-blueprint-del-codigo.md#6-qué-hace-cada-pieza) · [7 · Errores](manual/2-blueprint-del-codigo.md#7-errores-y-respuestas) · [8 · Pruebas](manual/2-blueprint-del-codigo.md#8-cómo-se-prueba)

### [Parte III · El sistema en funcionamiento](manual/3-sistema-en-funcionamiento.md)
**Los flujos de ejecución, paso a paso.** Sigue la vida de una elección, de la creación a los resultados, con sus diagramas de secuencia, sus respuestas y sus mediciones. Aquí están la **SAGA (9.5)**, el **circuito (9.5b)** y la **privacidad del voto (9.6)**.
<br>[9.0 Salud](manual/3-sistema-en-funcionamiento.md#90-arranque-y-salud--00-salud) · [9.1 Cuentas y RENAP](manual/3-sistema-en-funcionamiento.md#91-cuentas-y-estrategia-de-integración-con-renap--01-cuentas) · [9.2 Elección](manual/3-sistema-en-funcionamiento.md#92-elección-centros-y-mesas--02-elección-y-centros) · [9.3 Partidos](manual/3-sistema-en-funcionamiento.md#93-partidos-y-revisión--03-partidos) · [9.4 Candidaturas](manual/3-sistema-en-funcionamiento.md#94-candidaturas--04-candidaturas) · [9.5 Padrón y SAGA](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) · [9.5b Circuito](manual/3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) · [9.6 Voto](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) · [9.7 Resultados](manual/3-sistema-en-funcionamiento.md#97-cierre-escrutinio-y-publicación--07-cierre-y-resultados) · [9.8 Notificaciones](manual/3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) · [9.9 Seguridad](manual/3-sistema-en-funcionamiento.md#99-seguridad-de-cada-servicio--09-seguridad-de-cada-servicio)

### [Parte IV · Operación y evidencia](manual/4-operacion-y-evidencia.md)
**Cómo se levanta, cómo se protege y cómo se comprueba.**
<br>[10 · Levantar y configurar](manual/4-operacion-y-evidencia.md#10-levantar-y-configurar) · [11 · Seguridad](manual/4-operacion-y-evidencia.md#11-seguridad) · [12 · Evidencia](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento)

### [Parte V · Evolución y decisiones](manual/5-evolucion-y-decisiones.md)
**De dónde viene la arquitectura, qué aporta y hacia dónde va.** Cómo se separó el monolito, qué agrega el criterio propio, qué paso seguiría ante cada señal y los quince ADR.
<br>[13 · Las decisiones del monolito, hoy](manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-monolito-hoy) · [14 · Criterio propio](manual/5-evolucion-y-decisiones.md#14-criterio-propio-lo-que-el-diseño-agrega) · [15 · Cómo sigue creciendo](manual/5-evolucion-y-decisiones.md#15-cómo-sigue-creciendo) · [16 · Registro de decisiones](manual/5-evolucion-y-decisiones.md#16-registro-de-decisiones-adr)

### [Parte VI · Catálogo de eventos y contratos](manual/6-catalogo-de-eventos.md)
**Qué viaja entre los servicios.** Campos y ejemplo de cada evento, las colas y el contrato OpenAPI de cada servicio.

---

## Vocabulario

| Término | Significado en el código |
|---|---|
| RENAP | Registro Nacional de las Personas de Guatemala. Aquí, un simulador externo que se consulta por HTTP |
| CUI | Código Único de Identificación: los 13 dígitos que identifican a una persona en RENAP |
| Empadronarse | Inscribirse para votar en una elección. El padrón es la lista de quienes ya lo hicieron, con su mesa |
| Servicio | Aplicación que se construye, arranca y falla sola, con su propia base (`enrollment-service`, `voting-service`…) |
| Módulo | Capacidad de negocio dentro de un servicio, con su paquete y su esquema (`elections`, `partidos`…) |
| `moduleapi` | Lo único de un módulo que otro módulo del mismo servicio puede importar |
| Slice | Carpeta de un caso de uso: `usecases/<caso>/http` y `usecases/<caso>/core` |
| SAGA | Trámite repartido en varios servicios, hecho de pasos locales que se pueden deshacer. Aquí, el empadronamiento |
| Compensación | La operación que deshace un paso ya confirmado: liberar el lugar reservado |
| Outbox | Tabla donde el evento se guarda junto con el cambio, para enviarlo después sin riesgo de perderlo |
| Idempotente | Que repetirlo no cambia el resultado: reservar, liberar y recibir un evento lo son |
| Copia local | Datos de otro servicio que se guardan al recibir un evento, para no tener que preguntar |
| *Fallback* | Respuesta parcial que se da cuando falta un dato de otro servicio, avisando que falta |
| Circuito | Protección que deja de llamar a un servicio caído y prueba de nuevo cada 10 segundos |
| Problem Details | Formato estándar de los errores HTTP (RFC 9457), igual en todos los servicios |
| `traceId` | Identificador que el Gateway da a cada petición, para seguirla por los logs de todos los servicios |
| ADR | Registro corto de una decisión: contexto, alternativas y consecuencias. Están en `docs/adr/` |
| Reserva | Lugar tomado en una mesa por una SAGA, confirmado o no |
| Participación / papeleta | Quién votó / qué se votó. Viven separadas y sin vínculo |

## Trazabilidad con los requisitos
Dónde está cada elemento que piden los [requisitos del proyecto](enunciados/enunciado-2.pdf).

| Requisito | Sección |
|---|---|
| C4 de contexto y de contenedores, actualizados | [1](manual/1-problema-y-decisiones.md#1-el-problema-en-una-página) y [4.1](manual/1-problema-y-decisiones.md#41-contenedores-c4-nivel-2) |
| ADR de extracción de servicios | [D9](manual/1-problema-y-decisiones.md#d9--qué-se-separa-y-en-cuántos-servicios) y [ADR-0009](adr/0009-extraccion-de-servicios.md) |
| ADR de SAGA | [D10](manual/1-problema-y-decisiones.md#d10--quién-conduce-el-empadronamiento) y [ADR-0010](adr/0010-saga-del-empadronamiento.md) |
| ADR de comunicación y seguridad entre servicios | [D13](manual/1-problema-y-decisiones.md#d13--con-qué-credencial-se-llaman-los-servicios) y [ADR-0012](adr/0012-comunicacion-y-seguridad-entre-servicios.md) |
| ADR de resiliencia | [D14](manual/1-problema-y-decisiones.md#d14--qué-hacer-cuando-el-otro-no-responde) y [ADR-0013](adr/0013-resiliencia-entre-servicios.md) |
| Secuencia de la SAGA, exitosa y compensada | [9.5](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| Ventana de un lugar reservado sin confirmar | [9.5](manual/3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| Dueño de cada dato y estrategia para el ajeno | [4.4](manual/1-problema-y-decisiones.md#44-de-quién-es-cada-dato-y-cómo-se-obtiene-el-ajeno) |
| Catálogo de eventos | [Parte VI](manual/6-catalogo-de-eventos.md) |
| Contratos OpenAPI, con los endpoints internos identificados | [Contratos HTTP](manual/6-catalogo-de-eventos.md#contratos-http) |
| Privacidad del voto en la arquitectura distribuida | [9.6](manual/3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| Evidencia de funcionamiento | [12](manual/4-operacion-y-evidencia.md#12-evidencia-de-funcionamiento) |

El manual de la versión 1.0.0, el monolito modular, se conserva con su código en la etiqueta [`v1.0.0`](../../v1.0.0/docs/manual-tecnico.md).
