-- El cuerpo del correo nunca se guarda y una cuenta sin contacto queda sin destinatario
CREATE TABLE notifications.notifications (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    recipient VARCHAR(254),
    subject VARCHAR(160) NOT NULL,
    kind VARCHAR(30) NOT NULL,
    reference_id BIGINT NOT NULL,
    status VARCHAR(15) NOT NULL,
    attempts INTEGER NOT NULL,
    failure_reason VARCHAR(160),
    created_at TIMESTAMPTZ NOT NULL,
    last_attempt_at TIMESTAMPTZ,
    CONSTRAINT pk_notifications PRIMARY KEY (id),
    CONSTRAINT ck_notifications_status CHECK (status IN ('PENDIENTE', 'ENVIADA', 'FALLIDA')),
    CONSTRAINT ck_notifications_kind CHECK (kind IN ('PARTY_REVIEW', 'CANDIDACY_REVIEW', 'ENROLLMENT'))
);

-- Orden estable cuando varios avisos se registran al mismo tiempo
CREATE INDEX ix_notifications_created_at ON notifications.notifications (created_at, id);
