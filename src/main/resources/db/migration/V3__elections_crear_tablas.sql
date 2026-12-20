-- Elecciones, centros y mesas (módulo elections).
-- Protege: código único, calendario ordenado, una sola elección no PUBLICADA a la vez,
-- código de centro único por elección, código de mesa único por centro y capacidad positiva.

CREATE TABLE elections.elections (
    id                       BIGINT GENERATED ALWAYS AS IDENTITY,
    code                     VARCHAR(20)  NOT NULL,
    name                     VARCHAR(120) NOT NULL,
    status                   VARCHAR(20)  NOT NULL,
    party_deadline           TIMESTAMPTZ  NOT NULL,
    candidacy_deadline       TIMESTAMPTZ  NOT NULL,
    enrollment_deadline      TIMESTAMPTZ  NOT NULL,
    starts_at                TIMESTAMPTZ  NOT NULL,
    closes_at                TIMESTAMPTZ  NOT NULL,
    preliminary_published_at TIMESTAMPTZ,
    CONSTRAINT pk_elections PRIMARY KEY (id),
    CONSTRAINT uk_elections_code UNIQUE (code),
    CONSTRAINT ck_elections_status
        CHECK (status IN ('CONFIGURACION', 'PROGRAMADA', 'ABIERTA', 'CERRADA', 'PUBLICADA')),
    -- Orden de plazos del enunciado: partidos < candidaturas < empadronamiento <= inicio < cierre.
    CONSTRAINT ck_elections_calendar_order
        CHECK (party_deadline < candidacy_deadline
           AND candidacy_deadline < enrollment_deadline
           AND enrollment_deadline <= starts_at
           AND starts_at < closes_at)
);

-- Solo puede existir una elección que no esté PUBLICADA.
CREATE UNIQUE INDEX uk_elections_single_live ON elections.elections ((true)) WHERE status <> 'PUBLICADA';

CREATE TABLE elections.voting_centers (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id       BIGINT       NOT NULL,
    code              VARCHAR(20)  NOT NULL,
    name              VARCHAR(120) NOT NULL,
    address           VARCHAR(200) NOT NULL,
    department_code   CHAR(2)      NOT NULL,
    municipality_code CHAR(4)      NOT NULL,
    CONSTRAINT pk_voting_centers PRIMARY KEY (id),
    CONSTRAINT fk_voting_centers_election FOREIGN KEY (election_id) REFERENCES elections.elections (id),
    CONSTRAINT uk_voting_centers_code UNIQUE (election_id, code),
    -- En RENAP los dos primeros dígitos del municipio son su departamento.
    CONSTRAINT ck_voting_centers_territory CHECK (left(municipality_code, 2) = department_code)
);

CREATE INDEX ix_voting_centers_municipality ON elections.voting_centers (election_id, municipality_code);

CREATE TABLE elections.voting_tables (
    id        BIGINT GENERATED ALWAYS AS IDENTITY,
    center_id BIGINT      NOT NULL,
    code      VARCHAR(20) NOT NULL,
    capacity  INTEGER     NOT NULL,
    CONSTRAINT pk_voting_tables PRIMARY KEY (id),
    CONSTRAINT fk_voting_tables_center FOREIGN KEY (center_id)
        REFERENCES elections.voting_centers (id) ON DELETE CASCADE,
    CONSTRAINT uk_voting_tables_code UNIQUE (center_id, code),
    CONSTRAINT ck_voting_tables_capacity CHECK (capacity > 0)
);
