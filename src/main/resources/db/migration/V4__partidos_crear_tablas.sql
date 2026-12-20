-- Los bytes permanecen en S3. La tabla limita tamaño y tipo según el uso del objeto.
CREATE TABLE partidos.stored_files (
    id BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_stored_files PRIMARY KEY,
    object_key VARCHAR(160) NOT NULL CONSTRAINT uk_stored_files_key UNIQUE,
    kind VARCHAR(20) NOT NULL,
    content_type VARCHAR(64) NOT NULL,
    size_bytes BIGINT NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_stored_files_type_size CHECK (
        (kind IN ('PHOTO','LOGO') AND content_type IN ('image/jpeg','image/png') AND size_bytes BETWEEN 1 AND 2097152)
        OR (kind = 'LEGAL_DOCUMENT' AND content_type = 'application/pdf' AND size_bytes BETWEEN 1 AND 5242880))
);

-- El rechazo libera las tres reservas de la elección.
CREATE TABLE partidos.parties (
    id BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_parties PRIMARY KEY,
    election_id BIGINT NOT NULL,
    name VARCHAR(100) NOT NULL,
    acronym VARCHAR(10) NOT NULL,
    phone VARCHAR(8) NOT NULL,
    representative_account_id BIGINT NOT NULL,
    representative_cui VARCHAR(13) NOT NULL,
    logo_file_id BIGINT NOT NULL CONSTRAINT fk_parties_logo REFERENCES partidos.stored_files,
    legal_document_file_id BIGINT NOT NULL CONSTRAINT fk_parties_document REFERENCES partidos.stored_files,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT ck_parties_phone CHECK (phone ~ '^[0-9]{8}$'),
    CONSTRAINT ck_parties_status CHECK (status IN ('PENDIENTE','OBSERVADO','APROBADO','RECHAZADO')),
    CONSTRAINT uk_parties_id_election UNIQUE (id,election_id)
);
CREATE UNIQUE INDEX uk_parties_name ON partidos.parties (election_id,lower(btrim(name))) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uk_parties_acronym ON partidos.parties (election_id,lower(btrim(acronym))) WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uk_parties_representative ON partidos.parties (election_id,representative_account_id)
    WHERE status <> 'RECHAZADO';

-- La FK compuesta impide postular en otra elección. Cada cargo reserva su propio ámbito.
CREATE TABLE partidos.candidacies (
    id BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_candidacies PRIMARY KEY,
    party_id BIGINT NOT NULL,
    election_id BIGINT NOT NULL,
    position VARCHAR(20) NOT NULL,
    municipality_code CHAR(4),
    candidate_cui VARCHAR(13) NOT NULL,
    candidate_names TEXT NOT NULL,
    birth_date DATE NOT NULL,
    photo_file_id BIGINT NOT NULL CONSTRAINT fk_candidacies_photo REFERENCES partidos.stored_files,
    legal_document_file_id BIGINT NOT NULL CONSTRAINT fk_candidacies_document REFERENCES partidos.stored_files,
    status VARCHAR(20) NOT NULL,
    CONSTRAINT fk_candidacies_party FOREIGN KEY (party_id,election_id) REFERENCES partidos.parties(id,election_id),
    CONSTRAINT ck_candidacies_status CHECK (status IN ('PENDIENTE','OBSERVADO','APROBADO','RECHAZADO')),
    CONSTRAINT ck_candidacies_position CHECK (position IN ('PRESIDENCIA','ALCALDIA')),
    CONSTRAINT ck_candidacies_municipality CHECK ((position = 'ALCALDIA') = (municipality_code IS NOT NULL))
);
CREATE UNIQUE INDEX uk_candidacies_citizen ON partidos.candidacies (election_id,candidate_cui)
    WHERE status <> 'RECHAZADO';
CREATE UNIQUE INDEX uk_candidacies_presidential ON partidos.candidacies (election_id,party_id)
    WHERE status <> 'RECHAZADO' AND position = 'PRESIDENCIA';
CREATE UNIQUE INDEX uk_candidacies_mayor ON partidos.candidacies (election_id,party_id,municipality_code)
    WHERE status <> 'RECHAZADO' AND position = 'ALCALDIA';

-- Los movimientos se consultan por tipo e id de solicitud, incluso si coinciden los ids de las dos tablas.
CREATE TABLE partidos.review_records (
    id BIGINT GENERATED ALWAYS AS IDENTITY CONSTRAINT pk_review_records PRIMARY KEY,
    request_type VARCHAR(20) NOT NULL CONSTRAINT ck_review_records_type CHECK (request_type IN ('PARTY','CANDIDACY')),
    request_id BIGINT NOT NULL,
    from_status VARCHAR(20),
    to_status VARCHAR(20) NOT NULL,
    reason TEXT,
    performed_by BIGINT NOT NULL,
    performed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_review_records_reason CHECK (to_status NOT IN ('OBSERVADO','RECHAZADO')
        OR (reason IS NOT NULL AND btrim(reason) <> ''))
);
CREATE INDEX ix_review_records_request ON partidos.review_records (request_type,request_id,id);
