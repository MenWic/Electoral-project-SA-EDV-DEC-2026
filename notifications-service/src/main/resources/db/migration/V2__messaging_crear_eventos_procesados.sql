-- Eventos ya aplicados: la llave primaria impide que uno repetido produzca un segundo registro o correo.
CREATE TABLE messaging.processed_events (
    event_id UUID NOT NULL,
    processed_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_processed_events PRIMARY KEY (event_id)
);
