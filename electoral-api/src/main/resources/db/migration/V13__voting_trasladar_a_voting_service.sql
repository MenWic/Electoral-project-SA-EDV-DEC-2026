-- Votación y resultados pertenecen a voting-service y viven en su propia base.

-- Las papeletas no llevan a su votante ni se pueden pasar sin riesgo para el secreto del voto: una elección en curso
-- termina donde empezó.
DO $$
BEGIN
    IF EXISTS (SELECT FROM elections.elections WHERE status IN ('PROGRAMADA', 'ABIERTA', 'CERRADA')) THEN
        RAISE EXCEPTION 'Hay una elección en curso: publíquela antes de actualizar.';
    END IF;
END $$;

-- Con todo publicado, los avisos pendientes de programación ya no abren ninguna jornada.
DELETE FROM messaging.outbox_events WHERE type = 'EleccionProgramada' AND published_at IS NULL;

-- La publicación de los resultados la lleva voting-service; aquí queda la fase PUBLICADA.
ALTER TABLE elections.elections DROP COLUMN preliminary_published_at;

DROP SCHEMA voting CASCADE;
DROP SCHEMA results CASCADE;
