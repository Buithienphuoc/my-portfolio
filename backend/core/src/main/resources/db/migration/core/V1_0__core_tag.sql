-- Core (shared kernel): tags are shared by the project and post modules.
CREATE TABLE tag (
    id    BIGSERIAL PRIMARY KEY,
    slug  VARCHAR(60) NOT NULL UNIQUE,
    name  VARCHAR(60) NOT NULL
);
