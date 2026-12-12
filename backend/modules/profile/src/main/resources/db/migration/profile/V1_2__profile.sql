-- Profile module: the site owner and the CV (experience, education, skills).
CREATE TABLE profile (
    id               SMALLINT PRIMARY KEY DEFAULT 1 CHECK (id = 1),   -- exactly one owner
    full_name        VARCHAR(120) NOT NULL,
    headline         VARCHAR(255) NOT NULL,
    tagline          VARCHAR(255),
    location         VARCHAR(120),
    email            VARCHAR(255),
    github_url       VARCHAR(255),
    linkedin_url     VARCHAR(255),
    avatar_slug      VARCHAR(120),                                   -- media_asset.slug (media module)
    summary_md       TEXT NOT NULL,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE profile_goal (
    id          BIGSERIAL PRIMARY KEY,
    text        VARCHAR(300) NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

CREATE TYPE experience_kind AS ENUM ('WORK', 'LEADERSHIP', 'ADDITIONAL');

CREATE TABLE experience (
    id            BIGSERIAL PRIMARY KEY,
    kind          experience_kind NOT NULL DEFAULT 'WORK',
    organization  VARCHAR(160) NOT NULL,
    role          VARCHAR(160) NOT NULL,
    location      VARCHAR(120),
    period_label  VARCHAR(80)  NOT NULL,                 -- "March 2021 – Present"
    start_date    DATE NOT NULL,
    end_date      DATE,                                  -- NULL = current
    summary_md    TEXT NOT NULL DEFAULT '',
    sort_order    INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE experience_item (
    id             BIGSERIAL PRIMARY KEY,
    experience_id  BIGINT NOT NULL REFERENCES experience(id) ON DELETE CASCADE,
    title          VARCHAR(200) NOT NULL,                -- e.g. one project at the company
    detail_md      TEXT NOT NULL DEFAULT '',
    sort_order     INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_experience_item_exp ON experience_item(experience_id, sort_order);

CREATE TABLE education (
    id            BIGSERIAL PRIMARY KEY,
    institution   VARCHAR(160) NOT NULL,
    degree        VARCHAR(160) NOT NULL,
    period_label  VARCHAR(80)  NOT NULL,
    start_year    SMALLINT NOT NULL,
    end_year      SMALLINT,
    details_md    TEXT NOT NULL DEFAULT '',
    sort_order    INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE skill_category (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(80) NOT NULL UNIQUE,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE skill (
    id           BIGSERIAL PRIMARY KEY,
    category_id  BIGINT NOT NULL REFERENCES skill_category(id) ON DELETE CASCADE,
    name         VARCHAR(80) NOT NULL,
    sort_order   INTEGER NOT NULL DEFAULT 0,
    UNIQUE (category_id, name)
);
