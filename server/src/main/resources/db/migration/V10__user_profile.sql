ALTER TABLE users ADD COLUMN profile_visibility varchar(16) NOT NULL DEFAULT 'PRIVATE'
    CONSTRAINT users_profile_visibility_check CHECK (profile_visibility IN ('PRIVATE', 'PUBLIC'));

CREATE TABLE user_favorite_genres (
    user_id uuid        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    genre   varchar(32) NOT NULL,
    PRIMARY KEY (user_id, genre)
);
