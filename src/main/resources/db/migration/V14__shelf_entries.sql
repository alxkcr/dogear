CREATE TABLE shelf_entries (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL,
    book_id    uuid        NOT NULL,
    status     varchar(16) NOT NULL,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT shelf_entries_user_id_book_id_key UNIQUE (user_id, book_id),
    CONSTRAINT shelf_entries_status_check CHECK (status IN ('WANT_TO_READ', 'READING', 'READ', 'DID_NOT_FINISH'))
);

CREATE INDEX shelf_entries_user_id_updated_at_idx ON shelf_entries (user_id, updated_at DESC, id);
CREATE INDEX shelf_entries_user_id_status_updated_at_idx ON shelf_entries (user_id, status, updated_at DESC, id);