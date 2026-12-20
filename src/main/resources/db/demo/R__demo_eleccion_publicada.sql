DO $$
DECLARE
    demo_id bigint;
    item record;
    image_id bigint;
    document_id bigint;
    paper_id uuid;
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

    INSERT INTO elections.voting_centers (election_id, code, name, address, department_code, municipality_code)
    VALUES (demo_id, 'C-0901', 'Escuela de Occidente', 'Zona 1, Quetzaltenango', '09', '0901'),
           (demo_id, 'C-0102', 'Escuela del Valle', 'Zona 2, Santa Catarina Pinula', '01', '0102');

    INSERT INTO elections.voting_tables (center_id, code, capacity)
    SELECT id, 'M-' || municipality_code, 4 FROM elections.voting_centers WHERE election_id = demo_id;

    -- Las claves son ilustrativas y no requieren objetos en SeaweedFS
    FOR item IN
        SELECT * FROM (VALUES
            ('SOL', 'Sol del Valle', '55550101', 910001, '3038849200105'),
            ('LUNA', 'Luna de Occidente', '55550102', 910002, '3692860110105')
        ) AS parties(acronym, name, phone, account_id, cui)
    LOOP
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '.png', 'LOGO', 'image/png', 1024, '2026-03-01 10:00-06')
        RETURNING id INTO image_id;
        INSERT INTO partidos.stored_files (object_key, kind, content_type, size_bytes, created_at)
        VALUES ('demo/' || item.acronym || '.pdf', 'LEGAL_DOCUMENT', 'application/pdf', 2048, '2026-03-01 10:00-06')
        RETURNING id INTO document_id;

        INSERT INTO partidos.parties (election_id, name, acronym, phone, representative_account_id,
            representative_cui, logo_file_id, legal_document_file_id, status)
        VALUES (demo_id, item.name, item.acronym, item.phone, item.account_id, item.cui,
            image_id, document_id, 'APROBADO');
    END LOOP;

    -- Los nombres y las fechas de nacimiento son ficticios
    FOR item IN
        SELECT * FROM (VALUES
            ('SOL', 'PRESIDENCIA', NULL, '3192734120109', 'Eva Pérez', DATE '1955-03-05'),
            ('LUNA', 'PRESIDENCIA', NULL, '3846745030109', 'Daniel López', DATE '1968-02-11'),
            ('SOL', 'ALCALDIA', '0901', '3231205350110', 'Sara Soto', DATE '1968-01-21'),
            ('LUNA', 'ALCALDIA', '0901', '3885216260110', 'Isaac Díaz', DATE '1981-05-04'),
            ('SOL', 'ALCALDIA', '0102', '3308147810112', 'Luis Cruz', DATE '1994-03-09'),
            ('LUNA', 'ALCALDIA', '0102', '3962158720112', 'Elena Ruiz', DATE '1955-01-13')
        ) AS candidates(acronym, office, municipality, cui, name, born)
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
            image_id, document_id, 'APROBADO'
        FROM partidos.parties WHERE election_id = demo_id AND acronym = item.acronym;
    END LOOP;

    INSERT INTO padron.table_seats (election_id, table_id, table_code, center_id, center_code, center_name,
        center_address, department_code, municipality_code, capacity)
    SELECT demo_id, t.id, t.code, c.id, c.code, c.name, c.address, c.department_code, c.municipality_code, t.capacity
    FROM elections.voting_centers c JOIN elections.voting_tables t ON t.center_id = c.id
    WHERE c.election_id = demo_id;

    INSERT INTO padron.enrollments (election_id, citizen_account_id, citizen_cui, municipality_code,
        enabled_verified, table_seat_id, enrolled_at)
    SELECT demo_id, v.account_id, v.cui, s.municipality_code, true, s.id, '2026-05-15 09:00-06'
    FROM (VALUES (900001, '2500251980901'), (900002, '0010014620901'), (900003, '2456789010901'),
                 (900004, '2923435510102'), (900005, '3577446420102')) AS v(account_id, cui)
    JOIN padron.table_seats s ON s.municipality_code = right(v.cui, 4) AND s.election_id = demo_id;

    UPDATE padron.table_seats s
    SET occupied = (SELECT count(*) FROM padron.enrollments e WHERE e.table_seat_id = s.id)
    WHERE s.election_id = demo_id;

    INSERT INTO voting.ballot_options (election_id, candidacy_id, position, municipality_code,
        candidate_names, party_name, party_acronym)
    SELECT demo_id, c.id, c.position, c.municipality_code, c.candidate_names, p.name, p.acronym
    FROM partidos.candidacies c JOIN partidos.parties p ON p.id = c.party_id
    WHERE c.election_id = demo_id AND c.status = 'APROBADO' AND p.status = 'APROBADO';

    INSERT INTO voting.participations (election_id, citizen_account_id, table_id)
    SELECT demo_id, e.citizen_account_id, s.table_id
    FROM padron.enrollments e JOIN padron.table_seats s ON s.id = e.table_seat_id
    WHERE e.election_id = demo_id AND e.citizen_account_id <> 900003;

    -- Las papeletas se generan por separado y en orden aleatorio para preservar el secreto del voto
    FOR item IN
        SELECT * FROM (VALUES ('0102', 'LUNA', 'SOL'), ('0901', 'SOL', NULL),
                              ('0102', NULL, 'LUNA'), ('0901', 'LUNA', 'SOL'))
            AS papers(municipality, president, mayor)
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

    -- El escrutinio conserva las opciones sin votos y el blanco de cada cargo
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
END $$;
