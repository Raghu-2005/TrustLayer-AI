-- V1: initial auth-service schema
CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE TABLE users (
    id                     UUID PRIMARY KEY,
    email                  VARCHAR(320) NOT NULL,
    password_hash          VARCHAR(255),
    status                 VARCHAR(32) NOT NULL,
    provider               VARCHAR(32) NOT NULL,
    mfa_secret_encrypted   TEXT,
    mfa_enabled            BOOLEAN NOT NULL DEFAULT FALSE,
    failed_login_attempts  INT NOT NULL DEFAULT 0,
    locked_until           TIMESTAMPTZ,
    created_at             TIMESTAMPTZ NOT NULL,
    updated_at             TIMESTAMPTZ NOT NULL
);

CREATE UNIQUE INDEX idx_users_email ON users (email);

CREATE TABLE user_roles (
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role    VARCHAR(32) NOT NULL,
    PRIMARY KEY (user_id, role)
);

CREATE TABLE refresh_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL,
    family_id   UUID NOT NULL,
    issued_at   TIMESTAMPTZ NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    used_at     TIMESTAMPTZ,
    revoked_at  TIMESTAMPTZ
);

CREATE UNIQUE INDEX idx_refresh_token_hash ON refresh_tokens (token_hash);
CREATE INDEX idx_refresh_token_family ON refresh_tokens (family_id);
CREATE INDEX idx_refresh_token_user ON refresh_tokens (user_id);

CREATE TABLE one_time_tokens (
    id          UUID PRIMARY KEY,
    user_id     UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    token_hash  VARCHAR(255) NOT NULL,
    purpose     VARCHAR(32) NOT NULL,
    expires_at  TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ
);

CREATE UNIQUE INDEX idx_ott_hash_purpose ON one_time_tokens (token_hash, purpose);
CREATE INDEX idx_ott_user ON one_time_tokens (user_id);
