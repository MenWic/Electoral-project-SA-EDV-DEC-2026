-- Ocupación de las mesas y reservas de lugar (módulo elections).
-- Protege: la ocupación nunca excede la capacidad y cada SAGA de empadronamiento reserva un solo lugar.

ALTER TABLE elections.voting_tables
    ADD COLUMN occupied INTEGER NOT NULL DEFAULT 0,
    ADD CONSTRAINT ck_voting_tables_occupied CHECK (occupied >= 0 AND occupied <= capacity);

-- La reserva solo conoce el id de la SAGA: quién es el ciudadano lo sabe el padrón.
CREATE TABLE elections.seat_reservations (
    saga_id  UUID        NOT NULL,
    table_id BIGINT,
    status   VARCHAR(20) NOT NULL,
    CONSTRAINT pk_seat_reservations PRIMARY KEY (saga_id),
    CONSTRAINT fk_seat_reservations_table FOREIGN KEY (table_id) REFERENCES elections.voting_tables (id),
    CONSTRAINT ck_seat_reservations_status CHECK (status IN ('RESERVADA', 'LIBERADA')),
    -- Sin mesa solo queda la marca de una liberación que llegó antes que su reserva.
    CONSTRAINT ck_seat_reservations_table CHECK (table_id IS NOT NULL OR status = 'LIBERADA')
);
