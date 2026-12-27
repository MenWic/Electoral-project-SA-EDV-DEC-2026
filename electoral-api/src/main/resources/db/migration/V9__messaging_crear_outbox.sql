-- Outbox: el evento se guarda en la misma transacción que el cambio y una tarea lo envía después a RabbitMQ.
-- published_at nulo significa pendiente: con RabbitMQ caído ningún evento se pierde.
CREATE TABLE messaging.outbox_events (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    event_id UUID NOT NULL,
    type VARCHAR(60) NOT NULL,
    envelope TEXT NOT NULL,
    trace_id VARCHAR(64),
    created_at TIMESTAMPTZ NOT NULL,
    published_at TIMESTAMPTZ,
    CONSTRAINT pk_outbox_events PRIMARY KEY (id),
    CONSTRAINT uk_outbox_events_event_id UNIQUE (event_id)
);

-- La tarea solo busca pendientes: el índice no crece con el historial
CREATE INDEX ix_outbox_events_pending ON messaging.outbox_events (id) WHERE published_at IS NULL;

-- Las cuentas anteriores a este cambio también avisan su correo a notifications-service
INSERT INTO messaging.outbox_events (event_id, type, envelope, created_at)
SELECT event_id, 'CuentaRegistrada',
       json_build_object('eventId', event_id, 'type', 'CuentaRegistrada', 'version', 1, 'occurredAt', created_at,
           'data', json_build_object('accountId', id, 'email', email)),
       now()
  FROM (SELECT gen_random_uuid() AS event_id, id, email, created_at
          FROM identity.accounts WHERE role = 'CITIZEN' ORDER BY id) AS registered;
