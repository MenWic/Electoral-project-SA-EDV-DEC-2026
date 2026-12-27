# ADR-0008 · Autorización por rol y por recurso

| Campo | Valor |
|---|---|
| Fecha | 21-dic-2026 |
| Estado | **Aceptado** |
| Detalle | Manual técnico: [Parte V](../manual/5-evolucion-y-decisiones.md#13-las-decisiones-del-proyecto-1-hoy) y [11 Seguridad](../manual/4-operacion-y-evidencia.md#11-seguridad) |

## Contexto
El enunciado pide autorización por rol y por recurso, con casos 401 y 403: "solo los propios" y "solo el administrador". Hay tres roles (`ADMIN`, `REVIEWER`, `CITIZEN`), pero "representante" no es un rol: es el ciudadano que registró el partido. Los documentos privados no deben estar disponibles públicamente, y las solicitudes no aprobadas no deben ser visibles para el público.

## Alternativas
- **Todo en `SecurityConfig`.** Un solo lugar, pero no sabe de quién es cada partido y crece con cada endpoint.
- **Rol en el Endpoint y dueño en el caso de uso.** Cada regla queda junto al caso que la usa, pero la comprobación de dueño se escribe en cada caso que la necesita.
- **Permisos por recurso en la base (ACL).** Muy flexible, pero agrega tablas y reglas de más para tres roles.

## Decisión
Dos niveles:
- **Rol:** `@PreAuthorize` en cada Endpoint. `SecurityConfig` solo enumera las rutas públicas y exige token en todo lo demás.
- **Recurso:** el caso de uso compara el actor del token (`Actor.from(authentication)`) con el dueño del recurso. En `partidos`, `RequestAccess` concentra quién puede ver lo privado.

Lo que alguien no puede ver responde 404, para no revelar que existe.

## Consecuencias positivas
- Cada slice queda completo en su carpeta: la ruta, el rol y la regla de propiedad se leen juntos.
- El actor nunca llega en el cuerpo de la petición, así que nadie puede actuar en nombre de otro.

## Consecuencias negativas
- La comprobación de dueño se repite en los casos de uso que la necesitan. Se mitiga con helpers como `RequestAccess`.

## Revisión
Si aparecen permisos finos por usuario o delegación (por ejemplo, varios representantes por partido).

## Cumplimiento
Pruebas MockMvc de 401 y 403 por Endpoint. Casos negativos en Postman: crear una elección como ciudadano (403), corregir el partido de otro ciudadano (403), solicitud pendiente sin sesión (404) y documento legal sin sesión (404).
