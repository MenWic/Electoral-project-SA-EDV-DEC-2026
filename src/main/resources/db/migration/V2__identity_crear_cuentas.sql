-- El CUI identifica al ciudadano y el usuario al personal, incluso con altas concurrentes.
CREATE TABLE identity.accounts (
    id BIGINT GENERATED ALWAYS AS IDENTITY,
    role VARCHAR(20) NOT NULL,
    username VARCHAR(100),
    cui VARCHAR(13),
    email VARCHAR(254),
    password_hash VARCHAR(60) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT pk_accounts PRIMARY KEY (id),
    CONSTRAINT uk_accounts_cui UNIQUE (cui),
    CONSTRAINT uk_accounts_username UNIQUE (username),
    CONSTRAINT ck_accounts_role CHECK (role IN ('ADMIN', 'REVIEWER', 'CITIZEN')),
    CONSTRAINT ck_accounts_identifier CHECK (
        (role = 'CITIZEN' AND cui IS NOT NULL AND cui ~ '^[0-9]{13}$' AND username IS NULL AND email IS NOT NULL)
        OR (role IN ('ADMIN', 'REVIEWER') AND username IS NOT NULL AND btrim(username) <> ''
            AND username !~ '^[0-9]{13}$' AND cui IS NULL AND email IS NULL)
    )
);
