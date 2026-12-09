CREATE TABLE reading_sessions (
    id             uuid        PRIMARY KEY,
    shelf_entry_id uuid        NOT NULL REFERENCES shelf_entries (id) ON DELETE CASCADE,
    edition_id     uuid,
    total_pages    integer     NOT NULL,
    outcome        varchar(16) NOT NULL,
    started_at     timestamptz NOT NULL,
    ended_at       timestamptz,
    CONSTRAINT reading_sessions_total_pages_check CHECK (total_pages > 0),
    CONSTRAINT reading_sessions_outcome_check CHECK (outcome IN ('IN_PROGRESS', 'FINISHED', 'ABANDONED')),
    CONSTRAINT reading_sessions_ended_at_check CHECK ((outcome = 'IN_PROGRESS') = (ended_at IS NULL))
);

CREATE INDEX reading_sessions_shelf_entry_id_started_at_idx ON reading_sessions (shelf_entry_id, started_at DESC, id);
CREATE UNIQUE INDEX reading_sessions_one_open_per_entry_idx ON reading_sessions (shelf_entry_id)
    WHERE outcome = 'IN_PROGRESS';

CREATE TABLE progress_entries (
    id          bigint      GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    session_id  uuid        NOT NULL REFERENCES reading_sessions (id) ON DELETE CASCADE,
    page        integer     NOT NULL,
    recorded_at timestamptz NOT NULL,
    CONSTRAINT progress_entries_page_check CHECK (page >= 0)
);

CREATE INDEX progress_entries_session_id_id_idx ON progress_entries (session_id, id DESC);
