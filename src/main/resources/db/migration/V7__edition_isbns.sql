CREATE TABLE edition_isbns (
    isbn_13    char(13) PRIMARY KEY,
    edition_id uuid     NOT NULL REFERENCES editions (id) ON DELETE CASCADE
);

CREATE INDEX edition_isbns_edition_id_idx ON edition_isbns (edition_id);

INSERT INTO edition_isbns (isbn_13, edition_id)
SELECT DISTINCT ON (isbn_13) isbn_13, id
FROM editions
WHERE isbn_13 IS NOT NULL
ORDER BY isbn_13, length(open_library_key), open_library_key COLLATE "C";

DROP INDEX editions_isbn_13_idx;
