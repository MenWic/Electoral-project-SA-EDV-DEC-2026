# Diseñar un caso de uso con DDD

El objetivo es que cada regla viva en un solo lugar, con un nombre del negocio, y que el código se lea como lo explicaría alguien del negocio.

## 1. Preguntas antes de escribir código (en este orden)
1. **¿Qué pide el requisito, con sus palabras?** Copia la frase. Esa frase da el nombre del caso de uso y de sus métodos.
2. **¿Quién es el actor y cómo se autoriza?** Rol en el Endpoint (`@PreAuthorize`) y, si aplica, dueño del recurso en el UseCase. El actor sale del token.
3. **¿Qué servicio y qué módulo son dueños del dato que cambia?** Ese módulo tiene el slice. Los datos de otro módulo se piden a su `moduleapi`; los de otro servicio, a la copia local o por HTTP (regla 23).
4. **¿En qué fase y plazo es válida la operación?** Se pregunta a `IElectionGuard` (`check` o `lockAndCheck`), nunca se recalcula. Fuera del monolito se valida con la copia local de la elección, en un solo lugar de cada servicio.
5. **¿Qué invariante protege?** Si depende solo del estado del objeto, va en el dominio (método con nombre de negocio). Si depende de otros registros (unicidad), la garantiza la base de datos con una restricción con nombre, y el UseCase la traduce a una excepción.
6. **¿Llama a RENAP o sube archivos?** Entonces el UseCase no es `@Transactional`: primero lo externo, después `transactionTemplate.execute(...)` con `lockAndCheck` y las escrituras.
7. **¿Qué otros módulos deben enterarse?** Si deben reaccionar, el dueño publica un evento del `moduleapi` y ellos escuchan después del commit; si están en otro servicio, el evento sale por el Outbox. Votar nunca publica eventos.
8. **¿Qué puede salir mal y con qué código?** 400 forma, 404 no existe, 409 estado o unicidad, 422 regla de elegibilidad, 503 externo. Cada caso es una excepción con nombre.
9. **¿Cómo lo pruebo?** Una prueba por resultado o efecto: el camino feliz y cada excepción del punto 8.

## 2. Dónde vive cada cosa
| Pregunta | Lugar |
|---|---|
| ¿Puede este objeto pasar a este estado? | método del agregado (`election.open(now)`), lanza excepción si no aplica |
| ¿Este dato tiene un formato válido por sí mismo? | value object con validación en el constructor (`Cui`, `MunicipalityCode`) |
| ¿Hay otro registro igual? | restricción en la BD + traducción en el UseCase o el adaptador |
| ¿Queda lugar en la mesa? | `VotingTable.reserve()` con esa mesa bloqueada, y `CHECK` en la BD como respaldo |
| ¿En qué paso va el empadronamiento? ¿Se debe compensar? | `EnrollmentSaga`, que solo admite las transiciones del ADR-0010 |
| ¿Se reintenta el correo y cuándo? | `Notification`, con sus intentos y su próxima espera |
| ¿Es la fase o el plazo correcto? | `IElectionGuard` de `elections` |
| ¿Es el dueño del recurso? | UseCase, comparando con el id del token |
| ¿Tiene forma válida el JSON? | Bean Validation en el `Request` del Endpoint |
| ¿Cómo se guarda un código o un nombre (mayúsculas, espacios)? | en la fábrica o el método del agregado (`Codes.normalize`); el adaptador normaliza igual al buscar |

## 3. Cómo nombrar
- **Del negocio al inglés, siempre igual:** usa el glosario de abajo. Si un término no está, agrégalo aquí en el mismo PR.
- **Casos de uso con verbo + sustantivo del negocio:** `RegisterParty`, `ReviewCandidacy`, `EnrollCitizen`, `CastVote`, `ScheduleElection`. Nunca `Create/Update` si el negocio tiene un verbo propio (programar, observar, empadronar).
- **Métodos de dominio con el verbo de la transición:** `approve()`, `observe(reason)`, `reject(reason)`, `resubmit(...)`, `open(now)`, `close(now)`. Nada de `setStatus`.
- **Booleanos que se leen como pregunta:** `isOpen()`, `allows(operation, now)`, `hasFreeSeats()`.
- **Excepciones que dicen qué pasó:** `PartyNameAlreadyTakenException`, `EnrollmentClosedException`, `CitizenAlreadyVotedException`.
- **Estados como `enum` en español** (los ve el usuario y son términos del proceso): `CONFIGURACION`, `PENDIENTE`, `OBSERVADO`.

## 4. Glosario
| Negocio | Código |
|---|---|
| Elección, estado, calendario | `Election`, `ElectionStatus`, `ElectionCalendar` |
| Operación habilitada por fase | `ElectionOperation` (enum del `moduleapi`) |
| Centro de votación, mesa | `VotingCenter`, `VotingTable` |
| Partido político, representante | `Party`, `representativeAccountId` |
| Candidatura, cargo | `Candidacy`, `Position` (`PRESIDENCIA`, `ALCALDIA`) |
| Solicitud, revisión, historial | `ReviewProcess`, `ReviewStatus`, `ReviewRecord` |
| Tipo de solicitud, decisión | `RequestType`, `Decision` |
| Archivo, clase de archivo | `StoredFile`, `FileKind` |
| Empadronamiento | `Enrollment` |
| Reserva de un lugar en la mesa | `SeatReservation`; en el padrón, `AssignedTable` |
| Ejecución de la SAGA y su estado | `EnrollmentSaga`, `SagaStatus` (`INICIADA`, `COMPLETADA`, `FALLIDA`, `COMPENSANDO`, `COMPENSADA`) |
| Copia local de la elección | `ElectionCopy` |
| Copia local de un empadronado, sin CUI | `EnrolledVoter` |
| Contacto para notificar | `Contact` |
| Participación | `Participation` |
| Papeleta emitida, selección, voto en blanco | `CastBallot`, `Selection`, `BLANK` |
| Opción de la papeleta | `BallotOption` |
| Escrutinio, fila de conteo, estado de publicación | `Tally`, `TallyRow`, `PublicationState` (`ResultsPublication` en el `moduleapi`) |
| Notificación, estado y tipo de trámite | `Notification`, `NotificationStatus`, `NotificationKind` |
| CUI, municipio, departamento | `Cui`, `MunicipalityCode`, `DepartmentCode` |
| Cuenta, rol | `Account`, `Role` (`ADMIN`, `REVIEWER`, `CITIZEN`) |

## 5. Señales de que algo va mal
- Un `if (status == ...)` fuera del agregado: la regla se escapó del dominio.
- Un UseCase que importa otro UseCase o el `domain` de otro módulo.
- Consultar si existe y luego insertar sin restricción en la BD.
- Un método `update(...)` que recibe todos los campos: falta el verbo del negocio.
- Un nombre que necesita comentario para entenderse.
