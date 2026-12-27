-- Votación: copias de la elección, la papeleta y los empadronados; participación (quién votó), papeleta emitida (qué
-- votó) y resultados. Participación y papeleta no tienen columna en común, ni hora, ni id secuencial, para que nada
-- permita relacionar a un ciudadano con sus selecciones.

-- Copia de la elección. Votar la bloquea compartida y el cierre, exclusiva.
CREATE TABLE voting.election_copies (
    election_id BIGINT       NOT NULL,
    code        VARCHAR(20)  NOT NULL,
    name        VARCHAR(120) NOT NULL,
    closes_at   TIMESTAMPTZ  NOT NULL,
    status      VARCHAR(20)  NOT NULL,
    CONSTRAINT pk_election_copies PRIMARY KEY (election_id),
    CONSTRAINT uk_election_copies_code UNIQUE (code),
    CONSTRAINT ck_election_copies_status CHECK (status IN ('PROGRAMADA', 'ABIERTA', 'CERRADA'))
);

-- Papeleta congelada al programar; ALCALDIA lleva municipio y PRESIDENCIA no.
CREATE TABLE voting.ballot_options (
    id                BIGINT GENERATED ALWAYS AS IDENTITY,
    election_id       BIGINT       NOT NULL,
    candidacy_id      BIGINT       NOT NULL,
    position          VARCHAR(20)  NOT NULL,
    municipality_code CHAR(4),
    candidate_names   TEXT         NOT NULL,
    party_name        VARCHAR(100) NOT NULL,
    party_acronym     VARCHAR(10)  NOT NULL,
    CONSTRAINT pk_ballot_options PRIMARY KEY (id),
    CONSTRAINT uk_ballot_options_candidacy UNIQUE (election_id, candidacy_id),
    CONSTRAINT ck_ballot_options_position CHECK (position IN ('PRESIDENCIA', 'ALCALDIA')),
    CONSTRAINT ck_ballot_options_municipality CHECK ((position = 'ALCALDIA') = (municipality_code IS NOT NULL))
);

-- Copia de los empadronados con lo mínimo para votar, sin CUI. La llave primaria descarta una copia repetida.
CREATE TABLE voting.enrolled_voters (
    election_id        BIGINT  NOT NULL,
    citizen_account_id BIGINT  NOT NULL,
    table_id           BIGINT  NOT NULL,
    municipality_code  CHAR(4) NOT NULL,
    CONSTRAINT pk_enrolled_voters PRIMARY KEY (election_id, citizen_account_id)
);

CREATE INDEX ix_enrolled_voters_municipality ON voting.enrolled_voters (election_id, municipality_code);

-- La PK compuesta es la papeleta única: la segunda solicitud simultánea espera y falla al confirmarse la primera.
CREATE TABLE voting.participations (
    election_id        BIGINT NOT NULL,
    citizen_account_id BIGINT NOT NULL,
    table_id           BIGINT NOT NULL,
    CONSTRAINT pk_participations PRIMARY KEY (election_id, citizen_account_id)
);

-- Id UUID v4 generado en la aplicación: aleatorio, sin orden ni hora.
CREATE TABLE voting.cast_ballots (
    id                UUID    NOT NULL,
    election_id       BIGINT  NOT NULL,
    municipality_code CHAR(4) NOT NULL,
    CONSTRAINT pk_cast_ballots PRIMARY KEY (id)
);

CREATE INDEX ix_cast_ballots_election ON voting.cast_ballots (election_id, municipality_code);

-- Una selección por cargo; option_id nulo es el voto en blanco.
CREATE TABLE voting.ballot_selections (
    ballot_id UUID        NOT NULL,
    position  VARCHAR(20) NOT NULL,
    option_id BIGINT,
    CONSTRAINT pk_ballot_selections PRIMARY KEY (ballot_id, position),
    CONSTRAINT fk_ballot_selections_ballot FOREIGN KEY (ballot_id) REFERENCES voting.cast_ballots (id),
    CONSTRAINT fk_ballot_selections_option FOREIGN KEY (option_id) REFERENCES voting.ballot_options (id),
    CONSTRAINT ck_ballot_selections_position CHECK (position IN ('PRESIDENCIA', 'ALCALDIA'))
);

-- Escrutinio al cerrar, una fila por municipio, cargo y opción. Guarda también las opciones sin votos y el voto en
-- blanco (candidacy_id nulo) para que los ceros se vean. Preliminares y definitivos leen las mismas filas.
CREATE TABLE voting.tally_rows (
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

-- Sin fila, los resultados siguen SIN_PUBLICAR.
CREATE TABLE voting.results_publications (
    election_id BIGINT      NOT NULL,
    status      VARCHAR(20) NOT NULL,
    CONSTRAINT pk_results_publications PRIMARY KEY (election_id),
    CONSTRAINT ck_results_publications_status CHECK (status IN ('PRELIMINAR', 'DEFINITIVO'))
);
