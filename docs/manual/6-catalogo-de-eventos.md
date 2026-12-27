# Parte VI · Catálogo de eventos

> [← Parte V · Evolución y decisiones](5-evolucion-y-decisiones.md) · [Índice del manual](../manual-tecnico.md)

Un evento cuenta un hecho ya confirmado que otro servicio debe conocer. Se guarda en el Outbox junto con el cambio que lo origina y viaja por RabbitMQ. El porqué está en el [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md) y las reglas para agregar uno, en la [guía de eventos](../guias/eventos-entre-servicios.md). Cada evento entra a este catálogo cuando el código lo publica.

| Evento | Versión | Productor | Consumidor | Para qué |
|---|---|---|---|---|
| `RevisionResuelta` | 1 | `electoral-api` | `notifications-service` | Avisar al representante el resultado de revisar su partido o candidatura |
| `CuentaRegistrada` | 1 | `electoral-api` | `notifications-service` | Guardar el correo de contacto de la cuenta |
| `EleccionProgramada` | 1 | `electoral-api` | `enrollment-service` | Abrir el empadronamiento de la elección |
| `EmpadronamientoConfirmado` | 1 | `enrollment-service` | `notifications-service` y la votación, todavía en `electoral-api` | Avisar al ciudadano su centro y su mesa, y copiar quién puede votar |

## Sobre común
| Campo | Qué es |
|---|---|
| `eventId` | UUID del hecho. Si el mensaje se envía dos veces, no cambia: por él se descartan los repetidos |
| `type` | Nombre del evento; también es la *routing key* |
| `version` | Sube solo si un cambio rompe a los consumidores |
| `occurredAt` | Cuándo ocurrió, en UTC |
| `data` | Los datos de cada evento |

El `traceId` de la petición que lo originó viaja en el encabezado `X-Trace-Id`. Ningún evento lleva CUI, selecciones ni quién hizo la acción. Votar no genera eventos.

## `RevisionResuelta`
| Campo | Qué es |
|---|---|
| `requestType` | `PARTY` o `CANDIDACY` |
| `requestId` | Id del partido o de la candidatura |
| `representativeAccountId` | Cuenta que recibe el aviso |
| `subjectName` | Nombre del partido o de los candidatos |
| `position` | `PRESIDENCIA` o `ALCALDIA`; nulo en un partido |
| `newStatus` | `APROBADO`, `OBSERVADO` o `RECHAZADO` |
| `reason` | Motivo; nulo al aprobar |

```json
{
  "eventId": "0f8fad5b-d9cb-469f-a165-70867728950e",
  "type": "RevisionResuelta",
  "version": 1,
  "occurredAt": "2026-12-27T15:00:00Z",
  "data": {
    "requestType": "CANDIDACY",
    "requestId": 14,
    "representativeAccountId": 60,
    "subjectName": "Ana López",
    "position": "ALCALDIA",
    "newStatus": "OBSERVADO",
    "reason": "Aclarar documento"
  }
}
```

## `CuentaRegistrada`
| Campo | Qué es |
|---|---|
| `accountId` | Cuenta ciudadana |
| `email` | Correo de contacto. Es el único evento que lo lleva |

```json
{
  "eventId": "7c9e6679-7425-40de-944b-e07fc1f90ae7",
  "type": "CuentaRegistrada",
  "version": 1,
  "occurredAt": "2026-12-27T15:00:00Z",
  "data": { "accountId": 60, "email": "representante@example.org" }
}
```

## `EleccionProgramada`
| Campo | Qué es |
|---|---|
| `electionId`, `code` | Elección |
| `enrollmentDeadline` | Límite de empadronamiento, en UTC |
| `startsAt` | Inicio de la jornada, en UTC: la mayoría de edad se calcula a esa fecha |

```json
{
  "eventId": "9b2f1c55-6a0e-4c57-8f39-2f1f0c2c8b11",
  "type": "EleccionProgramada",
  "version": 1,
  "occurredAt": "2026-12-27T15:00:00Z",
  "data": {
    "electionId": 2,
    "code": "GT-2027",
    "enrollmentDeadline": "2027-05-10T14:00:00Z",
    "startsAt": "2027-06-20T13:00:00Z"
  }
}
```

## `EmpadronamientoConfirmado`
| Campo | Qué es |
|---|---|
| `electionId` | Elección |
| `citizenAccountId` | Cuenta del ciudadano |
| `tableId` | Mesa asignada, para la votación |
| `centerName`, `centerAddress` | Centro asignado |
| `tableCode` | Mesa asignada, para el aviso |
| `municipalityCode` | Municipio donde vota |

```json
{
  "eventId": "550e8400-e29b-41d4-a716-446655440000",
  "type": "EmpadronamientoConfirmado",
  "version": 1,
  "occurredAt": "2026-12-27T15:00:00Z",
  "data": {
    "electionId": 2,
    "citizenAccountId": 61,
    "tableId": 13,
    "centerName": "Escuela Central",
    "centerAddress": "6a avenida, zona 1",
    "tableCode": "M-01",
    "municipalityCode": "0901"
  }
}
```

## Colas
| Pieza | Nombre |
|---|---|
| Exchange `topic` durable | `electoral.events` |
| Cola de notificaciones | `notifications-service.events` |
| Cola del empadronamiento | `enrollment-service.events` |
| Cola de la votación | `voting-service.events` |
| Cola de fallidos, común | `electoral.events.failed` |

Un mensaje que falla se reintenta tres veces con espera creciente y pasa a la cola de fallidos. Ahí espera a que una persona lo revise y lo reenvíe desde la consola de RabbitMQ.

---

> [← Parte V · Evolución y decisiones](5-evolucion-y-decisiones.md) · [Índice del manual](../manual-tecnico.md)
