-- El padrón pertenece a enrollment-service y vive en su propia base. Aquí quedan la ocupación de las mesas (elections) y
-- una copia de los empadronados con lo mínimo para votar, sin CUI (voting).

-- El CUI no viaja en eventos, así que el padrón de una elección en curso no se puede pasar a la otra base.
DO $$
BEGIN
    IF EXISTS (SELECT FROM padron.enrollments e JOIN elections.elections n ON n.id = e.election_id
               WHERE n.status <> 'PUBLICADA') THEN
        RAISE EXCEPTION 'Hay empadronados en una elección sin publicar: termínela antes de actualizar.';
    END IF;
END $$;

UPDATE elections.voting_tables t SET occupied = s.occupied
FROM padron.table_seats s WHERE s.table_id = t.id;

-- La llave primaria hace que un evento repetido no copie dos veces al mismo ciudadano.
CREATE TABLE voting.enrolled_voters (
    election_id        BIGINT  NOT NULL,
    citizen_account_id BIGINT  NOT NULL,
    table_id           BIGINT  NOT NULL,
    municipality_code  CHAR(4) NOT NULL,
    CONSTRAINT pk_enrolled_voters PRIMARY KEY (election_id, citizen_account_id)
);

CREATE INDEX ix_enrolled_voters_municipality ON voting.enrolled_voters (election_id, municipality_code);

INSERT INTO voting.enrolled_voters (election_id, citizen_account_id, table_id, municipality_code)
SELECT e.election_id, e.citizen_account_id, s.table_id, e.municipality_code
FROM padron.enrollments e JOIN padron.table_seats s ON s.id = e.table_seat_id;

-- Eventos ya aplicados: la llave primaria impide que uno repetido tenga un segundo efecto.
CREATE TABLE messaging.processed_events (
    event_id     UUID        NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_processed_events PRIMARY KEY (event_id)
);

-- enrollment-service arranca vacío: recibe las elecciones que ya estaban programadas, como al programar una.
INSERT INTO messaging.outbox_events (event_id, type, envelope, created_at)
SELECT event_id, 'EleccionProgramada',
       json_build_object('eventId', event_id, 'type', 'EleccionProgramada', 'version', 1, 'occurredAt', now(),
           'data', json_build_object('electionId', id, 'code', code, 'enrollmentDeadline', enrollment_deadline,
               'startsAt', starts_at)),
       now()
FROM (SELECT gen_random_uuid() AS event_id, id, code, enrollment_deadline, starts_at
      FROM elections.elections WHERE status <> 'CONFIGURACION') AS programmed;

DROP SCHEMA padron CASCADE;
