# ADR · índice

Formato: Fecha, Estado, Contexto, Alternativas, Decisión, Consecuencias positivas, Consecuencias negativas, Revisión, Cumplimiento. Un ADR aceptado no se edita: se reemplaza con otro.

| ADR | Decisión | Estado |
|---|---|---|
| [0001](0001-limites-de-modulos.md) | Monolito modular con 8 módulos por capacidad; ciclo elections↔partidos roto por inversión de dependencia | Aceptado |
| [0002](0002-comunicacion-entre-modulos.md) | Llamada directa para decidir; entre módulos solo eventos AFTER_COMMIT con reacciones idempotentes y red de seguridad | Aceptado |
| [0003](0003-consistencia-y-concurrencia.md) | Restricciones en BD + UPDATE condicional para el cupo + UNIQUE para la papeleta + bloqueo de la fila de la elección | Aceptado |
| [0004](0004-privacidad-del-voto.md) | Participación y papeleta sin vínculo ni hora; papeleta encerrada en `voting`; sin eventos ni logs correlacionables | Aceptado |
| [0005](0005-datos-esquemas-e-identificadores.md) | Esquema por módulo sin FK cruzadas; IDENTITY por defecto, UUID v4 en la papeleta | Aceptado |
| [0006](0006-estrategia-renap.md) | RENAP bajo demanda con fotografía; catálogos en caché en memoria; ACL en `civilregistry` | Aceptado |
| [0007](0007-servicios-de-correo-y-archivos.md) | Mailpit para correo; SeaweedFS (S3) para archivos | Aceptado |
| [0008](0008-autorizacion-por-rol-y-recurso.md) | Rol con `@PreAuthorize` en el Endpoint; dueño del recurso en el caso de uso; 404 para lo que no se puede ver | Aceptado |

