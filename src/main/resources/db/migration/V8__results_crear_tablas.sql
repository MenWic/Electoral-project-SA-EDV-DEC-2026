-- Resultados (módulo results): escrutinio consolidado al cerrar, una fila por municipio, cargo y opción.
-- Guarda también las opciones sin votos y el voto en blanco (candidacy_id nulo) para que los ceros se vean.
-- Preliminares y definitivos leen las mismas filas: siempre el mismo conteo.

CREATE TABLE results.tally_rows (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id       BIGINT       NOT NULL,
    municipality_code CHAR(4)      NOT NULL,
    position          VARCHAR(20)  NOT NULL,
    candidacy_id      BIGINT,
    candidate_names   TEXT,
    party_name        VARCHAR(100),
    party_acronym     VARCHAR(10),
    votes             BIGINT       NOT NULL,
    CONSTRAINT pk_tally_rows PRIMARY KEY (id),
    CONSTRAINT uk_tally_rows_scope UNIQUE NULLS NOT DISTINCT (election_id, municipality_code, position, candidacy_id),
    CONSTRAINT ck_tally_rows_position CHECK (position IN ('PRESIDENCIA', 'ALCALDIA')),
    CONSTRAINT ck_tally_rows_votes CHECK (votes >= 0)
);
