-- Notificaciones con su estado e intentos, y la copia local del correo de cada cuenta.
-- El cuerpo solo se conserva mientras el envío está pendiente: al terminar no hace falta y se borra.
CREATE TABLE notifications.notifications (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    account_id BIGINT NOT NULL,
    recipient VARCHAR(254),
    subject VARCHAR(160) NOT NULL,
    body TEXT,
    kind VARCHAR(30) NOT NULL,
    reference_id BIGINT NOT NULL,
    status VARCHAR(15) NOT NULL,
    attempts INTEGER NOT NULL,
    failure_reason VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL,
    last_attempt_at TIMESTAMPTZ,
    next_attempt_at TIMESTAMPTZ,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT ck_notifications_status CHECK (status IN ('PENDIENTE', 'ENVIADA', 'FALLIDA')),
    CONSTRAINT ck_notifications_kind CHECK (kind IN ('PARTY_REVIEW', 'CANDIDACY_REVIEW', 'ENROLLMENT')),
    CONSTRAINT ck_notifications_pending CHECK (
        (status = 'PENDIENTE') = (body IS NOT NULL) AND (status = 'PENDIENTE') = (next_attempt_at IS NOT NULL))
);

-- Orden estable cuando varios avisos se registran al mismo tiempo
CREATE INDEX ix_notifications_created_at ON notifications.notifications (created_at, id);

-- La tarea de envío solo busca pendientes
CREATE INDEX ix_notifications_pending ON notifications.notifications (next_attempt_at, id) WHERE status = 'PENDIENTE';

CREATE TABLE notifications.contacts (
    account_id BIGINT NOT NULL,
    email VARCHAR(254) NOT NULL,
    CONSTRAINT pk_contacts PRIMARY KEY (account_id)
);
