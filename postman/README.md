# Colección de Postman

Evidencia ejecutable del enunciado: cada carpeta es un flujo, en el orden en que se recorre, con sus casos negativos.

| Archivo | Para qué |
| --- | --- |
| `electoral.postman_collection.json` | Peticiones, pruebas de cada respuesta y variables que se llenan solas (tokens, ids, plazos) |
| `local.postman_environment.json` | Entorno local de ejemplo: URL, usuarios y contraseñas ficticias de `.env.example`, CUI de prueba de RENAP |

## Antes de empezar

1. Sistema arriba (`scripts/up.sh`) y readiness en 200. `baseUrl` apunta al Gateway. Solo la carpeta 09 va directa a los servicios
   (`electoralApiUrl`, `enrollmentApiUrl` y `votingApiUrl`), para comprobar que se protegen por sí mismos.
   `mailpitUrl` y `rabbitUrl` son la bandeja de correo y la consola de RabbitMQ.
   Justo después de arrancar, un 503 significa que el servicio aún se está registrando en Eureka: repite en unos segundos.
2. Si cambiaste usuarios o contraseñas en tu `.env`, cámbialos también en el entorno. No guardes ahí credenciales reales.
3. Solo puede haber una elección sin publicar: corre la colección completa sobre una base sin otra elección activa.

## Con Postman

1. **Import** de los dos archivos y elige el entorno **Electoral local** arriba a la derecha.
2. **Settings → General → Working directory**: la raíz del repositorio. Así Postman encuentra `http/files/logo.png`,
   `http/files/constancia.pdf` y `target/postman/logo-grande.png` (lo crea `scripts/postman.sh`; o bien
   `mkdir -p target/postman && head -c 3000000 /dev/zero > target/postman/logo-grande.png`).
3. Recorre las carpetas en orden con **Send** o con **Run collection**. Para hacerlo a mano sube `phaseMinutes` a 10.

## Con la terminal

```sh
scripts/postman.sh                                  # todas las carpetas
scripts/postman.sh "01 Cuentas" "03 Partidos"       # solo algunas
```

Usa Newman con `npx` (necesita Node) y guarda la salida en `logs/postman-*.log`.

## Orden y contenido

| Carpeta | Flujo | Negativos |
| --- | --- | --- |
| 00 Salud | health, readiness | ruta protegida sin token (401) |
| 01 Cuentas | login de administrador y revisor, registro y login de tres ciudadanos | CUI inválido (400), duplicado (409), inhabilitado (422), RENAP 503, 500 y lento (503), contraseña incorrecta (401) |
| 02 Elección y centros | elección con plazos a `phaseMinutes`, centro, mesas, capacidad | segunda elección (409), sin token (401), ciudadano (403), municipio ajeno al departamento (422), capacidad 0 (400), abrir en CONFIGURACION (409) |
| 03 Partidos | inscribir, observar, corregir, aprobar, rechazar, historial, descargas | PDF como logo (422), 3 MB (413), pendiente oculto (404), nombre duplicado (409), dos partidos (409), sin motivo (422), ciudadano revisa (403), corrección ajena (403), aprobado final (409), documento sin sesión (401, lo rechaza el Gateway) |
| 04 Candidaturas | presidencia y alcaldía, aprobar, foto, listados públicos, mis solicitudes | municipio sin centros, menor de edad, el representante, partido rechazado (422), otra presidencia (409), borrar el último centro (409) |
| 05 Programación y padrón | programar, un empadronamiento que falla y se compensa, empadronar dos ciudadanos, estado de las solicitudes, reporte y ocupación | falla después de reservar (503), repetir (409), sin token (401), administrador (403), solicitud ajena (404), reporte y solicitudes como ciudadano (403) |
| 06 Jornada y voto | abrir, participación pública, mi papeleta, votar y voto en blanco del segundo ciudadano | papeleta sin un cargo (422), administrador (403), votar otra vez (409) |
| 07 Cierre y resultados | cerrar (escrutinio automático), publicar preliminares y definitivos, resultados en JSON y PDF, y elección PUBLICADA | definitivos antes de preliminares (409), resultados antes de preliminares (409), PDF antes de definitivos (409) |
| 08 Notificaciones y eventos | correos recibidos en Mailpit, registro con estados e intentos (admin) y un mismo evento publicado dos veces en RabbitMQ, que deja un solo registro y un solo correo | registro sin token (401), como ciudadano (403) |
| 09 Seguridad de cada servicio | peticiones directas a `electoral-api`, `enrollment-service` y `voting-service`, y rutas internas que el Gateway no publica (404) | sin token (401), rol sin permiso (403), una persona en una ruta interna (403) |

## Datos y tiempos

- `Crear elección` genera un código nuevo (`GT-MMddHHmm`) y plazos a `phaseMinutes` de distancia: partidos, candidaturas,
  padrón, inicio y cierre. Las peticiones de programar, abrir y cerrar esperan solas a que llegue su hora,
  y las que dependen de un evento esperan 4 segundos a que llegue a su servicio.
- Los CUI del entorno existen en RENAP: dos ciudadanos de 0901 (donde está el centro), un candidato presidencial,
  uno municipal de 0901, un menor de edad y uno inhabilitado. `9999999990001`, `…0002` y `…0003` son los fallos controlados.
- `failingCui` es el candidato municipal. Con el perfil `demo`, su registro en el padrón falla siempre después de reservar
  el lugar (`electoral.demo.failing-cui`): así se ve la compensación sin tocar nada a mano.
- El empadronamiento cierra al abrir la jornada. El cierre de la votación ocurre cuatro intervalos después de crear la elección.

## Al agregar un endpoint

Agrega la petición en la carpeta de su flujo con al menos un caso negativo y una prueba de estado
(`pm.test("201", () => pm.response.to.have.status(201))`). Los valores que cambian van en variables, nunca secretos.
Exporta como **Collection v2.1** sobre el mismo archivo para que el diff se pueda revisar.
