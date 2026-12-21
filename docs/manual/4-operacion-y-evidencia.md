# Parte IV · Operación y evidencia

> [← Parte III · El sistema en funcionamiento](3-sistema-en-funcionamiento.md) · [Índice del manual](../manual-tecnico.md) · [Parte V · Evolución y decisiones →](5-evolucion-y-decisiones.md)

> [!TIP]
> **En esta parte, en tres ideas**
> - El sistema **arranca con un comando** desde la imagen publicada en Docker Hub, para amd64 y arm64.
> - La seguridad se resume en **JWT sin estado, rol en el Endpoint y dueño en el caso de uso**, con secretos fuera de Git.
> - Cada requisito tiene **evidencia enlazada**: colección, 46 capturas de flujos, correos, archivos, notificaciones y cobertura.

## 10. Levantar y configurar
Los pasos están en el [README](../../README.md): arranque desde la imagen publicada, desarrollo local, pruebas y scripts.

![Despliegue con Docker Compose](../diagramas/arquitectura/05-despliegue.svg)

- **Imagen.** `menwic/electoral-api:1.0.0` en Docker Hub, para amd64 y arm64. El `Dockerfile` compila en dos etapas y ejecuta con `eclipse-temurin:25-jre-alpine`, con un usuario sin privilegios y un `HEALTHCHECK` sobre la disponibilidad.
- **Compose.** `compose.demo.yaml` levanta la imagen publicada, y `compose.yaml` es para desarrollo. Los dos traen `postgres:17`, `mailpit` y `seaweedfs`, con volúmenes para la base y los archivos, y puertos que solo escuchan en `127.0.0.1` (API 8080, base 5432, Mailpit 8025, filer 8888 y S3 8333). `compose.yaml` declara la red `electoral-net`; `compose.demo.yaml` usa la red predeterminada del proyecto.
- **Configuración externa.** Todo llega por variables de entorno (`.env.example` las lista sin secretos). Perfiles: por defecto para desarrollo, `docker` con los nombres de servicio de Compose y `demo`, que agrega la elección `GT-2026-DEMO` ya publicada con los datos mínimos del enunciado ([detalle](../renap-datos-demo.md#semilla-del-perfil-demo)).
- **Observabilidad.** Logs de texto en stdout con un `traceId` por petición, el mismo que viaja en cada Problem Details. `info` registra hechos de negocio, `warn` fallos tolerados y `error` solo lo inesperado.

---

## 11. Seguridad
- JWT HS256 sin estado, con un secreto de al menos 32 bytes (`JWT_SECRET`): la aplicación no arranca sin él. Contraseñas con BCrypt.
- Rutas públicas explícitas y mínimas en `SecurityConfig`: salud, documentación, login, registro y consultas públicas. Todo lo demás exige token, y el rol se declara en cada Endpoint (D8).
- Los listados anónimos solo muestran lo aprobado y nunca el CUI ni la fecha de nacimiento.
- Archivos: tipo real por firma, tamaño máximo, clave generada por el servidor y descarga solo por la ruta del recurso, con su autorización. Nada se guarda en el disco del backend.
- Secretos fuera de Git: variables de entorno o `.env`, que Git ignora.

---

## 12. Evidencia de funcionamiento
| Evidencia | Dónde |
|---|---|
| Colección por flujo, con casos negativos y entorno sin secretos | `postman/` (herramienta, orden y datos en [postman/README.md](../../postman/README.md)). Corrida completa contra RENAP: 97 peticiones y 107 aserciones, sin fallos ([captura](../evidencia/01-newman-resumen.png)) |
| Respuestas reales de cada flujo | Tarjetas de la [Parte III](3-sistema-en-funcionamiento.md#parte-iii--el-sistema-en-funcionamiento) |
| Capturas de cada flujo en Postman | 46 capturas de las carpetas 00 a 08, en el orden de la Parte III ([índice](../evidencia/flujos/README.md)) |
| Correos recibidos | Mailpit en http://127.0.0.1:8025 ([bandeja](../evidencia/02-mailpit-bandeja.png) y [confirmación de empadronamiento](../evidencia/03-mailpit-empadronamiento.png)) |
| Archivos en el almacenamiento | Filer de SeaweedFS en http://127.0.0.1:8888, carpeta `buckets/electoral` ([captura](../evidencia/04-seaweedfs-filer.png)) |
| Registro de notificaciones con su estado | `GET /api/v1/notifications` con el administrador (carpeta 08) ([captura](../evidencia/05-notificaciones.png)) |
| Fallos controlados de RENAP | CUI reservados en [renap-datos-demo.md](../renap-datos-demo.md) |
| Cobertura | [`docs/cobertura/index.html`](../cobertura/index.html) |
| Resultados definitivos en PDF | `GET /api/v1/elections/{code}/results` con `Accept: application/pdf` ([captura](../evidencia/06-resultados-pdf.png)) |
| Documentación interactiva | Swagger UI en http://127.0.0.1:8080/swagger-ui.html ([captura](../evidencia/07-swagger.png)) |
| Imagen para amd64 y arm64 | `menwic/electoral-api:1.0.0` en Docker Hub ([captura](../evidencia/08-imagen-multiplataforma.png)) |

Cada captura está descrita, con el requisito que cubre, en [docs/evidencia/README.md](../evidencia/README.md).

**Cómo se hacen las figuras.** Todas son SVG. Los diagramas de `docs/diagramas/arquitectura/` se dibujaron a mano con los logos de cada tecnología. El resto se genera con `scripts/diagramas.sh` desde `docs/diagramas/src/`: Mermaid para flujos y estados, y `tarjetas.json` para decisiones, código, tablas, secuencias y peticiones. Cada caja usa nombres reales de clases y métodos, así que se pueden buscar en el IDE.

El filer da acceso administrativo directo al contenido privado: por eso solo escucha en `127.0.0.1`, y en las capturas se ocultan las claves y se usan archivos ficticios.

---

> [← Parte III · El sistema en funcionamiento](3-sistema-en-funcionamiento.md) · [Índice del manual](../manual-tecnico.md) · [Parte V · Evolución y decisiones →](5-evolucion-y-decisiones.md)
