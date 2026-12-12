-- Page module: every route of the site has a row; its title, intro text and SEO data come from here.
CREATE TABLE page (
    id               BIGSERIAL PRIMARY KEY,
    slug             VARCHAR(80)  NOT NULL UNIQUE,       -- 'home', 'projects', 'posts', 'mailbox'
    nav_label        VARCHAR(60)  NOT NULL,
    title            VARCHAR(160) NOT NULL,
    subtitle         VARCHAR(300),
    body_md          TEXT NOT NULL DEFAULT '',
    meta_description VARCHAR(300),
    nav_order        INTEGER NOT NULL DEFAULT 0,
    show_in_nav      BOOLEAN NOT NULL DEFAULT TRUE,
    is_published     BOOLEAN NOT NULL DEFAULT TRUE,
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);
