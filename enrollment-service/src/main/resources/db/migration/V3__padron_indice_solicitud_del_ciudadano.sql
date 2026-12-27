-- El ciudadano consulta su última solicitud después de un 503 o un 504. El índice único de V1 es parcial y no
-- incluye FALLIDA ni COMPENSADA, así que esa consulta recorría las solicitudes de toda la elección.
CREATE INDEX ix_enrollment_sagas_citizen ON padron.enrollment_sagas (election_id, citizen_account_id, started_at);
