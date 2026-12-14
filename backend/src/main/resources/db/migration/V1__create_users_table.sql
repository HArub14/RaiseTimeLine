CREATE TABLE users (
    id                BIGSERIAL     PRIMARY KEY,
    username          VARCHAR(50)   NOT NULL UNIQUE,
    email             VARCHAR(255)  NOT NULL UNIQUE,
    password_hash     VARCHAR(255)  NOT NULL,
    display_name      VARCHAR(100)  NOT NULL,
    bio               TEXT,
    profile_image_url VARCHAR(500),
    created_at        TIMESTAMP     NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMP     NOT NULL DEFAULT NOW()
);
