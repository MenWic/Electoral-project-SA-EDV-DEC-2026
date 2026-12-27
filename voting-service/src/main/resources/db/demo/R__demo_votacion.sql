-- Votación de la elección GT-2026-DEMO, ya publicada: 50 empadronados y 30 papeletas en tres municipios. La semilla de
-- electoral-api crea en una base nueva la elección 1, las mesas 1 a 12, las cuentas 8 a 57 y las candidaturas 1 a 12;
-- aquí se usan esos mismos ids y el mismo reparto de mesas que en enrollment-service.
DO $$
DECLARE
    paper record;
    paper_id uuid;
BEGIN
    IF EXISTS (SELECT FROM voting.election_copies WHERE code = 'GT-2026-DEMO') THEN
        RETURN;
    END IF;

    INSERT INTO voting.election_copies (election_id, code, name, closes_at, status)
    VALUES (1, 'GT-2026-DEMO', 'Elección de demostración', '2026-06-07 18:00-06', 'CERRADA');
    INSERT INTO voting.results_publications (election_id, status) VALUES (1, 'DEFINITIVO');

    -- Solo las candidaturas aprobadas
    INSERT INTO voting.ballot_options (election_id, candidacy_id, position, municipality_code, candidate_names,
        party_name, party_acronym)
    VALUES (1, 1, 'PRESIDENCIA', NULL, 'Eva Pérez', 'Sol del Valle', 'SOL'),
           (1, 2, 'PRESIDENCIA', NULL, 'Daniel López', 'Luna de Occidente', 'LUNA'),
           (1, 3, 'PRESIDENCIA', NULL, 'Marta Gómez', 'Río Grande', 'RIO'),
           (1, 4, 'ALCALDIA', '0101', 'Ana Méndez', 'Sol del Valle', 'SOL'),
           (1, 5, 'ALCALDIA', '0102', 'Luis Cruz', 'Sol del Valle', 'SOL'),
           (1, 6, 'ALCALDIA', '0901', 'Sara Soto', 'Sol del Valle', 'SOL'),
           (1, 8, 'ALCALDIA', '0102', 'Elena Ruiz', 'Luna de Occidente', 'LUNA'),
           (1, 9, 'ALCALDIA', '0901', 'Isaac Díaz', 'Luna de Occidente', 'LUNA'),
           (1, 12, 'ALCALDIA', '0901', 'Carmen Vega', 'Río Grande', 'RIO');

    INSERT INTO voting.enrolled_voters (election_id, citizen_account_id, table_id, municipality_code)
    SELECT 1, 7 + n,
           CASE WHEN n <= 20 THEN 1 + (n - 1) % 4 WHEN n <= 35 THEN 5 + (n - 21) % 4 ELSE 9 + (n - 36) % 4 END,
           CASE WHEN n <= 20 THEN '0101' WHEN n <= 35 THEN '0102' ELSE '0901' END
    FROM generate_series(1, 50) AS n;

    -- Votaron 30: los primeros 12 de Guatemala, 9 de Santa Catarina Pinula y 9 de Quetzaltenango
    INSERT INTO voting.participations (election_id, citizen_account_id, table_id)
    SELECT election_id, citizen_account_id, table_id FROM voting.enrolled_voters
    WHERE election_id = 1
      AND (citizen_account_id - 7 <= 12 OR citizen_account_id - 7 BETWEEN 21 AND 29
           OR citizen_account_id - 7 BETWEEN 36 AND 44);

    -- Las papeletas se generan por separado y en orden aleatorio para preservar el secreto del voto.
    -- Cada una elige una opción por cargo o el blanco (acrónimo nulo)
    FOR paper IN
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
        VALUES (gen_random_uuid(), 1, paper.municipality) RETURNING id INTO paper_id;
        INSERT INTO voting.ballot_selections (ballot_id, position, option_id)
        SELECT paper_id, choice.office, o.id
        FROM (VALUES ('PRESIDENCIA', paper.president), ('ALCALDIA', paper.mayor)) AS choice(office, acronym)
        LEFT JOIN voting.ballot_options o ON o.election_id = 1 AND o.position = choice.office
            AND o.party_acronym = choice.acronym
            AND (o.municipality_code IS NULL OR o.municipality_code = paper.municipality);
    END LOOP;

    -- El escrutinio conserva las opciones sin votos y el blanco de cada cargo, como Scrutiny al cerrar
    WITH choices AS (
        SELECT m.municipality_code, o.position, o.id AS option_id
        FROM (VALUES ('0101'), ('0102'), ('0901')) AS m(municipality_code) JOIN voting.ballot_options o
            ON o.municipality_code IS NULL OR o.municipality_code = m.municipality_code
        WHERE o.election_id = 1
        UNION ALL
        SELECT m.municipality_code, p.office, NULL
        FROM (VALUES ('0101'), ('0102'), ('0901')) AS m(municipality_code)
            CROSS JOIN (VALUES ('PRESIDENCIA'), ('ALCALDIA')) AS p(office)
    ), totals AS (
        SELECT b.municipality_code, s.position, s.option_id, count(*) AS votes
        FROM voting.cast_ballots b JOIN voting.ballot_selections s ON s.ballot_id = b.id
        WHERE b.election_id = 1
        GROUP BY b.municipality_code, s.position, s.option_id
    )
    INSERT INTO voting.tally_rows (election_id, municipality_code, position, candidacy_id, candidate_names,
        party_name, party_acronym, votes)
    SELECT 1, c.municipality_code, c.position, o.candidacy_id, o.candidate_names, o.party_name, o.party_acronym,
           coalesce(t.votes, 0)
    FROM choices c LEFT JOIN voting.ballot_options o ON o.id = c.option_id
    LEFT JOIN totals t ON t.municipality_code = c.municipality_code AND t.position = c.position
        AND t.option_id IS NOT DISTINCT FROM c.option_id;
END $$;
