CREATE TABLE users (
    id            BIGSERIAL PRIMARY KEY,
    email         VARCHAR(255) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email_verified BOOLEAN NOT NULL DEFAULT FALSE,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE countdown (
    id               BIGSERIAL PRIMARY KEY,
    public_slug      VARCHAR(12)  UNIQUE NOT NULL,
    edit_token       VARCHAR(64),
    owner_id         BIGINT REFERENCES users(id) ON DELETE SET NULL,
    title            VARCHAR(100) NOT NULL,
    target_datetime  TIMESTAMPTZ  NOT NULL,
    timezone         VARCHAR(64)  NOT NULL DEFAULT 'UTC',
    description      VARCHAR(300),
    theme            VARCHAR(50)  NOT NULL DEFAULT 'minimal-light',
    custom_links     TEXT,
    social_links     TEXT,
    created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE INDEX idx_countdown_public_slug ON countdown(public_slug);
CREATE INDEX idx_countdown_owner_id    ON countdown(owner_id);
