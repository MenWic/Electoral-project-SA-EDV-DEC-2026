# ADR-0007 · Servicios externos de correo y archivos

| Campo | Valor |
|---|---|
| Fecha | 19-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [9.8 Correos](../manual/3-sistema-en-funcionamiento.md#98-correos-y-registro-de-notificaciones--08-notificaciones-y-eventos) |

## Contexto
El enunciado exige correo y archivos con servicios externos al backend (contenedores locales o proveedores), cada uno detrás de una interfaz propia, sin consola ni respuestas simuladas en la demo, sin archivos en el disco del backend y con un ADR que compare al menos dos alternativas por servicio.

## Alternativas
**Correo:** Mailpit (contenedor) · proveedor SMTP en la nube (Mailtrap sandbox, Brevo).
**Archivos:** SeaweedFS con API S3 (contenedor) · MinIO (contenedor) · AWS S3 / Cloudflare R2.

## Decisión
- **Correo: Mailpit.** Sin cuenta ni secretos, UI para la evidencia, SMTP estándar. Adapter `SmtpEmailSender` detrás de `IEmailSender`.
- **Archivos: SeaweedFS (API S3).** Mantenido y Apache 2.0; trae una UI del filer para capturar la evidencia que pide la entrega. MinIO Community quedó archivado a fines de 2025 (sin imágenes mantenidas). Adapter `S3FileStorage` (AWS SDK v2, endpoint configurable) detrás de `IFileStorage`, dentro de `partidos`.

## Consecuencias positivas
- Demo autocontenida en Compose, sin dependencias de red ni cuentas.
- Cambiar a un proveedor real = cambiar variables (SMTP) o endpoint y credenciales (S3).

## Consecuencias negativas
- Los correos no llegan a buzones reales.
- SeaweedFS requiere un archivo de configuración para credenciales S3. Plan B: MinIO fijado a versión, mismo adapter.

## Revisión
Si se necesitara entrega real de correo o almacenamiento gestionado.

## Cumplimiento
Capturas de Mailpit y del registro de notificaciones; `.http` con carga, consulta y descarga autorizada y denegada (403).
