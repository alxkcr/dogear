CREATE TABLE linked_identities (
    id         uuid         PRIMARY KEY,
    user_id    uuid         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    provider   varchar(16)  NOT NULL,
    subject    varchar(255) NOT NULL,
    created_at timestamptz  NOT NULL,
    CONSTRAINT linked_identities_provider_subject_key UNIQUE (provider, subject),
    CONSTRAINT linked_identities_provider_check CHECK (provider IN ('GOOGLE', 'APPLE'))
);

CREATE INDEX linked_identities_user_id_idx ON linked_identities (user_id);
