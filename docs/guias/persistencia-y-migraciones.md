# Persistencia y migraciones

## 1. Bases, esquemas y propiedad
- **Una base por servicio**, con un usuario que solo puede conectarse a ella y Flyway propio. Pueden compartir el servidor PostgreSQL, nunca la base: separar por esquemas no basta.
- Dentro de cada base, un esquema por módulo. Al extraer un módulo conserva el nombre de su esquema, así las entidades se mudan sin editar. `civilregistry` no tiene tablas.
- `outbox_events` y `processed_events` viven en el esquema `messaging` de cada servicio que las usa.
- Un módulo **solo lee y escribe su esquema**. Entre esquemas viajan ids (`election_id`, `citizen_account_id`), sin FK, JOIN ni `@ManyToOne`.
- La entidad JPA declara su esquema: `@Table(name = "parties", schema = "partidos")`.

## 2. Migraciones Flyway
- Archivo `src/main/resources/db/migration/V<n>__<modulo>_<descripcion>.sql`, por ejemplo `V3__elections_crear_tablas.sql`.
- Cada servicio numera desde V1 en su propia carpeta. El monolito continúa después de V8. Si una base local ya aplicó un número mayor, se recrea con `docker compose down -v`.
- Una migración aplicada **nunca se edita**: se agrega otra.
- Al extraer un módulo, el monolito retira su esquema con una migración nueva, en el mismo bloque: ninguna tabla queda con dos dueños y las papeletas dejan de estar en la base de las cuentas.
- Comentarios en español al inicio de la migración: qué crea y qué regla del enunciado protege cada restricción.
- Datos de demostración solo en `db/demo` (perfil `demo`), como migración repetible `R__demo_<tema>.sql` que termina sin hacer nada si sus datos ya existen; ids resueltos por código y conteos calculados con `INSERT … SELECT`.
- Flyway no emite eventos: la semilla de cada servicio incluye sus copias locales. Los ids que cruzan servicios (cuenta, elección, mesa) son los únicos fijos, iguales en todas las semillas.
- `ddl-auto=validate`: la entidad debe coincidir con la tabla (tipos, nulos, longitudes).

## 3. Convenciones de tablas
| Tema | Regla |
|---|---|
| Nombres | tablas en plural y `snake_case` en inglés (`voting_tables`); columnas `snake_case` |
| Id | `id BIGINT GENERATED ALWAYS AS IDENTITY`; excepciones: `cast_ballots.id UUID` (v4, generado en la app) y `participations` con PK compuesta |
| Tiempo | `TIMESTAMPTZ`; en Java `Instant`. Nunca en tablas del voto |
| Estados | `VARCHAR(20)` + `CHECK` con los valores del `enum` |
| Texto | `VARCHAR(n)` con el máximo que valida el Request |
| Restricciones | siempre con nombre: `pk_<tabla>`, `fk_<tabla>_<col>` (solo dentro del esquema), `uk_<tabla>_<cols>`, `ck_<tabla>_<regla>`, `ix_<tabla>_<cols>` |
| Unicidad condicional | índice único parcial (`... WHERE status <> 'RECHAZADO'`) y normalizado (`lower(btrim(name))`) |

```sql
-- Partidos: el nombre y las siglas no se repiten entre solicitudes activas de la misma elección.
CREATE TABLE partidos.parties (
    id                         BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id                BIGINT       NOT NULL,
    name                       VARCHAR(120) NOT NULL,
    status                     VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_parties PRIMARY KEY (id),
    CONSTRAINT ck_parties_status CHECK (status IN ('PENDIENTE', 'OBSERVADO', 'APROBADO', 'RECHAZADO'))
);
CREATE UNIQUE INDEX uk_parties_name ON partidos.parties (election_id, lower(btrim(name)))
    WHERE status <> 'RECHAZADO';
```

## 4. Traducir una violación de restricción
El adaptador captura `DataIntegrityViolationException`, mira el nombre de la restricción y lanza la excepción del negocio:
```java
} catch (DataIntegrityViolationException violation) {
    if (ConstraintNames.matches(violation, "uk_parties_name")) {
        throw new PartyNameAlreadyTakenException(party.getName());
    }
    throw violation;                                   // el handler la convierte en 409 genérico
}
```
Usa `saveAndFlush` cuando la violación debe salir dentro del adaptador. `ConstraintNames` vive en `shared/persistence`.

## 5. Entidad JPA
```java
@Entity
@Table(name = "parties", schema = "partidos")
@Getter
class PartyJpaEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Referencia por identidad: la elección es de otro módulo.
    @Column(name = "election_id", nullable = false)
    private Long electionId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewStatus status;

    protected PartyJpaEntity() { }

    PartyJpaEntity(Long id, Long electionId, ReviewStatus status) { ... }
}
```
Package-private, sin setters, sin lógica. El dominio nunca la ve: pasa por el `PersistenceMapper`.

## 6. Lecturas con `JdbcClient`
```java
// Adaptador de lectura con SQL propio: JdbcClient y parámetros con nombre (nunca texto concatenado).
return jdbc.sql("""
        SELECT id, name, acronym
        FROM partidos.parties
        WHERE election_id = :electionId AND status = 'APROBADO'
        ORDER BY name, id
        """)
    .param("electionId", electionId)
    .query(ApprovedParty.class)
    .list();
```
Paginación: `LIMIT :size OFFSET :offset` con `size` ≤ 100 y orden de una lista permitida, desempate por `id`.

## 7. Concurrencia
Las reglas de la regla 12 de `AGENTS.md` no se cambian sin ADR: mesas bloqueadas en orden de id para el cupo (el
mismo orden siempre evita interbloqueos), PK compuesta para la participación, `FOR SHARE` / `FOR UPDATE` sobre la fila
de la elección, que en votación es su copia local. Nada de "consultar y luego guardar"
sin restricción que lo respalde, ni `synchronized`.
