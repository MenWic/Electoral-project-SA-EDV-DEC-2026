-- Elección GT-2026-DEMO ya publicada con los datos ficticios mínimos del enunciado:
-- 3 partidos aprobados, 2 departamentos, 3 municipios, 6 centros, 12 mesas, 50 ciudadanos registrados
-- y solicitudes pendientes, observadas y rechazadas. Las 30 papeletas las siembra voting-service.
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
    assigned_table_id bigint;
    item record;
    image_id bigint;
    document_id bigint;
    request_id bigint;
    demo_password constant varchar := '$2a$10$KxImHbGJtcYXO6JVQEhfW.VTYJ1RSWhIgw5YMHOh8hBQ2osHaI/r.';
BEGIN
    IF EXISTS (SELECT FROM elections.elections WHERE code = 'GT-2026-DEMO') THEN
        RETURN;
    END IF;
    -- Las semillas de los otros servicios repiten los ids que nacen aquí. Con filas previas serían otros y el padrón y
    -- los votos quedarían a nombre de cuentas ajenas
    IF EXISTS (SELECT FROM identity.accounts) OR EXISTS (SELECT FROM elections.elections) THEN
        RAISE EXCEPTION 'La demostración necesita una base nueva: ejecute docker compose down -v y arranque otra vez';
    END IF;

    INSERT INTO elections.elections (code, name, status, party_deadline, candidacy_deadline,
        enrollment_deadline, starts_at, closes_at)
    VALUES ('GT-2026-DEMO', 'Elección de demostración', 'PUBLICADA', '2026-04-01 18:00-06',
        '2026-05-01 18:00-06', '2026-06-01 18:00-06', '2026-06-07 07:00-06',
        '2026-06-07 18:00-06')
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
    WHERE c.election_id = demo_id
    ORDER BY c.id, n;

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

    -- 50 ciudadanos: 20 en Guatemala, 15 en Santa Catarina Pinula y 15 en Quetzaltenango.
    -- Se reparten en turno entre las mesas de su municipio. Su padrón y sus SAGA los siembra enrollment-service
    -- (R__demo_padron.sql); sus votos, voting-service (R__demo_votacion.sql), y sus avisos, notifications-service
    -- (R__demo_notificaciones.sql), con los mismos ids: si cambia el orden de esta semilla, cambian también las otras
    FOR item IN
        SELECT n, CASE WHEN n <= 20 THEN '0101' WHEN n <= 35 THEN '0102' ELSE '0901' END AS municipality
        FROM generate_series(1, 50) AS n
    LOOP
        INSERT INTO identity.accounts (role, cui, email, password_hash, created_at)
        VALUES ('CITIZEN', '88' || lpad(item.n::text, 7, '0') || item.municipality,
            'ciudadano' || lpad(item.n::text, 2, '0') || '@correo.test', demo_password, '2026-05-10 08:00-06')
        RETURNING id INTO account_id;
        UPDATE elections.voting_tables SET occupied = occupied + 1
        WHERE id = (SELECT t.id FROM elections.voting_tables t JOIN elections.voting_centers c ON c.id = t.center_id
                    WHERE c.election_id = demo_id AND c.municipality_code = item.municipality
                      AND t.occupied < t.capacity
                    ORDER BY t.capacity - t.occupied DESC, c.code, t.code LIMIT 1)
        RETURNING id INTO assigned_table_id;
        INSERT INTO elections.seat_reservations (saga_id, table_id, status)
        VALUES (('00000000-0000-4000-8000-' || lpad(item.n::text, 12, '0'))::uuid, assigned_table_id, 'RESERVADA');
    END LOOP;
    -- El último ciudadano lo logró en su segundo intento: el primero se compensó y liberó el lugar
    INSERT INTO elections.seat_reservations (saga_id, table_id, status)
    VALUES ('00000000-0000-4000-8000-000000000051', assigned_table_id, 'LIBERADA');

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
