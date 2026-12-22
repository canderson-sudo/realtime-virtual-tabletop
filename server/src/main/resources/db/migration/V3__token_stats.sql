-- Version 3: hit points and conditions on tokens (Part 4).
-- hp_max = 0 means "this token doesn't track hit points" (no bar is drawn).

ALTER TABLE tokens ADD COLUMN hp_max     INTEGER      NOT NULL DEFAULT 0;
ALTER TABLE tokens ADD COLUMN hp_current INTEGER      NOT NULL DEFAULT 0;
ALTER TABLE tokens ADD COLUMN conditions VARCHAR(255) NOT NULL DEFAULT '';