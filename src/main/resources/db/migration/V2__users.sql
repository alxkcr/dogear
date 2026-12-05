CREATE TABLE users (
    id            uuid PRIMARY KEY,
    email         varchar(254) NOT NULL,
    display_name  varchar(50)  NOT NULL,
    password_hash varchar(60),
    role          varchar(16)  NOT NULL,
    created_at    timestamptz  NOT NULL,
    CONSTRAINT users_email_key UNIQUE (email),
    CONSTRAINT users_email_lowercase CHECK (email = lower(email)),
    CONSTRAINT users_role_check CHECK (role IN ('USER', 'ADMIN'))
);
