# Estilo de código

Modelo visual: el repositorio didáctico del curso. Si dudas cómo se ve algo, imita la plantilla de
[slice-y-capas.md](slice-y-capas.md) antes de inventar.

## 1. Idioma
- Código (clases, métodos, variables, rutas, campos JSON) en **inglés**.
- En **español**: mensajes al usuario (`detail`, validaciones), comentarios, logs, migraciones, estados (`enum`) y los módulos `partidos` y `padron`.

## 2. Nombres
| Elemento | Forma | Ejemplo |
|---|---|---|
| Caso de uso (paquete) | verbo del negocio, minúsculas, una palabra si se puede | `usecases/register`, `usecases/review`, `usecases/enroll` |
| Clases del slice | `<Verbo><Sustantivo>` + sufijo | `RegisterPartyCommand`, `RegisterPartyUseCase`, `RegisterPartyResult`, `RegisterPartyEndpoint` |
| Consultas | `<Get/List/Find...>Query` y resultado o readmodel | `ListApprovedPartiesQuery`, `PartyDetails` |
| Interfaces | prefijo `I`, solo en `port/out` y `moduleapi` | `IPartyRepository`, `IElectionGuard` |
| Adaptadores | tecnología + rol | `PartyPersistenceAdapter`, `RenapCitizenRegistry`, `S3FileStorage`, `SmtpEmailSender` |
| Entidad JPA y mapper | `<X>JpaEntity`, `<X>PersistenceMapper` | `PartyJpaEntity` |
| Eventos | hecho en pasado | `ElectionProgrammed`, `PartyReviewed` |
| Excepciones | lo que pasó + `Exception` | `PartyNameAlreadyTakenException` |
| Pruebas | clase + `Tests` / `IntegrationTests`; método en inglés que describe el comportamiento | `rejectsDuplicateNameWithoutSaving()` |

Prohibido: `Impl`, `Manager`, `Helper`, `Utils`, `Data`, `Info`, `Dto` en nombres nuevos; abreviaturas (`elec`, `cand`).

## 3. Forma de una clase
- Orden: constantes, campos, constructores, métodos públicos, métodos privados.
- **Constructor explícito** con todas las dependencias (`private final`), como en el repositorio de referencia. Sin inyección por campo ni por setter.
- **Visibilidad mínima:** Endpoints, entidades JPA, repositorios Spring Data, mappers y adaptadores son package-private. Público solo lo que otro paquete usa (UseCase, Command, Result, contratos, dominio).
- Métodos cortos con un propósito; **guard clauses** al inicio en lugar de `if/else` anidados.
- `var` solo cuando el tipo se lee en la misma línea.
- Records para Command, Query, Result, readmodels, contratos, eventos y value objects. Un value object valida en el constructor compacto.
- Clases de dominio con estado: campos `private`, sin setters; los cambios entran por métodos con nombre de negocio. Getters de una línea (`public Long getId() { return id; }`) o `@Getter` de Lombok.
- Clases de utilidad (`final`, constructor privado, métodos `static`) solo para mappers y normalizadores.

## 4. Lombok (solo esto)
`@Getter` en dominio y entidades JPA, y `@Slf4j`. Nada de `@Data`, `@Setter`, `@Builder`, `@AllArgsConstructor`, `@RequiredArgsConstructor` ni `@Value`: los constructores se escriben, se leen como documentación de dependencias.

## 5. Comentarios
- Una línea al inicio de cada clase con su papel, como en la referencia: `// Caso de uso "registrar partido": ...`, `// Adaptador de salida: ...`.
- Dentro del código, solo el **porqué** que no se ve (una restricción del enunciado, una decisión de concurrencia o de privacidad). Nunca repetir lo que el código dice.
- `package-info.java` solo en `core/moduleapi` (qué publica y para quién).

## 6. Excepciones y errores
- Cada error del negocio es una clase que hereda de la base de `shared/errors` según el código HTTP que corresponde (tabla en `AGENTS.md`, regla 10). El mensaje en español, listo para el usuario, sin datos personales ni del voto.
- Excepciones usadas solo dentro del módulo: `<modulo>/core/exception`. Las que otro módulo necesita: en su `moduleapi`.
- Nunca capturar `Exception` para ocultarla. Se captura solo para traducir (por ejemplo la violación de una restricción con nombre a `PartyNameAlreadyTakenException`) o en un listener de correo para marcar FALLIDA.

## 7. Logs
`@Slf4j`. `info` para hechos de negocio (`"Partido {} registrado"` con id, nunca CUI ni correo completo), `warn` para fallos tolerados (RENAP caído, correo fallido), `error` solo para lo inesperado. En `voting` no se registra nada que identifique al votante o su elección.

## 8. Formato
- Indentación de 4 espacios; líneas de hasta ~120 columnas; continuación con 8 espacios.
- Imports explícitos (sin `*`), sin imports sin usar.
- Una línea en blanco entre métodos; sin bloques de código comentado.
