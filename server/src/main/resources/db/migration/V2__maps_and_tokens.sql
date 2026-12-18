-- Version 2: uploaded pictures, scenes (maps) and tokens.

-- Every uploaded picture. The file itself is on disk at /data/assets/<id>.webp
CREATE TABLE assets (
    id          UUID        PRIMARY KEY,
    campaign_id BIGINT      NOT NULL REFERENCES campaigns (id) ON DELETE CASCADE,
    kind        VARCHAR(16) NOT NULL CHECK (kind IN ('MAP', 'TOKEN')),
    width       INTEGER     NOT NULL,
    height      INTEGER     NOT NULL,
    created_at  TIMESTAMPTZ NOT NULL
);

-- A scene is one map with its grid. (One per campaign for now; Part 4 adds more.)
CREATE TABLE scenes (
    id            BIGSERIAL   PRIMARY KEY,
    campaign_id   BIGINT      NOT NULL REFERENCES campaigns (id) ON DELETE CASCADE,
    name          VARCHAR(80) NOT NULL,
    map_asset_id  UUID        REFERENCES assets (id) ON DELETE SET NULL,
    width         INTEGER     NOT NULL DEFAULT 1400,  -- in pixels
    height        INTEGER     NOT NULL DEFAULT 1000,
    grid_size     INTEGER     NOT NULL DEFAULT 70,    -- pixels per square
    grid_offset_x INTEGER     NOT NULL DEFAULT 0,     -- nudges the grid to line up with the picture
    grid_offset_y INTEGER     NOT NULL DEFAULT 0,
    created_at    TIMESTAMPTZ NOT NULL
);
CREATE INDEX scenes_campaign_idx ON scenes (campaign_id);

CREATE TABLE tokens (
    id             BIGSERIAL        PRIMARY KEY,
    scene_id       BIGINT           NOT NULL REFERENCES scenes (id) ON DELETE CASCADE,
    name           VARCHAR(40)      NOT NULL,
    x              DOUBLE PRECISION NOT NULL,          -- centre of the token, in map pixels
    y              DOUBLE PRECISION NOT NULL,
    size           INTEGER          NOT NULL DEFAULT 1, -- in grid squares (2 = large, 3 = huge...)
    color          VARCHAR(7)       NOT NULL DEFAULT '#e8590c',
    image_asset_id UUID             REFERENCES assets (id) ON DELETE SET NULL,
    owner_user_id  BIGINT           REFERENCES users (id) ON DELETE SET NULL,
    layer          VARCHAR(8)       NOT NULL DEFAULT 'TOKENS' CHECK (layer IN ('TOKENS', 'GM')),
    created_at     TIMESTAMPTZ      NOT NULL
);
CREATE INDEX tokens_scene_idx ON tokens (scene_id);
