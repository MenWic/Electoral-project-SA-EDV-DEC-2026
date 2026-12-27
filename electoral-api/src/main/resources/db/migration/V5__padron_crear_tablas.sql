-- Padrón (módulo padron): copia congelada de las mesas al programar y empadronamientos.
-- Protege: cada mesa se copia una sola vez, la ocupación nunca excede la capacidad
-- y cada ciudadano se empadrona una sola vez por elección.

CREATE TABLE padron.table_seats (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id       BIGINT       NOT NULL,
    table_id          BIGINT       NOT NULL,
    table_code        VARCHAR(20)  NOT NULL,
    center_id         BIGINT       NOT NULL,
    center_code       VARCHAR(20)  NOT NULL,
    center_name       VARCHAR(120) NOT NULL,
    center_address    VARCHAR(200) NOT NULL,
    department_code   CHAR(2)      NOT NULL,
    municipality_code CHAR(4)      NOT NULL,
    capacity          INTEGER      NOT NULL,
    occupied          INTEGER      NOT NULL DEFAULT 0,
    CONSTRAINT pk_table_seats PRIMARY KEY (id),
    CONSTRAINT uk_table_seats_table UNIQUE (election_id, table_id),
    CONSTRAINT ck_table_seats_capacity CHECK (capacity > 0 AND occupied >= 0 AND occupied <= capacity)
);

-- Búsqueda de mesas con lugar en el municipio de residencia.
CREATE INDEX ix_table_seats_municipality ON padron.table_seats (election_id, municipality_code);

CREATE TABLE padron.enrollments (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id        BIGINT      NOT NULL,
    citizen_account_id BIGINT      NOT NULL,
    citizen_cui        CHAR(13)    NOT NULL,
    municipality_code  CHAR(4)     NOT NULL,
    enabled_verified   BOOLEAN     NOT NULL,
    table_seat_id      BIGINT      NOT NULL,
    enrolled_at        TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_enrollments PRIMARY KEY (id),
    CONSTRAINT uk_enrollments_citizen UNIQUE (election_id, citizen_account_id),
    CONSTRAINT fk_enrollments_table_seat FOREIGN KEY (table_seat_id) REFERENCES padron.table_seats (id)
);

CREATE INDEX ix_enrollments_table_seat ON padron.enrollments (table_seat_id);
