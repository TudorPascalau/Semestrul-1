BEGIN;

ALTER TABLE users
    ADD COLUMN username VARCHAR(30),
    ADD COLUMN password_hash TEXT;

UPDATE users
SET username = 'legacy_' || id;

ALTER TABLE users
    ALTER COLUMN username SET NOT NULL,
    ADD CONSTRAINT users_username_unique UNIQUE (username);

COMMIT;
