-- Padrón (módulo padron): elecciones programadas, empadronamientos y ejecuciones de la SAGA que los registra.
-- Protege: cada ciudadano se empadrona una sola vez por elección y nunca tiene dos solicitudes vivas a la vez.

-- Copia de la elección, alimentada por EleccionProgramada.
CREATE TABLE padron.election_copies (
    election_id         BIGINT      NOT NULL,
    code                VARCHAR(20) NOT NULL,
    enrollment_deadline TIMESTAMPTZ NOT NULL,
    starts_at           TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_election_copies PRIMARY KEY (election_id),
    CONSTRAINT uk_election_copies_code UNIQUE (code)
);

-- Guarda la mesa con los datos de su centro, congelados al programar: mostrarlos no depende de electoral-api.
CREATE TABLE padron.enrollments (
    id                 BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id        BIGINT       NOT NULL,
    citizen_account_id BIGINT       NOT NULL,
    citizen_cui        CHAR(13)     NOT NULL,
    enabled_verified   BOOLEAN      NOT NULL,
    table_id           BIGINT       NOT NULL,
    table_code         VARCHAR(20)  NOT NULL,
    center_code        VARCHAR(20)  NOT NULL,
    center_name        VARCHAR(120) NOT NULL,
    center_address     VARCHAR(200) NOT NULL,
    department_code    CHAR(2)      NOT NULL,
    municipality_code  CHAR(4)      NOT NULL,
    enrolled_at        TIMESTAMPTZ  NOT NULL,
    CONSTRAINT pk_enrollments PRIMARY KEY (id),
    CONSTRAINT uk_enrollments_citizen UNIQUE (election_id, citizen_account_id)
);

CREATE INDEX ix_enrollments_place ON padron.enrollments (election_id, municipality_code, center_code, table_code);

CREATE TABLE padron.enrollment_sagas (
    id                 UUID        NOT NULL,
    election_id        BIGINT      NOT NULL,
    citizen_account_id BIGINT      NOT NULL,
    status             VARCHAR(20) NOT NULL,
    failure_reason     VARCHAR(255),
    started_at         TIMESTAMPTZ NOT NULL,
    expires_at         TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_enrollment_sagas PRIMARY KEY (id),
    CONSTRAINT ck_enrollment_sagas_status
        CHECK (status IN ('INICIADA', 'COMPLETADA', 'FALLIDA', 'COMPENSANDO', 'COMPENSADA'))
);

-- Tras FALLIDA o COMPENSADA se puede volver a intentar; en los demás estados, no.
CREATE UNIQUE INDEX uk_enrollment_sagas_live ON padron.enrollment_sagas (election_id, citizen_account_id)
    WHERE status IN ('INICIADA', 'COMPENSANDO', 'COMPLETADA');

-- La tarea de recuperación solo busca las que no han terminado: el índice no crece con el historial.
CREATE INDEX ix_enrollment_sagas_unfinished ON padron.enrollment_sagas (started_at)
    WHERE status IN ('INICIADA', 'COMPENSANDO');

CREATE INDEX ix_enrollment_sagas_election ON padron.enrollment_sagas (election_id, started_at);

CREATE TABLE padron.enrollment_saga_steps (
    saga_id     UUID        NOT NULL,
    position    INTEGER     NOT NULL,
    name        VARCHAR(30) NOT NULL,
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_enrollment_saga_steps PRIMARY KEY (saga_id, position),
    CONSTRAINT fk_enrollment_saga_steps_saga FOREIGN KEY (saga_id) REFERENCES padron.enrollment_sagas (id)
);
