# Manual técnico · Sistema Electoral (Proyecto 1)

> Software Avanzado · Proyecto 1 · Backend de un sistema electoral simulado.
> Estado: **borrador**. Las secciones marcadas *(pendiente)* se completan con el código (modelo físico, endpoints y evidencia).

## Contenido
1. [Resumen y alcance](#1-resumen-y-alcance)
2. [Características de arquitectura y estilo elegido](#2-características-de-arquitectura-y-estilo-elegido)
3. [Diagrama de arquitectura](#3-diagrama-de-arquitectura)
4. [C4 de contexto y de contenedores](#4-c4-de-contexto-y-de-contenedores)
5. [Módulos, contratos y comunicación](#5-módulos-contratos-y-comunicación)
6. [Ciclo de vida: elección y solicitudes](#6-ciclo-de-vida-elección-y-solicitudes)
7. [Diagrama de tablas (modelo físico)](#7-diagrama-de-tablas-modelo-físico)
8. [Estrategia de integración con RENAP](#8-estrategia-de-integración-con-renap)
9. [Modelo de consistencia y privacidad del voto](#9-modelo-de-consistencia-y-privacidad-del-voto)
10. [Seguridad](#10-seguridad)
11. [Correo y almacenamiento de archivos](#11-correo-y-almacenamiento-de-archivos)
12. [Operación: configuración, contenedores y observabilidad](#12-operación-configuración-contenedores-y-observabilidad)
13. [Pruebas y verificación de la arquitectura](#13-pruebas-y-verificación-de-la-arquitectura)
14. [Decisiones de arquitectura (ADR)](#14-decisiones-de-arquitectura-adr)
15. [Evolución hacia el Proyecto 2](#15-evolución-hacia-el-proyecto-2)

---

## 1. Resumen y alcance
API REST que cubre el ciclo de una elección: configuración (calendario, centros y mesas), inscripción y revisión de partidos y candidaturas, empadronamiento con asignación de mesa, votación secreta, escrutinio y publicación de resultados. Valida a las personas contra el simulador de RENAP, notifica por correo y guarda logos y documentos en un almacenamiento compatible con S3.

**Stack:** Java 25 · Spring Boot 4.2 · PostgreSQL 17 · Flyway · Spring Security (JWT) · springdoc OpenAPI · Testcontainers · ArchUnit · JaCoCo · Docker / Compose.

**Actores:** administrador electoral, revisor electoral, ciudadano (que es representante cuando registra un partido) y público anónimo. *Representante* no es un rol: es una relación con un partido, por eso la autorización se resuelve en dos niveles (rol en la ruta y dueño del recurso en el caso de uso).

## 2. Características de arquitectura y estilo elegido
El enunciado revela cinco características que **cambian decisiones estructurales**. Las demás (escalabilidad, rendimiento, alta disponibilidad) no aparecen y se descartan a propósito: no hay caché distribuida, broker ni reintentos automáticos.

| # | Característica | Evidencia en el enunciado | Qué decide |
|---|---|---|---|
| C1 | Integridad bajo concurrencia | "no se excede la capacidad ni con solicitudes concurrentes"; una papeleta por ciudadano "aun con solicitudes simultáneas" | Dueño único del cupo, UPDATE condicional, restricciones en BD, transacciones cortas |
| C2 | Confidencialidad del voto | "ninguna tabla, evento, log, reporte ni correo puede relacionar ciudadano y selecciones" | Papeleta encapsulada en `voting`, contrato de solo agregados, UUID sin hora |
| C3 | Autorización por rol y por recurso | roles, "solo los propios", 401/403 | Rol en rutas y dueño del recurso en el caso de uso |
| C4 | Resiliencia ante servicios externos | RENAP "con fallos y demoras"; "un fallo de correo no revierte el trámite" | Un solo módulo dueño de RENAP, timeouts, correo después del commit |
| C5 | Modularidad y evolutividad | monolito modular, API pública de módulos, sin ciclos; el Proyecto 2 pasa a servicios | Contratos `moduleapi`, esquema por módulo, ArchUnit |

**Estilo: monolito modular** con *Vertical Slice Architecture* y REPR (un endpoint por caso de uso). Un solo despliegue y una sola base de datos dan consistencia transaccional simple (C1) sin el costo operativo de servicios distribuidos; los límites estrictos entre módulos (C5) preparan la separación del Proyecto 2. Detalle en [ADR-0001](adr/0001-limites-de-modulos.md).

## 3. Diagrama de arquitectura
Ocho módulos por capacidad de negocio. La flecha indica "usa el contrato `moduleapi` de". El grafo es acíclico y lo verifica ArchUnit.

![Módulos y dependencias](diagramas/03-modulos.png)

- `civilregistry` es la capa anticorrupción frente a RENAP: nadie más habla con RENAP.
- `elections` es el proveedor más consultado (fase y reloj), por eso su contrato es pequeño y estable.
- El posible ciclo `elections ↔ partidos` se rompe invirtiendo la dependencia: `elections` define la SPI `ICandidacyFacts` y `partidos` la implementa.
- `results` y `notifications` son hojas: nadie depende de ellas.

Estructura de cada módulo (slice por caso de uso):

```text
<modulo>/
├── core/moduleapi/          contrato público para otros módulos (interfaces I<X>, records, enums, eventos)
├── core/port/out/           lo que el módulo necesita de afuera
├── domain/                  Java puro: agregados, value objects, reglas
├── usecases/<caso>/http/    <Caso>Endpoint (Request, Response y mapeo como tipos internos)
├── usecases/<caso>/core/    Command/Query, UseCase, Result
└── infrastructure/          persistence (JPA/JdbcClient), renap, email, storage, pdf
```

## 4. C4 de contexto y de contenedores
**Nivel 1 · Contexto**

![C4 contexto](diagramas/01-contexto.png)

**Nivel 2 · Contenedores**

![C4 contenedores](diagramas/02-contenedores.png)

## 5. Módulos, contratos y comunicación
| Módulo | Responsabilidad | Expone (`moduleapi`) | Usado por |
|---|---|---|---|
| `elections` | Elección, calendario, fases, centros y mesas, publicación | `IElectionGuard`, `IElectionLookup`, `IVotingStructureLookup`; eventos `ElectionProgrammed`, `ElectionClosed`; SPI `ICandidacyFacts` | partidos, padron, voting, results |
| `partidos` | Partidos, candidaturas, revisión, archivos | `ICandidacyLookup`; eventos `PartyReviewed`, `CandidacyReviewed` | voting, notifications |
| `padron` | Empadronamiento y asignación de mesa | `IEnrollmentLookup`, `IEnrollmentStats`; evento `CitizenEnrolled` | voting, results, notifications |
| `voting` | Participación, papeleta, conteos | `IBallotTally` (solo agregados) | results |
| `results` | Escrutinio, participación, reportes PDF | — | — |
| `identity` | Cuentas, login, JWT | `IAccountLookup` | notifications |
| `civilregistry` | Capa anticorrupción a RENAP | `ICitizenRegistry`, `ITerritoryCatalog` | identity, elections, partidos, padron |
| `notifications` | Correo y registro de notificaciones | — | — |

**Regla de comunicación** ([ADR-0002](adr/0002-comunicacion-entre-modulos.md)):
- Para **decidir ahora** con datos de otro módulo: llamada en proceso a su `moduleapi`.
- Para **consecuencias de una transición** y **efectos secundarios**: evento publicado por el dueño y atendido **después del commit** (`AFTER_COMMIT` + `REQUIRES_NEW`). Cada reacción es idempotente y tiene una red de seguridad: si se perdió, el módulo la completa la primera vez que la necesita. Así cada transacción toca un solo módulo.

![Eventos entre módulos](diagramas/03b-eventos.png)

![Programar y cerrar](diagramas/08-secuencia-programar-cerrar.png)

## 6. Ciclo de vida: elección y solicitudes
**Elección.** La fase y el reloj se evalúan en un solo lugar (`IElectionGuard`). Un plazo vale si `ahora < límite` y venció si `ahora >= límite`. La publicación es un dato derivado del estado, no una segunda máquina de estados.

![Estados de la elección](diagramas/04-estados-eleccion.png)

**Partidos y candidaturas.** Comparten el mismo proceso de revisión (`ReviewProcess`, por composición). Cada transición queda en el historial con estado anterior, nuevo, motivo, fecha y usuario.

![Estados de la solicitud](diagramas/05-estados-solicitud.png)

## 7. Diagrama de tablas (modelo físico)
*(pendiente: se genera desde las migraciones de Flyway cuando estén escritas.)*

Un esquema por módulo y un solo usuario de base de datos. Sin claves foráneas, JOIN ni `@ManyToOne` entre esquemas: entre módulos solo viajan identificadores ([ADR-0005](adr/0005-datos-esquemas-e-identificadores.md)).

| Esquema | Tablas |
|---|---|
| `elections` | `elections`, `voting_centers`, `voting_tables` |
| `partidos` | `parties`, `candidacies`, `review_records`, `stored_files` |
| `padron` | `table_seats` (copia de mesas), `enrollments` |
| `voting` | `ballot_options` (copia de la papeleta), `participations`, `cast_ballots`, `ballot_selections` |
| `results` | `tally_rows` |
| `identity` | `accounts` |
| `notifications` | `notifications` |

## 8. Estrategia de integración con RENAP
| Tema | Decisión |
|---|---|
| **Estrategia** | Consulta **bajo demanda** por CUI en el momento del trámite. El resultado se guarda solo donde una regla lo necesita (empadronamiento: municipio y habilitación; candidatura: nombre y fecha de nacimiento). Cada catálogo territorial se carga al primer uso y vence en 24 horas. Si falla la renovación, se usa la última copia disponible y se registra una advertencia. Se descartan migración y sincronización: duplicarían datos personales y gastarían cuota sin necesidad |
| **Duplicados** | Una cuenta por CUI, un empadronamiento por elección, una candidatura activa por ciudadano, todo con restricciones con nombre en BD. No hay copia del registro que pueda duplicarse |
| **Vigencia** | Cuenta: al crearla. Candidatura: al registrar y al reenviar. Empadronamiento: al empadronarse; esa fotografía vale para toda la elección |
| **Errores de conexión** | Timeout de conexión 2 s y de lectura configurable (5 s por defecto). 403, 429, 500, 503 y errores de red o timeout → **503 Problem Details**. Un 403 requiere revisar el scope. CUI inexistente → 422. Token vencido → se pide uno nuevo una vez. Sin reintentos automáticos y **nunca dentro de una transacción**: RENAP se consulta antes de abrirla, así no queda ninguna operación incompleta |
| **Datos personales** | Se guarda lo mínimo. El CUI va en el cuerpo de la consulta (`QUERY`), no en la URL, y no se registra en logs. Credenciales solo por variables de entorno |
| **Aislamiento** | Solo `civilregistry` conoce RENAP (capa anticorrupción): traduce su modelo al nuestro, mantiene el token OAuth 2.0 en caché y traduce a 503 el rechazo por cuota del proveedor |

Detalle en [ADR-0006](adr/0006-estrategia-renap.md).

## 9. Modelo de consistencia y privacidad del voto
### 9.1 Una sola papeleta por ciudadano
- La participación tiene **clave primaria `(election_id, citizen_account_id)`**: un segundo voto choca con la base de datos aunque lleguen 10 a la vez.
- Participación y papeleta se insertan en **la misma transacción**: o existen las dos o ninguna.
- El voto toma un bloqueo compartido sobre la fila de la elección (`FOR SHARE`) y el cierre uno exclusivo (`FOR UPDATE`): el cierre espera a los votos en curso y el escrutinio cuenta exactamente los votos confirmados.

![Secuencia del voto](diagramas/07-secuencia-voto.png)

### 9.2 Cupo de mesa sin sobrepasar la capacidad
`UPDATE ... SET occupied = occupied + 1 WHERE id = ? AND occupied < capacity` sobre las mesas candidatas del municipio (más lugares libres primero). Si devuelve 0 filas se prueba la siguiente; si ninguna tiene lugar, 422 "sin cupo". La base de datos serializa cada fila, así que 50 solicitudes sobre 10 lugares dejan exactamente 10 empadronados. Se descartó `SKIP LOCKED` porque con una sola mesa podía responder "sin cupo" quedando lugares.

![Secuencia del empadronamiento](diagramas/06-secuencia-empadronamiento.png)

### 9.3 Cómo se evita relacionar ciudadano y selecciones
| Vector de correlación | Medida |
|---|---|
| Columna o FK entre participación y papeleta | No existe. La papeleta solo tiene id, elección, municipio y selecciones |
| Hora | Ninguna de las dos tablas guarda marca de tiempo |
| Secuencia del id | Papeleta con UUID v4 (aleatorio). Nunca UUID v7 ni secuencias |
| Orden físico e id de transacción (`xmin`) | Al cerrar la elección, las papeletas se reescriben en orden aleatorio |
| Eventos y correos | Votar no publica eventos ni envía correos |
| Logs | Ni el filtro HTTP ni `voting` registran usuario, cuerpo, id de papeleta o selecciones |
| Respuesta HTTP | El voto responde 201 sin id de papeleta |
| Reportes | Solo agregados por municipio o superior; `IBallotTally` nunca devuelve papeletas |

**Riesgo residual (documentado):** mientras la elección está abierta, alguien con credenciales de la base podría intentar unir filas por el id de transacción. Es inherente a la atomicidad que exige el enunciado y desaparece al cerrar.

Detalle en [ADR-0003](adr/0003-consistencia-y-concurrencia.md) y [ADR-0004](adr/0004-privacidad-del-voto.md).

### Partidos y candidaturas

Se valida el plazo antes de consultar RENAP o subir objetos. La transacción vuelve a comprobar
la elección bajo bloqueo compartido y verifica los centros municipales. El cambio de estructura
toma el bloqueo exclusivo antes de contar centros y consultar las alcaldías activas. Los índices
parciales liberan los nombres, representantes y cargos al rechazar. El historial se confirma
con la solicitud. El revisor puede decidir fuera del plazo mientras siga en CONFIGURACION.

## 10. Seguridad
- `REVIEWERS` contiene pares `usuario:contraseña` separados por comas. Los usuarios son únicos y se reservan los identificadores de 13 dígitos para ciudadanos. Al reiniciar se crean solo las cuentas que faltan. BCrypt admite hasta 72 bytes UTF-8 por contraseña.
- En una base de desarrollo que ya aplicó V3 o V5, iniciar con un volumen nuevo para que Flyway ejecute V2 en orden. Conservar el volumen anterior si contiene datos de interés.
- JWT HS256 sin estado; secreto de al menos 32 bytes por variable de entorno (la aplicación no arranca sin él).
- Administrador y revisores se crean al arrancar desde configuración externa (usuario y contraseña); el ciudadano se registra con CUI validado en RENAP y entra con CUI. Contraseñas con BCrypt.
- Rol de cada operación (`ADMIN`, `REVIEWER`, `CITIZEN`) declarado en su Endpoint con `@PreAuthorize`, y dueño del recurso en el caso de uso. El actor siempre sale del token, nunca del cuerpo.
- 401 sin token o token inválido; 403 con rol o recurso ajeno. Ambos en Problem Details con `traceId`.
- Rutas públicas explícitas: salud, documentación, login, registro y consultas públicas.

## 11. Correo y almacenamiento de archivos
| Servicio | Elección | Alternativas descartadas | Cómo se cambia |
|---|---|---|---|
| Correo | SMTP con **Mailpit** en contenedor (UI para la evidencia) | Proveedor en la nube: cuenta, secretos y cuotas | Variables `SPRING_MAIL_*` |
| Archivos | **SeaweedFS** con API S3 | MinIO Community (archivado a fines de 2025); AWS S3 o R2: cuenta y costo | Endpoint y credenciales S3 |

El correo se envía después del commit: si falla, la notificación queda `FALLIDA` en el registro y el trámite no se revierte. Detalle en [ADR-0007](adr/0007-servicios-de-correo-y-archivos.md).

### Evidencia de archivos

En el equipo de desarrollo, abrir http://localhost:8888/ y navegar a **buckets → electoral**
(o al bucket configurado en S3_BUCKET). Tras una inscripción, comprobar las carpetas de
imágenes y documentos. Para la captura ocultar claves y usar archivos ficticios. El filer
permite acceso administrativo local directo al contenido privado. Mantenerlo en loopback.
Los clientes descargan desde la API por recurso. El PDF requiere autorización incluso tras
la aprobación. Si falla la transacción se intenta eliminar la carga y, al reemplazar un
archivo, el objeto anterior se elimina después del commit. Un fallo de limpieza requiere
reconciliar los objetos huérfanos con stored_files antes de borrarlos.

## 12. Operación: configuración, contenedores y observabilidad
*(se completa con el esqueleto del proyecto.)*
- Configuración externa por variables de entorno; `.env.example` sin secretos.
- Perfiles: por defecto (desarrollo), `docker` (contenedor) y `demo` (agrega datos ficticios).
- Compose: `api`, `postgres:17` (volumen y healthcheck), `mailpit`, `seaweedfs`, en la red `electoral-net`.
- Imagen en Docker Hub: `<usuario>/electoral-api:1.0.0`, con arranque demostrado desde ella.
- Logs de texto legible con `traceId` por petición; Actuator expone solo `health` (liveness y readiness, que depende solo de la base, nunca de RENAP).

## 13. Pruebas y verificación de la arquitectura
*(se completa con el código.)*
- **Integración con Testcontainers (PostgreSQL 17):** 50 empadronamientos concurrentes sobre 10 lugares → exactamente 10; 10 votos simultáneos del mismo ciudadano → 1 participación y 1 papeleta; unicidad del nombre o siglas de un partido por restricción de BD.
- **API con MockMvc:** validaciones, códigos HTTP, 401 y 403.
- **ArchUnit:** dependencias entre capas y módulos, sin ciclos, `shared` sin depender de módulos.
- **JaCoCo:** cobertura ≥ 50 % sobre dominio y casos de uso.

## 14. Decisiones de arquitectura (ADR)
| ADR | Decisión |
|---|---|
| [0001](adr/0001-limites-de-modulos.md) | Monolito modular y límites de módulos (**ADR de límites**) |
| [0002](adr/0002-comunicacion-entre-modulos.md) | Comunicación entre módulos: llamadas a `moduleapi` y eventos después del commit |
| [0003](adr/0003-consistencia-y-concurrencia.md) | Consistencia bajo concurrencia |
| [0004](adr/0004-privacidad-del-voto.md) | Privacidad del voto |
| [0005](adr/0005-datos-esquemas-e-identificadores.md) | Propiedad de datos, esquemas e identificadores |
| [0006](adr/0006-estrategia-renap.md) | Estrategia de integración con RENAP |
| [0007](adr/0007-servicios-de-correo-y-archivos.md) | Selección de servicios externos de correo y archivos (**ADR de servicios externos**) |

## 15. Evolución hacia el Proyecto 2
- Cada módulo ya tiene contrato, esquema y eventos propios: pasar a servicio es cambiar llamadas en proceso por HTTP o mensajería.
- Las consultas en vivo que hoy hace `voting` a `elections` y `padron` se reemplazarían por copias locales alimentadas por eventos.
- Las reacciones idempotentes `AFTER_COMMIT` se trasladan tal cual a un broker.
- Votación, padrón y resultados tienen picos de demanda en momentos distintos: son los primeros candidatos a escalar por separado.
