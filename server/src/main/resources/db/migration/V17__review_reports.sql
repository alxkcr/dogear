CREATE TABLE review_reports (
    id          uuid        PRIMARY KEY,
    review_id   uuid        NOT NULL REFERENCES reviews (id) ON DELETE CASCADE,
    reporter_id uuid        NOT NULL,
    reason      text        NOT NULL,
    created_at  timestamptz NOT NULL,
    CONSTRAINT review_reports_review_id_reporter_id_key UNIQUE (review_id, reporter_id)
);
