# Slice, capas y plantillas

## 1. Mapa de un módulo
```text
<modulo>/
├── core/
│   ├── moduleapi/        contrato para otros módulos: I<X>, records, enums, eventos, excepciones públicas
│   ├── port/out/         lo que el módulo necesita de afuera (repositorios, RENAP, correo, archivos)
│   ├── exception/        excepciones usadas por varios slices del módulo (solo si hacen falta)
│   ├── readmodel/        modelos de lectura compartidos por varios slices (solo si hacen falta)
│   └── event/            listeners del módulo (solo si hace falta)
├── domain/               Java puro: agregados, value objects, enums de estado, reglas
├── usecases/<caso>/      <caso> = nombre de las clases en minúsculas (registerparty, getmyballot)
│   ├── core/             <Caso>Command|Query, <Caso>UseCase, <Caso>Result
│   └── http/             <Caso>Endpoint (Request, Response y WebMapper como tipos internos privados)
└── infrastructure/
    ├── persistence|renap|email|storage|pdf/
    ├── http/             adaptadores que llaman a otro servicio
    └── messaging/        <Modulo>Listener: colas que consume el módulo
```
Nada vacío "por si acaso": un paquete aparece con su primera clase.

## 2. Orden para construir un caso de uso
1. Dominio: el método de negocio y su prueba unitaria (si hay regla).
2. `Command`/`Query` y `Result` (records).
3. Puertos de salida que falten (`port/out`).
4. `UseCase` y su prueba unitaria con dobles escritos a mano.
5. Migración, `JpaEntity`, `PersistenceMapper` y adaptador.
6. `Endpoint` y su prueba `@WebMvcTest` (400, 401, 403 y el feliz).
7. Petición en `http/` (flujo y caso negativo) y, si es crítico, prueba de integración.
8. [checklist-de-bloque.md](checklist-de-bloque.md).

## 3. Plantillas

### Command, Result
```java
package gt.edu.cunoc.electoral.partidos.usecases.registerparty.core;

public record RegisterPartyCommand(Long electionId, Long representativeAccountId, String name, String acronym) {
}
```

### UseCase
```java
// Caso de uso "registrar partido": valida fase, unicidad y deja la solicitud PENDIENTE.
@Service
public class RegisterPartyUseCase {
    private final IPartyRepository parties;
    private final IElectionGuard elections;
    private final Clock clock;

    public RegisterPartyUseCase(IPartyRepository parties, IElectionGuard elections, Clock clock) {
        this.parties = parties;
        this.elections = elections;
        this.clock = clock;
    }

    @Transactional
    public RegisterPartyResult execute(RegisterPartyCommand command) {
        elections.lockAndCheck(command.electionId(), ElectionOperation.REGISTER_PARTY);
        Party party = Party.register(command.electionId(), command.representativeAccountId(),
                command.name(), command.acronym(), clock.instant());
        Party saved = parties.save(party);
        return new RegisterPartyResult(saved.getId(), saved.getStatus().name());
    }
}
```
Un solo método público `execute`. Sin `ResponseEntity`, `HttpStatus`, `MultipartFile` ni entidades JPA.

### UseCase que llama a RENAP o sube archivos (sin `@Transactional`)
```java
public EnrollCitizenResult execute(EnrollCitizenCommand command) {
    elections.check(command.electionId(), ElectionOperation.ENROLL);          // falla rápido, sin bloquear
    CitizenRecord citizen = registry.find(command.cui());                    // externo, fuera de la transacción
    return transactions.execute(status -> {
        elections.lockAndCheck(command.electionId(), ElectionOperation.ENROLL); // la fase pudo cambiar
        return enroll(command, citizen);
    });
}
```

### Endpoint (REPR)
```java
// REPR: un Endpoint por operación; solo traduce HTTP y delega en el caso de uso.
@RestController
class RegisterPartyEndpoint {
    private final RegisterPartyUseCase useCase;

    RegisterPartyEndpoint(RegisterPartyUseCase useCase) {
        this.useCase = useCase;
    }

    @PostMapping("/api/v1/elections/{code}/parties")
    @PreAuthorize("hasRole('CITIZEN')")
    public ResponseEntity<RegisterPartyResponse> register(@PathVariable String code,
            @Valid @RequestBody RegisterPartyRequest request, Authentication caller) {
        Actor actor = Actor.from(caller);                                     // el actor sale del token
        RegisterPartyResult result = useCase.execute(RegisterPartyWebMapper.toCommand(code, actor, request));
        return ResponseEntity.created(URI.create("/api/v1/parties/" + result.id()))
                .body(RegisterPartyWebMapper.toResponse(result));
    }

    private record RegisterPartyRequest(
            @NotBlank(message = "El nombre es obligatorio")
            @Size(max = 120, message = "El nombre admite como máximo 120 caracteres")
            String name) {
    }

    private record RegisterPartyResponse(Long id, String status) {
    }

    // Traduce entre el contrato HTTP y el contrato del caso de uso.
    private static final class RegisterPartyWebMapper {
        private RegisterPartyWebMapper() { }

        static RegisterPartyCommand toCommand(String code, Actor actor, RegisterPartyRequest request) { ... }

        static RegisterPartyResponse toResponse(RegisterPartyResult result) { ... }
    }
}
```
- **Rol en el Endpoint** con `@PreAuthorize`; así el slice queda completo en su carpeta. `SecurityConfig` solo
  declara las rutas públicas. El **dueño del recurso** se verifica en el UseCase con el id del `Actor`.
