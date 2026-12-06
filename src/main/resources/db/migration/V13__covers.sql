CREATE TABLE covers (
    book_id    uuid        PRIMARY KEY REFERENCES books (id) ON DELETE CASCADE,
    cover_id   bigint,
    status     varchar(16) NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT covers_status_check CHECK (status IN ('STORED', 'MISSING', 'REMOVED'))
);
