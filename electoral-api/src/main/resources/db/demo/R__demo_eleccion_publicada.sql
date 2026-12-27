-- Elección GT-2026-DEMO ya publicada con los datos ficticios mínimos del enunciado:
-- 3 partidos aprobados, 2 departamentos, 3 municipios, 6 centros, 12 mesas, 50 ciudadanos registrados
-- y empadronados, 30 papeletas aceptadas y solicitudes pendientes, observadas y rechazadas.
-- Representantes y candidatos usan CUI reales de RENAP; los 50 ciudadanos usan CUI ficticios
-- (prefijo 88 y el municipio al final) porque RENAP no tiene tantos adultos por municipio.
-- Todas las cuentas de ciudadanos entran con la contraseña de demostración Demo-2026
-- Historial de revisión según el estado final: registro, observación y reenvío cuando hubo motivo, y decisión
CREATE OR REPLACE FUNCTION pg_temp.demo_history(final_status varchar, review_reason text, representative bigint,
        reviewer bigint, registered timestamptz)
RETURNS TABLE (from_status varchar, to_status varchar, reason text, performed_by bigint, performed_at timestamptz)
LANGUAGE sql AS $f$
    SELECT steps.from_status, steps.to_status, steps.reason, steps.performed_by, steps.performed_at FROM (VALUES
        (NULL::varchar, 'PENDIENTE'::varchar, NULL::text, representative, registered, true),
        ('PENDIENTE', 'OBSERVADO', review_reason, reviewer, registered + interval '2 days',
            final_status = 'OBSERVADO' OR (final_status = 'APROBADO' AND review_reason IS NOT NULL)),
        ('OBSERVADO', 'PENDIENTE', NULL, representative, registered + interval '4 days',
            final_status = 'APROBADO' AND review_reason IS NOT NULL),
        ('PENDIENTE', 'APROBADO', NULL, reviewer, registered + interval '6 days', final_status = 'APROBADO'),
        ('PENDIENTE', 'RECHAZADO', review_reason, reviewer, registered + interval '2 days', final_status = 'RECHAZADO')
    ) AS steps(from_status, to_status, reason, performed_by, performed_at, applies)
    WHERE applies
    ORDER BY performed_at
$f$;

DO $$
DECLARE
    demo_id bigint;
    reviewer_id bigint;
    account_id bigint;
    seat_id bigint;
    item record;
    image_id bigint;
    document_id bigint;
    request_id bigint;
    paper_id uuid;
    demo_password constant varchar := '$2a$10$KxImHbGJtcYXO6JVQEhfW.VTYJ1RSWhIgw5YMHOh8hBQ2osHaI/r.';
