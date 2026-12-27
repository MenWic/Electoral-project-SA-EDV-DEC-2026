-- Avisos ya terminados de la elección GT-2026-DEMO: 17 de revisiones y 50 de empadronamiento. La semilla de
-- electoral-api crea en una base nueva la elección 1, las cuentas 2 a 7 (representantes) y 8 a 57 (ciudadanos), los
-- partidos 1 a 6 y las candidaturas 1 a 12; aquí se usan esos mismos ids. Ninguno queda PENDIENTE, así que al arrancar
-- no sale ningún correo. Los contactos no se siembran: llegan por CuentaRegistrada.
DO $$
BEGIN
    IF EXISTS (SELECT FROM notifications.notifications WHERE kind = 'ENROLLMENT' AND reference_id = 1) THEN
        RETURN;
    END IF;

    -- Una revisión salió en el segundo intento y otra agotó los cinco
    INSERT INTO notifications.notifications (account_id, recipient, subject, kind, reference_id, status, attempts,
        failure_reason, created_at, last_attempt_at)
    SELECT representative.account_id, representative.acronym || '@representante.test', review.subject, review.kind,
           review.reference_id, review.status, review.attempts,
           CASE review.status WHEN 'FALLIDA' THEN 'No se pudo entregar el correo' END, review.decided_at,
           -- Espera de 10 segundos que se duplica en cada reintento
           review.decided_at + interval '1 second' + (2 ^ (review.attempts - 1) - 1) * interval '10 seconds'
    FROM (VALUES
        ('PARTY_REVIEW', 'Revisión de partido', 5, 'aurora', 'ENVIADA', 2, TIMESTAMPTZ '2026-03-03 10:00-06'),
        ('PARTY_REVIEW', 'Revisión de partido', 6, 'brisa', 'FALLIDA', 5, '2026-03-03 10:00-06'),
        ('PARTY_REVIEW', 'Revisión de partido', 3, 'rio', 'ENVIADA', 1, '2026-03-03 10:00-06'),
        ('PARTY_REVIEW', 'Revisión de partido', 1, 'sol', 'ENVIADA', 1, '2026-03-07 10:00-06'),
        ('PARTY_REVIEW', 'Revisión de partido', 2, 'luna', 'ENVIADA', 1, '2026-03-07 10:00-06'),
        ('PARTY_REVIEW', 'Revisión de partido', 3, 'rio', 'ENVIADA', 1, '2026-03-07 10:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 7, 'luna', 'ENVIADA', 1, '2026-04-17 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 10, 'rio', 'ENVIADA', 1, '2026-04-17 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 1, 'sol', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 2, 'luna', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 3, 'rio', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 4, 'sol', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 5, 'sol', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 6, 'sol', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 8, 'luna', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 9, 'luna', 'ENVIADA', 1, '2026-04-21 12:00-06'),
        ('CANDIDACY_REVIEW', 'Revisión de candidatura', 12, 'rio', 'ENVIADA', 1, '2026-04-21 12:00-06')
    ) AS review(kind, subject, reference_id, acronym, status, attempts, decided_at)
    JOIN (VALUES (2, 'sol'), (3, 'luna'), (4, 'rio'), (5, 'monte'), (6, 'aurora'), (7, 'brisa'))
        AS representative(account_id, acronym) ON representative.acronym = review.acronym
    ORDER BY review.decided_at, review.kind, review.reference_id;

    INSERT INTO notifications.notifications (account_id, recipient, subject, kind, reference_id, status, attempts,
        created_at, last_attempt_at)
    SELECT 7 + n, 'ciudadano' || lpad(n::text, 2, '0') || '@correo.test', 'Confirmación de empadronamiento',
           'ENROLLMENT', 1, 'ENVIADA', 1, TIMESTAMPTZ '2026-05-15 09:00-06', TIMESTAMPTZ '2026-05-15 09:00:01-06'
    FROM generate_series(1, 50) AS n;
END $$;
