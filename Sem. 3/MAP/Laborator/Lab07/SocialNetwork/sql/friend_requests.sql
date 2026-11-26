CREATE TABLE friend_requests (
                                 id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                                 from_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                 to_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
                                 status VARCHAR(8) NOT NULL,
                                 date TIMESTAMP NOT NULL,
                                 CHECK (from_id <> to_id),
                                 CHECK (status IN ('PENDING', 'APPROVED', 'REJECTED'))
);

CREATE UNIQUE INDEX friend_requests_pending_pair
    ON friend_requests (LEAST(from_id, to_id), GREATEST(from_id, to_id))
    WHERE status = 'PENDING';

CREATE INDEX friend_requests_recipient
    ON friend_requests (to_id, id);
