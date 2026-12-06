CREATE TABLE covers (
    book_id    uuid        PRIMARY KEY,
    cover_id   bigint,
    status     varchar(16) NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT covers_status_check CHECK (status IN ('STORED', 'MISSING', 'REMOVED'))
);

CREATE INDEX covers_cover_id_idx ON covers (cover_id);
