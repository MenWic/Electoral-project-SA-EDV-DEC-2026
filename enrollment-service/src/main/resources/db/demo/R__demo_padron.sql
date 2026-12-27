-- Padrón de la elección GT-2026-DEMO, ya publicada: 50 ciudadanos ficticios, 20 en Guatemala, 15 en Santa Catarina
-- Pinula y 15 en Quetzaltenango. La semilla de electoral-api crea en una base nueva la elección 1, las mesas 1 a 12 y
-- las cuentas 8 a 57; aquí se usan esos mismos ids y el mismo reparto entre las cuatro mesas de cada municipio. Cada
-- empadronamiento tiene su SAGA COMPLETADA, con el id que electoral-api guarda en su reserva; una COMPENSADA y una
-- FALLIDA muestran los otros finales.
DO $$
BEGIN
    IF EXISTS (SELECT FROM padron.election_copies WHERE code = 'GT-2026-DEMO') THEN
        RETURN;
    END IF;

    INSERT INTO padron.election_copies (election_id, code, enrollment_deadline, starts_at)
    VALUES (1, 'GT-2026-DEMO', '2026-06-01 18:00-06', '2026-06-07 07:00-06');

    INSERT INTO padron.enrollments (election_id, citizen_account_id, citizen_cui, enabled_verified, table_id,
        table_code, center_code, center_name, center_address, department_code, municipality_code, enrolled_at)
    SELECT 1, 7 + citizen.n, '88' || lpad(citizen.n::text, 7, '0') || seat.municipality_code, true, seat.table_id,
           seat.table_code, seat.center_code, seat.center_name, seat.center_address,
           left(seat.municipality_code, 2), seat.municipality_code, '2026-05-15 09:00-06'
    FROM (
        SELECT n, CASE WHEN n <= 20 THEN 1 + (n - 1) % 4
                       WHEN n <= 35 THEN 5 + (n - 21) % 4
                       ELSE 9 + (n - 36) % 4 END AS table_id
        FROM generate_series(1, 50) AS n
    ) AS citizen
    JOIN (VALUES
        (1, 'M-1', 'C-0101-01', 'Escuela Central', 'Zona 1, Guatemala', '0101'),
        (2, 'M-2', 'C-0101-01', 'Escuela Central', 'Zona 1, Guatemala', '0101'),
        (3, 'M-1', 'C-0101-02', 'Instituto Nacional', 'Zona 5, Guatemala', '0101'),
        (4, 'M-2', 'C-0101-02', 'Instituto Nacional', 'Zona 5, Guatemala', '0101'),
        (5, 'M-1', 'C-0102-01', 'Escuela del Valle', 'Zona 2, Santa Catarina Pinula', '0102'),
        (6, 'M-2', 'C-0102-01', 'Escuela del Valle', 'Zona 2, Santa Catarina Pinula', '0102'),
        (7, 'M-1', 'C-0102-02', 'Colegio Pinula', 'Zona 1, Santa Catarina Pinula', '0102'),
        (8, 'M-2', 'C-0102-02', 'Colegio Pinula', 'Zona 1, Santa Catarina Pinula', '0102'),
        (9, 'M-1', 'C-0901-01', 'Escuela de Occidente', 'Zona 1, Quetzaltenango', '0901'),
        (10, 'M-2', 'C-0901-01', 'Escuela de Occidente', 'Zona 1, Quetzaltenango', '0901'),
        (11, 'M-1', 'C-0901-02', 'Instituto Xelajú', 'Zona 3, Quetzaltenango', '0901'),
        (12, 'M-2', 'C-0901-02', 'Instituto Xelajú', 'Zona 3, Quetzaltenango', '0901')
    ) AS seat(table_id, table_code, center_code, center_name, center_address, municipality_code)
        ON seat.table_id = citizen.table_id;

    -- Los dos últimos ciudadanos lo lograron en su segundo intento, una hora después del primero
    INSERT INTO padron.enrollment_sagas (id, election_id, citizen_account_id, status, failure_reason, started_at,
        expires_at)
    SELECT ('00000000-0000-4000-8000-' || lpad(saga.n::text, 12, '0'))::uuid, 1, saga.account_id, saga.status,
           saga.reason, saga.started_at, saga.started_at + interval '12 seconds'
    FROM (
        SELECT n, 7 + n AS account_id, 'COMPLETADA' AS status, NULL AS reason,
               TIMESTAMPTZ '2026-05-15 09:00-06' AS started_at
        FROM generate_series(1, 50) AS n
        UNION ALL
        VALUES (51, 57, 'COMPENSADA', 'No se pudo registrar el empadronamiento en el padrón.',
                TIMESTAMPTZ '2026-05-15 08:00-06'),
               (52, 56, 'FALLIDA', 'El registro de ciudadanos no está disponible. Intente de nuevo en unos minutos.',
                TIMESTAMPTZ '2026-05-15 08:00-06')
    ) AS saga;

    -- Los pasos que alcanzó cada ejecución según su final, uno por segundo
    INSERT INTO padron.enrollment_saga_steps (saga_id, position, name, occurred_at)
    SELECT saga.id, step.position - 1, step.name, saga.started_at + step.position * interval '1 second'
    FROM padron.enrollment_sagas saga
    CROSS JOIN LATERAL unnest(CASE saga.status
        WHEN 'COMPLETADA' THEN ARRAY['SOLICITUD_ACEPTADA', 'CIUDADANO_VERIFICADO', 'RESERVA_INTENTADA',
                                     'LUGAR_RESERVADO', 'PADRON_REGISTRADO']
        WHEN 'COMPENSADA' THEN ARRAY['SOLICITUD_ACEPTADA', 'CIUDADANO_VERIFICADO', 'RESERVA_INTENTADA',
                                     'LUGAR_RESERVADO', 'LUGAR_LIBERADO']
        ELSE ARRAY['SOLICITUD_ACEPTADA'] END) WITH ORDINALITY AS step(name, position)
    WHERE saga.election_id = 1;
END $$;
