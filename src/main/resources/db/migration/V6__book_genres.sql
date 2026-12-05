CREATE TABLE book_genres (
    book_id uuid        NOT NULL REFERENCES books (id) ON DELETE CASCADE,
    genre   varchar(32) NOT NULL,
    PRIMARY KEY (book_id, genre)
);

CREATE INDEX book_genres_genre_idx ON book_genres (genre, book_id);
