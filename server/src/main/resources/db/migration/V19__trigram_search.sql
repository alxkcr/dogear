CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE INDEX books_title_trgm_idx ON books USING gin (title gin_trgm_ops);
CREATE INDEX authors_name_trgm_idx ON authors USING gin (name gin_trgm_ops);