BEGIN
    IF EXISTS (SELECT FROM elections.elections WHERE code = 'GT-2026-DEMO') THEN
        RETURN;
    END IF;

    INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
        enrollment_deadline, starts_at, closes_at, preliminary_published_at)
    VALUES ('GT-2026-DEMO', 'Elección de demostración', 'PUBLICADA', '2026-04-01 18:00-06',
        '2026-05-01 18:00-06', '2026-06-01 18:00-06', '2026-06-07 07:00-06',
        '2026-06-07 18:00-06', '2026-06-07 19:00-06')
    RETURNING id INTO demo_id;

    -- 2 centros por municipio y 2 mesas de 10 lugares por centro
    INSERT INTO elections.voting_centers (election_id, code, name, address, department_code, municipality_code)
    VALUES (demo_id, 'C-0101-01', 'Escuela Central', 'Zona 1, Guatemala', '01', '0101'),
           (demo_id, 'C-0101-02', 'Instituto Nacional', 'Zona 5, Guatemala', '01', '0101'),
           (demo_id, 'C-0102-01', 'Escuela del Valle', 'Zona 2, Santa Catarina Pinula', '01', '0102'),
           (demo_id, 'C-0102-02', 'Colegio Pinula', 'Zona 1, Santa Catarina Pinula', '01', '0102'),
           (demo_id, 'C-0901-01', 'Escuela de Occidente', 'Zona 1, Quetzaltenango', '09', '0901'),
           (demo_id, 'C-0901-02', 'Instituto Xelajú', 'Zona 3, Quetzaltenango', '09', '0901');
    INSERT INTO elections.voting_tables (center_id, code, capacity)
    SELECT c.id, 'M-' || n, 10
    FROM elections.voting_centers c CROSS JOIN generate_series(1, 2) AS n
    WHERE c.election_id = demo_id;

    -- Cuenta de personal solo para firmar el historial de la semilla; su clave es aleatoria y nadie la conoce
    INSERT INTO identity.accounts (role, username, password_hash, created_at)
    VALUES ('REVIEWER', 'revisor-semilla', '$2a$10$o30hqDudYhpuSgHFJLCTVuTLmpzCsR5uslCUb1SFABbiVWPcqZ3d2', '2026-03-01 08:00-06')
    ON CONFLICT ON CONSTRAINT uk_accounts_username DO NOTHING;
    SELECT id INTO reviewer_id FROM identity.accounts WHERE username = 'revisor-semilla';

    -- Partidos: 3 aprobados (uno tras una observación) y uno pendiente, uno observado y uno rechazado.
    -- Las claves de archivo son ilustrativas y no requieren objetos en SeaweedFS
    FOR item IN
        SELECT * FROM (VALUES
            ('SOL', 'Sol del Valle', '55550101', '3038849200105', 'APROBADO', NULL),
            ('LUNA', 'Luna de Occidente', '55550102', '3692860110105', 'APROBADO', NULL),
            ('RIO', 'Río Grande', '55550103', '3192734120109', 'APROBADO', 'Falta la firma del acta constitutiva'),
            ('MONTE', 'Monte Verde', '55550104', '3846745030109', 'PENDIENTE', NULL),
            ('AURORA', 'Aurora Ciudadana', '55550105', '0010043860905', 'OBSERVADO', 'El logotipo no es legible'),
            ('BRISA', 'Brisa Nacional', '55550106', '2654136900905', 'RECHAZADO', 'Las siglas imitan a otro partido')
        ) AS parties(acronym, name, phone, cui, status, reason)
    LOOP
        INSERT INTO identity.accounts (role, cui, email, password_hash, created_at)
        VALUES ('CITIZEN', item.cui, lower(item.acronym) || '@representante.test', demo_password, '2026-03-01 09:00-06')
        RETURNING id INTO account_id;
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '.png', 'LOGO', 'image/png', 1024, '2026-03-01 10:00-06')
        RETURNING id INTO image_id;
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '.pdf', 'LEGAL_DOCUMENT', 'application/pdf', 2048, '2026-03-01 10:00-06')
        RETURNING id INTO document_id;
        INSERT INTO partidos.parties (election_id, name, acronym, phone, representative_account_id,
            representative_cui, logo_file_id, legal_document_file_id, status)
        VALUES (demo_id, item.name, item.acronym, item.phone, account_id, item.cui, image_id, document_id, item.status)
        RETURNING id INTO request_id;
        INSERT INTO partidos.review_records (request_type, request_id, from_status, to_status, reason, performed_by, performed_at)
        SELECT 'PARTY', request_id, h.from_status, h.to_status, h.reason, h.performed_by, h.performed_at
        FROM pg_temp.demo_history(item.status, item.reason, account_id, reviewer_id, '2026-03-01 10:00-06') AS h;
    END LOOP;

    -- Candidaturas: presidencia y alcaldía de cada municipio con centros. Nombres y fechas ficticios
    FOR item IN
        SELECT * FROM (VALUES
            ('SOL', 'PRESIDENCIA', NULL, '3231205350110', 'Eva Pérez', DATE '1968-01-21', 'APROBADO', NULL),
            ('LUNA', 'PRESIDENCIA', NULL, '3885216260110', 'Daniel López', DATE '1981-05-04', 'APROBADO', NULL),
            ('RIO', 'PRESIDENCIA', NULL, '3308147810112', 'Marta Gómez', DATE '1994-03-09', 'APROBADO', NULL),
            ('SOL', 'ALCALDIA', '0101', '4077572410115', 'Ana Méndez', DATE '1995-02-14', 'APROBADO', NULL),
            ('SOL', 'ALCALDIA', '0102', '3423561500115', 'Luis Cruz', DATE '1981-07-30', 'APROBADO', NULL),
            ('SOL', 'ALCALDIA', '0901', '3962158720112', 'Sara Soto', DATE '1955-01-13', 'APROBADO', NULL),
            ('LUNA', 'ALCALDIA', '0101', '3500503960117', 'Pablo Reyes', DATE '1955-06-02', 'OBSERVADO',
                'La fotografía no corresponde al formato pedido'),
            ('LUNA', 'ALCALDIA', '0102', '4116043640116', 'Elena Ruiz', DATE '1955-09-18', 'APROBADO', NULL),
            ('LUNA', 'ALCALDIA', '0901', '3462032730116', 'Isaac Díaz', DATE '1994-11-23', 'APROBADO', NULL),
            ('RIO', 'ALCALDIA', '0101', '0010021930902', 'Rosa Pineda', DATE '1994-04-27', 'RECHAZADO',
                'El documento legal está incompleto'),
            ('RIO', 'ALCALDIA', '0102', '2538723210902', 'Jorge Lima', DATE '1994-08-05', 'PENDIENTE', NULL),
            ('RIO', 'ALCALDIA', '0901', '4154514870117', 'Carmen Vega', DATE '1968-10-10', 'APROBADO', NULL)
        ) AS candidates(acronym, office, municipality, cui, name, born, status, reason)
    LOOP
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '-' || coalesce(item.municipality, 'gt') || '.png',
            'PHOTO', 'image/png', 1024, '2026-04-15 12:00-06')
        RETURNING id INTO image_id;
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '-' || coalesce(item.municipality, 'gt') || '.pdf',
            'LEGAL_DOCUMENT', 'application/pdf', 2048, '2026-04-15 12:00-06')
        RETURNING id INTO document_id;
        INSERT INTO partidos.candidacies (party_id, election_id, position, municipality_code, candidate_cui,
            candidate_names, birth_date, photo_file_id, legal_document_file_id, status)
        SELECT id, demo_id, item.office, item.municipality, item.cui, item.name, item.born,
            image_id, document_id, item.status
        FROM partidos.parties WHERE election_id = demo_id AND acronym = item.acronym
        RETURNING id, (SELECT representative_account_id FROM partidos.parties WHERE id = party_id)
        INTO request_id, account_id;
        INSERT INTO partidos.review_records (request_type, request_id, from_status, to_status, reason, performed_by, performed_at)
        SELECT 'CANDIDACY', request_id, h.from_status, h.to_status, h.reason, h.performed_by, h.performed_at
        FROM pg_temp.demo_history(item.status, item.reason, account_id, reviewer_id, '2026-04-15 12:00-06') AS h;
    END LOOP;

    -- Copia congelada de las mesas, como la deja PadronListener al programar
    INSERT INTO padron.table_seats (election_id, table_id, table_code, center_id, center_code, center_name,
        center_address, department_code, municipality_code, capacity)
    SELECT demo_id, t.id, t.code, c.id, c.code, c.name, c.address, c.department_code, c.municipality_code, t.capacity
    FROM elections.voting_centers c JOIN elections.voting_tables t ON t.center_id = c.id
    WHERE c.election_id = demo_id;

    -- 50 ciudadanos: 20 en Guatemala, 15 en Santa Catarina Pinula y 15 en Quetzaltenango.
    -- Cada uno ocupa la mesa con más lugares libres de su municipio, el mismo criterio de EnrollCitizenUseCase
    FOR item IN
        SELECT n, CASE WHEN n <= 20 THEN '0101' WHEN n <= 35 THEN '0102' ELSE '0901' END AS municipality
        FROM generate_series(1, 50) AS n
    LOOP
        INSERT INTO identity.accounts (role, cui, email, password_hash, created_at)
        VALUES ('CITIZEN', '88' || lpad(item.n::text, 7, '0') || item.municipality,
            'ciudadano' || lpad(item.n::text, 2, '0') || '@correo.test', demo_password, '2026-05-10 08:00-06')
        RETURNING id INTO account_id;
        UPDATE padron.table_seats SET occupied = occupied + 1
        WHERE id = (SELECT id FROM padron.table_seats
                    WHERE election_id = demo_id AND municipality_code = item.municipality AND occupied < capacity
                    ORDER BY capacity - occupied DESC, center_code, table_code LIMIT 1)
        RETURNING id INTO seat_id;
        INSERT INTO padron.enrollments (election_id, citizen_account_id, citizen_cui, municipality_code,
            enabled_verified, table_seat_id, enrolled_at)
        VALUES (demo_id, account_id, '88' || lpad(item.n::text, 7, '0') || item.municipality, item.municipality,
            true, seat_id, '2026-05-15 09:00-06');
    END LOOP;

    -- Papeleta congelada al programar, como la deja VotingListener: solo candidaturas aprobadas
    INSERT INTO voting.ballot_options (election_id, candidacy_id, position, municipality_code,
        candidate_names, party_name, party_acronym)
    SELECT demo_id, c.id, c.position, c.municipality_code, c.candidate_names, p.name, p.acronym
    FROM partidos.candidacies c JOIN partidos.parties p ON p.id = c.party_id
    WHERE c.election_id = demo_id AND c.status = 'APROBADO' AND p.status = 'APROBADO';

    -- Votaron 30: los primeros 12 de Guatemala, 9 de Santa Catarina Pinula y 9 de Quetzaltenango
    INSERT INTO voting.participations (election_id, citizen_account_id, table_id)
    SELECT demo_id, e.citizen_account_id, s.table_id
    FROM padron.enrollments e JOIN padron.table_seats s ON s.id = e.table_seat_id
    WHERE e.election_id = demo_id
      AND substr(e.citizen_cui, 3, 7)::int IN (SELECT generate_series(1, 12) UNION SELECT generate_series(21, 29)
                                               UNION SELECT generate_series(36, 44));

    -- Las papeletas se generan por separado y en orden aleatorio para preservar el secreto del voto.
    -- Cada papeleta elige una opción por cargo o el blanco (acrónimo nulo)
    FOR item IN
        SELECT * FROM (
            SELECT '0101' AS municipality, (ARRAY['SOL','SOL','LUNA','RIO','SOL',NULL])[1 + n % 6] AS president,
                   (ARRAY['SOL','SOL','SOL',NULL])[1 + n % 4] AS mayor
            FROM generate_series(1, 12) AS n
            UNION ALL
            SELECT '0102', (ARRAY['LUNA','LUNA','SOL','RIO',NULL])[1 + n % 5], (ARRAY['LUNA','SOL','LUNA'])[1 + n % 3]
            FROM generate_series(1, 9) AS n
            UNION ALL
            SELECT '0901', (ARRAY['RIO','SOL','RIO','LUNA'])[1 + n % 4], (ARRAY['RIO','LUNA','SOL',NULL])[1 + n % 4]
            FROM generate_series(1, 9) AS n
        ) AS papers
        ORDER BY random()
    LOOP
        INSERT INTO voting.cast_ballots (id, election_id, municipality_code)
        VALUES (gen_random_uuid(), demo_id, item.municipality) RETURNING id INTO paper_id;
        INSERT INTO voting.ballot_selections (ballot_id, position, option_id)
        SELECT paper_id, v.office, o.id
        FROM (VALUES ('PRESIDENCIA', item.president), ('ALCALDIA', item.mayor)) AS v(office, acronym)
        LEFT JOIN voting.ballot_options o ON o.election_id = demo_id AND o.position = v.office
            AND o.party_acronym = v.acronym AND (o.municipality_code IS NULL OR o.municipality_code = item.municipality);
    END LOOP;
    INSERT INTO voting.shuffled_elections (election_id) VALUES (demo_id);

    -- El escrutinio conserva las opciones sin votos y el blanco de cada cargo, como Scrutiny al cerrar
    WITH municipalities AS (
        SELECT DISTINCT municipality_code FROM padron.table_seats WHERE election_id = demo_id
    ), choices AS (
        SELECT m.municipality_code, o.position, o.id AS option_id
        FROM municipalities m JOIN voting.ballot_options o
            ON o.municipality_code IS NULL OR o.municipality_code = m.municipality_code
        WHERE o.election_id = demo_id
        UNION ALL
        SELECT m.municipality_code, p.office, NULL
        FROM municipalities m CROSS JOIN (VALUES ('PRESIDENCIA'), ('ALCALDIA')) AS p(office)
    ), totals AS (
        SELECT b.municipality_code, s.position, s.option_id, count(*) AS votes
        FROM voting.cast_ballots b JOIN voting.ballot_selections s ON s.ballot_id = b.id
        WHERE b.election_id = demo_id
        GROUP BY b.municipality_code, s.position, s.option_id
    )
    INSERT INTO results.tally_rows (election_id, municipality_code, position, candidacy_id,
        candidate_names, party_name, party_acronym, votes)
    SELECT demo_id, c.municipality_code, c.position, o.candidacy_id, o.candidate_names,
        o.party_name, o.party_acronym, coalesce(t.votes, 0)
    FROM choices c LEFT JOIN voting.ballot_options o ON o.id = c.option_id
    LEFT JOIN totals t ON t.municipality_code = c.municipality_code AND t.position = c.position
        AND t.option_id IS NOT DISTINCT FROM c.option_id;

    -- Flyway no emite eventos: las cuentas de la semilla avisan su correo por el Outbox, como un registro real
    INSERT INTO messaging.outbox_events (event_id, type, envelope, created_at)
    SELECT event_id, 'CuentaRegistrada',
           json_build_object('eventId', event_id, 'type', 'CuentaRegistrada', 'version', 1, 'occurredAt', created_at,
               'data', json_build_object('accountId', id, 'email', email)),
           now()
    FROM (SELECT gen_random_uuid() AS event_id, id, email, created_at
          FROM identity.accounts
          WHERE cui LIKE '88%' OR email LIKE '%@representante.test'
          ORDER BY id) AS registered;
END $$;

DROP FUNCTION pg_temp.demo_history(varchar, text, bigint, bigint, timestamptz);