- 201 con `Location` cuando existe la ruta de detalle; 200 en consultas; 204 si no hay cuerpo. Votar: 201 sin `Location` ni id.

### Puerto de salida y adaptador de persistencia
```java
// Puerto de salida: lo define el core y lo implementa el adaptador de persistencia.
public interface IPartyRepository {
    Party save(Party party);
    Optional<Party> findById(Long id);
}

// Adaptador de salida: implementa los puertos de partidos con Spring Data JPA.
@Component
class PartyPersistenceAdapter implements IPartyRepository {
    private final PartyJpaRepository parties;

    PartyPersistenceAdapter(PartyJpaRepository parties) {
        this.parties = parties;
    }

    @Override
    public Party save(Party party) {
        return PartyPersistenceMapper.toDomain(parties.save(PartyPersistenceMapper.toEntity(party)));
    }
}

// Traduce entre el dominio y la entidad JPA.
final class PartyPersistenceMapper {
    private PartyPersistenceMapper() { }
    static PartyJpaEntity toEntity(Party party) { ... }
    static Party toDomain(PartyJpaEntity entity) { ... }
}
```
Escrituras o lecturas con SQL propio: un adaptador `<X>JdbcAdapter` con `JdbcClient` y parámetros con nombre;
si arma readmodels, `I<X>QueryRepository` → `<X>QueryJdbcAdapter` (ver [persistencia-y-migraciones.md](persistencia-y-migraciones.md)).

### Contrato `moduleapi`
```java
// Única puerta de entrada de otros módulos hacia elections: fase y reloj evaluados en un solo lugar.
public interface IElectionGuard {
    void check(Long electionId, ElectionOperation operation);
    void lockAndCheck(Long electionId, ElectionOperation operation);
}
```
Solo interfaces, records, enums, eventos y excepciones propias del contrato. Nunca tipos de `domain`.
Lo implementa un adaptador del módulo dueño (package-private).

### Evento y listener (reacción entre módulos del mismo servicio)
Entre servicios la reacción llega por RabbitMQ y se escribe según
[eventos-entre-servicios.md](eventos-entre-servicios.md). Este ejemplo rige mientras `padron` esté en el monolito.
```java
public record ElectionProgrammed(Long electionId) { }        // en elections/core/moduleapi

// Reacción de padron al programar: copia las mesas congeladas en su propia transacción, después del commit
@Component
class PadronListener {                                       // padron/core/event: todo lo que padron escucha
    ...
    @TransactionalEventListener                              // AFTER_COMMIT por defecto
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(ElectionProgrammed event) {
        seatCopier.ensureCopied(event.electionId());         // INSERT ... ON CONFLICT DO NOTHING
    }
}
```
Un listener por módulo que reacciona (`PadronListener`, `VotingListener`, `ResultsListener`, `NotificationsListener`):
quien busque "a qué reacciona padron" abre `padron/core/event/PadronListener` (nombres únicos: Spring registra los
beans por nombre de clase).
El listener solo delega en una pieza idempotente de `core` (`SeatCopier`, `BallotCopier`, `Scrutiny`); esa misma
pieza la llama el caso de uso si la reacción se perdió (`seatCopier.ensureCopied(electionId)` antes de empadronar).

Para correo, el listener AFTER_COMMIT es `@Async`: en el mismo hilo retendría la conexión del trámite
mientras pide otra, y bajo concurrencia (50 empadronamientos) el pool se agota. Delega en `EmailNotifier` con
NOT_SUPPORTED. Cada guardado usa REQUIRES_NEW en el adaptador. Así SMTP se ejecuta
sin una transacción de base de datos abierta. Si falta el contacto se guarda FALLIDA sin destinatario.

### Endpoint interno
Reservar o liberar un lugar es un caso de uso más: su slice tiene la misma forma, con la ruta `/internal/v1/...` y
`@PreAuthorize("hasRole('SERVICE')")`. Detalle en [llamadas-entre-servicios.md](llamadas-entre-servicios.md).

## 4. Seguridad en el código
- `Actor` (`shared/security`): `Actor.from(authentication)` devuelve `accountId`, `role` y `cui` del token.
- Pruebas de API: `TestTokens` (en `src/test`) arma el JWT para MockMvc.
