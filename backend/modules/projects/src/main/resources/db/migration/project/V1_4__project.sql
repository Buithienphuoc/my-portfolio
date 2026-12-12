-- Project module: GitHub repositories with a written summary.
CREATE TABLE project (
    id                BIGSERIAL PRIMARY KEY,
    slug              VARCHAR(100) NOT NULL UNIQUE,
    name              VARCHAR(160) NOT NULL,
    repo_full_name    VARCHAR(200) NOT NULL UNIQUE,      -- owner/name on GitHub
    repo_url          VARCHAR(300) NOT NULL,
    primary_language  VARCHAR(60),
    category          VARCHAR(60) NOT NULL,              -- 'AI & Agents', 'Full-stack', ...
    context           VARCHAR(160),                      -- 'RMIT Master of AI – Minor thesis'
    period_label      VARCHAR(80),
    my_role           VARCHAR(200),
    tagline           VARCHAR(300) NOT NULL,
    summary_md        TEXT NOT NULL,
    is_fork           BOOLEAN NOT NULL DEFAULT FALSE,
    is_featured       BOOLEAN NOT NULL DEFAULT FALSE,
    sort_order        INTEGER NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT now(),
    updated_at        TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE project_highlight (
    id          BIGSERIAL PRIMARY KEY,
    project_id  BIGINT NOT NULL REFERENCES project(id) ON DELETE CASCADE,
    text        VARCHAR(400) NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_project_highlight ON project_highlight(project_id, sort_order);

CREATE TABLE project_tag (
    project_id  BIGINT NOT NULL REFERENCES project(id) ON DELETE CASCADE,
    tag_id      BIGINT NOT NULL REFERENCES tag(id) ON DELETE CASCADE,
    PRIMARY KEY (project_id, tag_id)
);
