# Parte VI · Catálogo de eventos y contratos

> [← Parte V · Decisiones de las dos versiones](5-evolucion-y-decisiones.md) · [Índice del manual](../manual-tecnico.md)

Un evento cuenta un hecho ya confirmado que otro servicio debe conocer. Se guarda en el Outbox junto con el cambio que lo origina y viaja por RabbitMQ. El porqué está en el [ADR-0011](../adr/0011-datos-entre-servicios-y-eventos.md) y las reglas para agregar uno, en la [guía de eventos](../guias/eventos-entre-servicios.md). Cada evento entra a este catálogo cuando el código lo publica.

| Evento | Versión | Productor | Consumidor | Para qué |
|---|---|---|---|---|
| `RevisionResuelta` | 1 | `electoral-api` | `notifications-service` | Avisar al representante el resultado de revisar su partido o candidatura |
| `CuentaRegistrada` | 1 | `electoral-api` | `notifications-service` | Guardar el correo de contacto de la cuenta |
| `EleccionProgramada` | 1 | `electoral-api` | `enrollment-service`, `voting-service` | Abrir el empadronamiento y preparar la papeleta |
| `EleccionAbierta` | 1 | `electoral-api` | `voting-service` | Empezar a recibir papeletas |
| `EleccionCerrada` | 1 | `electoral-api` | `voting-service` | Dejar de recibir papeletas y hacer el escrutinio |
| `EmpadronamientoConfirmado` | 1 | `enrollment-service` | `notifications-service`, `voting-service` | Avisar al ciudadano su centro y su mesa, y copiar quién puede votar |
| `ResultadosDefinitivosPublicados` | 1 | `voting-service` | `electoral-api` | Llevar la elección a `PUBLICADA` |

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
| `electionId`, `code`, `name` | Elección |
| `enrollmentDeadline` | Límite de empadronamiento, en UTC |
| `startsAt` | Inicio de la jornada, en UTC: la mayoría de edad se calcula a esa fecha |
| `closesAt` | Cierre de la jornada, en UTC: desde esa hora no se aceptan papeletas, aunque el aviso del cierre no haya llegado |
| `options` | Candidaturas aprobadas, tal como quedan en la papeleta. `municipalityCode` es nulo en `PRESIDENCIA` |

```json
{
  "eventId": "9b2f1c55-6a0e-4c57-8f39-2f1f0c2c8b11",
  "type": "EleccionProgramada",
  "version": 1,
  "occurredAt": "2026-12-27T15:00:00Z",
  "data": {
    "electionId": 2,
    "code": "GT-2027",
    "name": "Elecciones Generales 2027",
    "enrollmentDeadline": "2027-05-10T14:00:00Z",
    "startsAt": "2027-06-20T13:00:00Z",
    "closesAt": "2027-06-21T00:00:00Z",
    "options": [
      {
        "candidacyId": 14,
        "position": "ALCALDIA",
        "municipalityCode": "0901",
        "candidateNames": "Ana López",
        "partyName": "Horizonte",
        "partyAcronym": "HZ"
      }
    ]
  }
}
```

## `EleccionAbierta` y `EleccionCerrada`
Llevan solo `electionId`: el resto ya llegó con `EleccionProgramada`.

```json
{
  "eventId": "1d3b7c0e-8a52-4a43-9d57-3f4f6f0b9a21",
  "type": "EleccionCerrada",
  "version": 1,
  "occurredAt": "2027-06-21T00:00:05Z",
  "data": { "electionId": 2 }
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

## `ResultadosDefinitivosPublicados`
Lleva solo `electionId`. No incluye conteos: se consultan en `voting-service`.

```json
{
  "eventId": "e4eaaaf2-d142-41b3-a1f8-5b5a1b0b7c10",
  "type": "ResultadosDefinitivosPublicados",
  "version": 1,
  "occurredAt": "2027-06-21T01:00:00Z",
  "data": { "electionId": 2 }
}
```

## Colas
| Pieza | Nombre |
|---|---|
| Exchange `topic` durable | `electoral.events` |
| Cola de `electoral-api` | `electoral-api.events` |
| Cola de notificaciones | `notifications-service.events` |
| Cola del empadronamiento | `enrollment-service.events` |
| Cola de la votación | `voting-service.events` |
| Cola de fallidos, común | `electoral.events.failed` |

Un mensaje que falla se reintenta tres veces con espera creciente y pasa a la cola de fallidos. Ahí espera a que una persona lo revise y lo reenvíe desde la consola de RabbitMQ.

![Qué evento llega a cada cola](../evidencia/10-rabbitmq-exchange.png)

---

## Contratos HTTP
El contrato de cada servicio se genera desde el código con `scripts/openapi.sh`. Con el sistema levantado también se abre en Swagger UI, en `/swagger-ui.html` del puerto de cada servicio.

- **Cada operación** dice qué hace, qué rol la puede usar y en qué fase, con un ejemplo por campo.
- **Los errores** que se listan son los que esa operación puede devolver, siempre como Problem Details ([qué significa cada código](2-blueprint-del-codigo.md#7-errores-y-respuestas)).
- **El token** de una persona sale de `POST /api/v1/auth/login` y sirve en los cuatro servicios. En las consultas de partidos y candidaturas aprobados es opcional: sin él se ve lo público.

| Servicio | Contrato | Qué ofrece |
|---|---|---|
| `electoral-api` | [electoral-api.yaml](../openapi/electoral-api.yaml) | Cuentas, elecciones, centros y mesas, partidos y candidaturas, y **las tres operaciones internas** |
| `enrollment-service` | [enrollment-service.yaml](../openapi/enrollment-service.yaml) | Empadronarse, estado de la solicitud y reporte del padrón |
| `voting-service` | [voting-service.yaml](../openapi/voting-service.yaml) | Papeleta, voto, participación y resultados |
| `notifications-service` | [notifications-service.yaml](../openapi/notifications-service.yaml) | Registro de avisos |

**Endpoints internos.** Son los únicos entre servicios. Llevan la etiqueta `Interno`, solo aceptan el rol `SERVICE` y el Gateway no los publica.

| Operación | Quién la llama | Para qué |
|---|---|---|
| `PUT /internal/v1/seat-reservations/{sagaId}` | `enrollment-service` | Reservar un lugar. Repetirla devuelve el mismo |
| `DELETE /internal/v1/seat-reservations/{sagaId}` | `enrollment-service` | Liberarlo. Repetirla no libera otro |
| `GET /internal/v1/elections/{electionId}/occupancy` | `enrollment-service` | Capacidad y lugares libres, para el reporte del padrón |

![Operaciones internas en Swagger](../evidencia/07-swagger.png)

---

> [← Parte V · Decisiones de las dos versiones](5-evolucion-y-decisiones.md) · [Índice del manual](../manual-tecnico.md)
