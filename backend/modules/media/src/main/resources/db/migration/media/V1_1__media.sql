-- Media module: images (avatar, post covers) stored as bytes so the database is the single source.
CREATE TABLE media_asset (
    id            BIGSERIAL PRIMARY KEY,
    slug          VARCHAR(120) NOT NULL UNIQUE,          -- stable name used in URLs: /api/media/avatar
    filename      VARCHAR(255) NOT NULL,
    content_type  VARCHAR(100) NOT NULL,
    byte_size     INTEGER      NOT NULL CHECK (byte_size > 0),
    data          BYTEA        NOT NULL,
    alt_text      VARCHAR(300),
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);
