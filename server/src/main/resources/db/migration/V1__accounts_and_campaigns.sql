-- Version 1 of the database. Flyway runs this once, then never again.
-- Later changes go in NEW files (V2__..., V3__...), never by editing this one.

CREATE TABLE users (
    id            BIGSERIAL    PRIMARY KEY,
    username      VARCHAR(32)  NOT NULL UNIQUE,   -- what you log in with, stored lowercase
    password_hash VARCHAR(200) NOT NULL,          -- never the password itself
    display_name  VARCHAR(32)  NOT NULL,          -- what others see in chat
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE campaigns (
    id          BIGSERIAL   PRIMARY KEY,
    name        VARCHAR(80) NOT NULL,
    invite_code VARCHAR(32) NOT NULL UNIQUE,
    created_at  TIMESTAMPTZ NOT NULL
);

-- Who is in which campaign, and as what
CREATE TABLE memberships (
    id          BIGSERIAL   PRIMARY KEY,
    campaign_id BIGINT      NOT NULL REFERENCES campaigns (id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role        VARCHAR(16) NOT NULL CHECK (role IN ('GM', 'PLAYER', 'SPECTATOR')),
    UNIQUE (campaign_id, user_id)
);

CREATE TABLE chat_messages (
    id              BIGSERIAL   PRIMARY KEY,
    campaign_id     BIGINT      NOT NULL REFERENCES campaigns (id) ON DELETE CASCADE,
    author_name     VARCHAR(32),
    kind            VARCHAR(16) NOT NULL,
    text            VARCHAR(500),
    roll_expression VARCHAR(100),
    roll_total      INTEGER,
    roll_breakdown  TEXT,
    created_at      TIMESTAMPTZ NOT NULL
);
CREATE INDEX chat_messages_campaign_idx ON chat_messages (campaign_id, id);
