# Parte IV · Operación y evidencia

> [← Parte III · El sistema en funcionamiento](3-sistema-en-funcionamiento.md) · [Índice del manual](../manual-tecnico.md) · [Parte V · Decisiones →](5-evolucion-y-decisiones.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - Todo el sistema **arranca con un comando** y solo tiene una entrada para los clientes: el Gateway.
> - Una petición se sigue por los cinco servicios con **un solo `traceId`**, también cuando pasa por RabbitMQ.
> - Cada requisito tiene **evidencia enlazada**: colección, paneles, registros y pruebas.

## 10. Levantar y configurar
Los pasos están en el [README](../../README.md): arranque desde las imágenes, desarrollo local, pruebas y scripts.

![Despliegue con Docker Compose](../diagramas/arquitectura/05-despliegue.svg)

- **Un comando.** `docker compose up -d --build --wait` construye y levanta todo. `compose.demo.yaml` cambia los seis servicios propios por sus imágenes `menwic/<servicio>:2.0.0`, para no compilar nada.
- **Imágenes.** Una por servicio, cada una con su `Dockerfile` en dos etapas: compila con el JDK 25 y ejecuta con `eclipse-temurin:25-jre-alpine`, con un usuario sin privilegios.
- **Puertos.** Todos escuchan solo en `127.0.0.1`. Los clientes usan el 8080 del Gateway; los demás existen para revisar cada pieza en el equipo local y para comprobar sus propios 401 y 403.
- **Una base por servicio.** El contenedor `databases` crea `enrollment`, `voting` y `notifications` con su usuario y termina. Después, cada servicio aplica sus migraciones.
- **Orden de arranque.** Compose espera a Eureka, PostgreSQL y RabbitMQ antes de iniciar los servicios. Un servicio puede tardar unos segundos en aparecer para el Gateway: en ese lapso responde 503.
- **Configuración externa.** Todo llega por variables de entorno, y `.env.example` las lista sin secretos. Perfiles: por defecto para desarrollo, `docker` con los nombres de Compose y `demo`, que agrega la elección `GT-2026-DEMO` ya publicada ([detalle](../renap-datos-demo.md#semilla-del-perfil-demo)).

### Salud
| Ruta | Qué incluye | Para qué |
|---|---|---|
| `/actuator/health/readiness` | El servicio y su base | Saber si puede atender |
| `/actuator/health` | Además, RabbitMQ | `HEALTHCHECK` de los servicios de negocio: Compose termina cuando todo está arriba |

### Crecer: más instancias de un servicio
La entrega levanta una instancia de cada servicio. El sistema está preparado para sumar otras donde haya más demanda, empadronamiento antes de la jornada y votación durante ella, sin cambiar código:

| Qué lo permite | Cómo |
|---|---|
| Reparto de peticiones | Cada instancia se registra en Eureka con su nombre, y el Gateway y `enrollment-service` alternan entre las que hay |
| Sin sesión en memoria | El token viaja en cada petición y cualquier instancia lo valida |
| Reglas en la base | El cupo, la papeleta única y la SAGA se protegen con bloqueos y restricciones de PostgreSQL, que todas las instancias comparten |
| Eventos | Las instancias se reparten la misma cola, y `processed_events` descarta los repetidos |
| Correos | Cada aviso lo aparta una sola instancia |

**Medido** con dos instancias de cada servicio de negocio:

| Prueba | Resultado |
|---|---|
| 120 empadronamientos a la vez para 40 lugares | 40 con 201 y 80 con 422. 40 lugares ocupados, 40 en el padrón, 40 en la copia de votación y 40 correos |
| 50 votos a la vez de la misma cuenta | 1 con 201 y 49 con 409 |
| 1000 votantes distintos, 50 a la vez | 1000 con 201, con tantas participaciones como papeletas |
| Una instancia de votación muere de golpe | Ningún voto a medias. Las peticiones que le tocaban reciben 503 hasta que Eureka la retira, entre 3 y 4 minutos después ([ADR-0013](../adr/0013-resiliencia-entre-servicios.md)) |

**Qué revisar antes de sumar instancias**
- **Puertos.** En Compose, cada servicio publica un puerto fijo del equipo, y dos instancias no pueden compartirlo: se quita esa publicación y se entra solo por el Gateway.
- **Conexiones a PostgreSQL.** Cada instancia abre hasta 10 y el servidor admite 100 entre todas.
- **Circuito.** Cada instancia lleva el suyo: una puede tenerlo abierto y otra no.
- **Conexiones del Gateway.** Los cupos se cuentan por instancia ([ADR-0015](../adr/0015-conexiones-del-gateway.md)).

**Más allá de este alcance.** Si PostgreSQL llegara a ser el límite, lo siguiente sería separar cada base en su propio servidor y después partir por elección las tablas que más crecen, como participaciones y papeletas. Una caché serviría para lo que se lee mucho y casi no cambia, como los resultados ya publicados. No se usa para el cupo, la participación ni la fase de la elección, donde un dato viejo permitiría algo indebido.

### Memoria
Cada contenedor tiene un límite, y Java usa como máximo la mitad para sus objetos (`MaxRAMPercentage=50`). La otra mitad queda para hilos, clases y conexiones, que también cuentan en el límite: si la suma lo pasa, Docker detiene el proceso. El Gateway tiene 512 MB porque con 50 peticiones simultáneas llega a unos 450 MB; así atendió 44 mil peticiones seguidas sin reiniciarse.

`electoral-api` tiene 1 GB porque recibe archivos: 200 inscripciones de partido, 50 a la vez y con archivos casi del tamaño máximo, terminaron bien con unos 800 MB. Además, `jdk.nio.maxCachedBufferSize` evita que cada hilo retenga una copia en memoria del último archivo que envió.

### Seguir una petición por todos los servicios
El Gateway crea un `traceId` por petición y descarta el que envíe el cliente, para que nadie pueda unir trámites distintos con el mismo valor. Un servicio conserva el que recibe y, si la llamada llega sin uno, lo crea. Viaja en el encabezado `X-Trace-Id` hacia los servicios, entre ellos y en cada mensaje de RabbitMQ. Está en cada línea del log y en cada Problem Details, así que con el valor que recibió el usuario se encuentra todo lo que pasó:

![Un empadronamiento seguido por su traceId en cinco servicios](../evidencia/12-traza.png)

En Docker los logs salen en JSON, un objeto por línea, listos para una herramienta que los junte. `scripts/logs.sh` los sigue todos a la vez. `info` registra hechos de negocio, `warn` fallos tolerados y `error` solo lo inesperado. Votar es la excepción: no deja ninguna línea ([9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto)).

---

## 11. Seguridad
Una petición se comprueba dos veces: el Gateway rechaza pronto lo que no trae un token válido, y el servicio vuelve a validarlo y decide el permiso. Así, llegar directo a un servicio no abre nada.

![Dos credenciales y dos comprobaciones](../diagramas/conceptos/08-dos-credenciales.svg)

| Quién | Qué comprueba |
|---|---|
| `gateway` | Firma, emisor y vencimiento del token en toda ruta que no sea pública. No conoce roles |
| Cada servicio | Lo mismo otra vez, más el rol, con `@PreAuthorize` en el Endpoint |
| El caso de uso | Que el recurso sea de quien lo pide: su partido, su solicitud, su papeleta |

**Dos credenciales que no se mezclan**

| | Token de usuario | Token de servicio |
|---|---|---|
| Lo firma | `electoral-api`, al iniciar sesión | `enrollment-service`, en cada llamada |
| Clave | `JWT_SECRET` | `SERVICE_JWT_SECRET` |
| Dura | 60 minutos | 1 minuto |
| Roles que puede dar | `ADMIN`, `REVIEWER`, `CITIZEN` | `SERVICE` |
| Abre | Rutas `/api/v1/**` | Solo `/internal/v1/**` de `electoral-api` |

`electoral-api` elige la clave según el emisor y **cada clave concede solo sus roles, diga lo que diga el token**. Los dos secretos miden al menos 32 bytes, y sin ellos el servicio que los usa no arranca.

**Otras medidas**
- **Rutas internas sin publicar.** `/internal/**` no tiene ruta en el Gateway: responde 404. En el [contrato OpenAPI](6-catalogo-de-eventos.md#contratos-http) llevan la etiqueta `Interno`.
- **Datos aislados.** Cada servicio entra a PostgreSQL con su usuario, que solo puede conectarse a su base.
- **Datos personales.** Los listados anónimos solo muestran lo aprobado, nunca el CUI ni la fecha de nacimiento. Ningún evento lleva CUI.
- **Archivos.** Tipo real por firma, tamaño máximo y descarga solo por la ruta del recurso, con su autorización.
- **Contraseñas** con BCrypt, y **secretos** solo en variables de entorno o en `.env`, que Git ignora.

> [!WARNING]
> **Límites aceptados.** Los servicios comparten el secreto de los tokens de usuario, como en el Proyecto 1: uno comprometido podría fabricar un token. También comparten la credencial de RabbitMQ. La salida, si hubiera más servicios o equipos, es un par de llaves para que solo `electoral-api` pueda firmar. El token de usuario vale en todos los servicios y no se puede revocar antes de que venza ([ADR-0012](../adr/0012-comunicacion-y-seguridad-entre-servicios.md)).

**Cómo crecería la identidad.** Hoy `electoral-api` guarda las cuentas y firma los tokens, suficiente para un solo sistema. Con más aplicaciones convendría un servicio de identidad aparte (IAM), que aporta tres cosas que aquí quedan fuera:
- **Revocar** un acceso antes de que venza, con tokens más cortos y renovables.
- **Un token por destino:** el que llega a un servicio indica en `aud` para cuál es, y no sirve en otro. El token de servicio ya funciona así.
- **Actuar en nombre del usuario:** cuando un servicio llama a otro, cambia el token recibido por uno para ese destino, en vez de reenviar el original. Hoy no hace falta: la única llamada interna la decide `enrollment-service` y lleva su propia credencial.

---

## 12. Evidencia de funcionamiento
| Qué pide el enunciado | Evidencia |
|---|---|
| Colección ejecutable por el Gateway, con casos negativos | `postman/` ([orden y datos](../../postman/README.md)). Corrida completa contra RENAP: 160 aserciones, todas correctas ([resumen](../evidencia/01-newman-resumen.png)). La única petición fallida es la que comprueba que `electoral-api` está detenido |
| SAGA exitosa y compensada | Carpeta 05: [exitosa](../evidencia/flujos/05-04-empadronarse-201.png), [compensada](../evidencia/flujos/05-03-solicitud-compensada-200.png) y [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) |
| Circuito abierto y recuperado | Carpeta 05b: [abierto](../evidencia/flujos/05b-02-circuito-abierto-503.png), [cerrado](../evidencia/flujos/05b-06-circuito-cerrado-422.png), [9.5b](3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) y [log](../evidencia/11-circuito.png) |
| Evento duplicado ignorado | Carpeta 08: [un solo aviso](../evidencia/flujos/08-04-un-solo-registro-200.png) y [9.8](3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) |
| 401 y 403 directo a cada servicio | Carpeta 09: [401](../evidencia/flujos/09-01-directo-sin-token-401.png), [403](../evidencia/flujos/09-02-empadronamiento-directo-403.png) y [9.9](3-sistema-en-funcionamiento.md#99-seguridad-de-cada-servicio--09-seguridad-de-cada-servicio) |
| Panel de Eureka | [Los cinco servicios registrados](../evidencia/08-eureka.png) |
| Colas de RabbitMQ | [Colas, con un mensaje en espera](../evidencia/09-rabbitmq-cola-en-espera.png) y [qué evento va a cada una](../evidencia/10-rabbitmq-exchange.png) |
| Registro de notificaciones con estados e intentos | [PENDIENTE, ENVIADA y FALLIDA](../evidencia/05-notificaciones.png) |
| Un `traceId` en todos los servicios | [Un empadronamiento](../evidencia/12-traza.png) |
| Pruebas y cobertura | [Tabla por servicio](2-blueprint-del-codigo.md#8-cómo-se-prueba) y [reportes](../cobertura/README.md) |
| Contratos | [`docs/openapi`](6-catalogo-de-eventos.md#contratos-http) y [Swagger con las rutas internas](../evidencia/07-swagger.png) |

Cada captura está descrita en [docs/evidencia](../evidencia/README.md).

### 12.1 Lo que se midió
Las pruebas automatizadas dicen que una regla se cumple. Estas mediciones muestran cuánto tarda el sistema, si el resultado sigue siendo exacto con muchas solicitudes a la vez y qué queda funcionando cuando una parte falla.

![Lo que se midió con el sistema funcionando](../diagramas/conceptos/09-lo-que-se-midio.svg)

| Qué se comprobó | Condiciones | Dónde se explica |
|---|---|---|
| Tiempos de respuesta | De 100 a 1000 peticiones por operación, salvo empadronarse, con 12. Los servicios ya habían atendido peticiones antes. Votar a la vez, la participación, las elecciones y el inicio de sesión se midieron más de una vez, y se muestra la corrida más lenta | [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| Cupo y papeleta única | Solicitudes enviadas en el mismo instante y conteo directo en las bases | [9.5](3-sistema-en-funcionamiento.md#95-programar-y-empadronarse-modelo-de-consistencia--05-programación-y-padrón) y [9.6](3-sistema-en-funcionamiento.md#96-jornada-y-voto-privacidad-del-voto--06-jornada-y-voto) |
| Una sola decisión por solicitud | Prueba de integración con PostgreSQL real: `PartidosIntegrationTests` | [9.3](3-sistema-en-funcionamiento.md#93-partidos-y-revisión--03-partidos) |
| Evento repetido | El mismo mensaje publicado dos veces en RabbitMQ, en la carpeta 08 de la colección | [9.8](3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) |
| RabbitMQ y `electoral-api` sin responder | RabbitMQ detenido, y el proceso de `electoral-api` suspendido: acepta la conexión y no contesta | [9.5b](3-sistema-en-funcionamiento.md#95b-cuando-electoral-api-no-responde--05b-circuito-abierto) y [9.8](3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) |
| Varias instancias | Dos de cada servicio de negocio, sin publicar sus puertos | [10](#crecer-más-instancias-de-un-servicio) |
| Memoria del Gateway | 50 peticiones simultáneas de forma sostenida, 44 mil en total | [10](#memoria) |
| Memoria de `electoral-api` | 200 inscripciones de partido, 50 a la vez, con logo de 1.9 MB y PDF de 4.9 MB | [10](#memoria) |
| Conexiones del Gateway | Un servicio de prueba que tarda 1 s en responder | [ADR-0015](../adr/0015-conexiones-del-gateway.md) |

Los tiempos, la carga y las caídas se midieron en una sola máquina de 4 núcleos y 15 GB, con una instancia por servicio, salvo donde se indica, y las peticiones por el Gateway. Ahí, RENAP se reemplazó por un simulador local que responde en 170 ms, para no cargar el servicio del curso. La colección completa sí usa el RENAP real, y ahí empadronarse tomó 271 ms.

> [!WARNING]
> **Hasta dónde sirven estos números.** Comparan opciones y comprueban reglas, no dicen cuántos votantes soporta el sistema en producción. También mostraron un límite: en la primera corrida de 120 empadronamientos, con los servicios recién iniciados, 26 solicitudes esperaron más de 2 s una conexión del Gateway y recibieron 503. En la segunda no hubo ninguna. El cupo de 40 se respetó igual, y quien recibió 503 puede intentar de nuevo.

**Cómo se hacen las figuras.** Todas son SVG y salen de `docs/diagramas/src/` con `scripts/diagramas.sh`: `arquitectura.py` para los diagramas C4, de estados y de despliegue, `conceptos.py` para las ideas de arquitectura, `secuencias.json` para las secuencias, `tarjetas.json` para decisiones, código, tablas y peticiones, y Mermaid para los flujos. Cada caja usa nombres reales de clases y métodos, así que se pueden buscar en el IDE.

---

> [← Parte III · El sistema en funcionamiento](3-sistema-en-funcionamiento.md) · [Índice del manual](../manual-tecnico.md) · [Parte V · Decisiones →](5-evolucion-y-decisiones.md)
