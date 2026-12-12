-- Post module: blog articles written in Markdown.
CREATE TYPE post_status AS ENUM ('DRAFT', 'PUBLISHED', 'ARCHIVED');

CREATE TABLE post (
    id            BIGSERIAL PRIMARY KEY,
    slug          VARCHAR(160) NOT NULL UNIQUE,
    title         VARCHAR(200) NOT NULL,
    excerpt       VARCHAR(500) NOT NULL DEFAULT '',
    body_md       TEXT NOT NULL,
    cover_slug    VARCHAR(120),                          -- media_asset.slug (media module)
    status        post_status NOT NULL DEFAULT 'DRAFT',
    published_at  TIMESTAMPTZ,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at    TIMESTAMPTZ NOT NULL DEFAULT now(),
    CHECK (status <> 'PUBLISHED' OR published_at IS NOT NULL)
);
CREATE INDEX idx_post_published ON post(status, published_at DESC);

CREATE TABLE post_tag (
    post_id  BIGINT NOT NULL REFERENCES post(id) ON DELETE CASCADE,
    tag_id   BIGINT NOT NULL REFERENCES tag(id) ON DELETE CASCADE,
    PRIMARY KEY (post_id, tag_id)
);
