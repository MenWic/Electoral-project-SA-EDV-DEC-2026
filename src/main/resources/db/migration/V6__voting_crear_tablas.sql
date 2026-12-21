-- Votación (módulo voting): copia congelada de la papeleta, participación (quién votó) y papeleta
-- emitida (qué votó). Participación y papeleta no tienen columna en común, ni hora, ni id secuencial,
-- para que nada permita relacionar a un ciudadano con sus selecciones.

-- Opciones aprobadas al programar; ALCALDIA lleva municipio y PRESIDENCIA no.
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

-- Marca por elección: las papeletas ya se reescribieron en orden aleatorio tras el cierre.
CREATE TABLE voting.shuffled_elections (
    election_id BIGINT NOT NULL,
    CONSTRAINT pk_shuffled_elections PRIMARY KEY (election_id)
);
