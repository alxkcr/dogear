CREATE TABLE reviews (
    id         uuid        PRIMARY KEY,
    user_id    uuid        NOT NULL,
    book_id    uuid        NOT NULL,
    rating     smallint    NOT NULL,
    text       text,
    spoiler    boolean     NOT NULL,
    hidden     boolean     NOT NULL DEFAULT false,
    created_at timestamptz NOT NULL,
    updated_at timestamptz NOT NULL,
    CONSTRAINT reviews_user_id_book_id_key UNIQUE (user_id, book_id),
    CONSTRAINT reviews_rating_check CHECK (rating BETWEEN 1 AND 5)
);

CREATE INDEX reviews_book_id_created_at_idx ON reviews (book_id, created_at DESC, id) WHERE NOT hidden;

ALTER TABLE books
    ADD COLUMN average_rating numeric(3, 2),
    ADD COLUMN review_count   integer NOT NULL DEFAULT 0;
