CREATE TABLE user_profiles (
    user_id           UUID PRIMARY KEY,
    display_name      VARCHAR(100) NOT NULL,
    timezone           VARCHAR(50) NOT NULL DEFAULT 'UTC',
    preferred_locale   VARCHAR(20) NOT NULL DEFAULT 'en-US',
    dark_mode_enabled  BOOLEAN NOT NULL DEFAULT FALSE,
    created_at         TIMESTAMPTZ NOT NULL,
    updated_at         TIMESTAMPTZ NOT NULL
);
