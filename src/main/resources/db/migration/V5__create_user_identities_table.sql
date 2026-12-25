-- Existing rows are kept, but can no longer be matched to a platform account.
-- Dropping the columns also drops idx_unique_user_external_platform_external_user_id.
ALTER TABLE users
    DROP COLUMN external_platform,
    DROP COLUMN external_user_id,
    DROP COLUMN external_id;

CREATE TABLE user_identities
(
    id                    BIGSERIAL PRIMARY KEY,
    user_id               BIGINT      NOT NULL REFERENCES users (id),
    external_platform     TEXT        NOT NULL,
    external_user_id_hash BYTEA       NOT NULL CHECK (octet_length(external_user_id_hash) = 32),
    created_on            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE UNIQUE INDEX idx_unique_user_identities_platform_user_id_hash
    ON user_identities (external_platform, external_user_id_hash);

CREATE INDEX idx_user_identities_user_id
    ON user_identities (user_id);

ALTER TABLE user_identities ENABLE ROW LEVEL SECURITY;
