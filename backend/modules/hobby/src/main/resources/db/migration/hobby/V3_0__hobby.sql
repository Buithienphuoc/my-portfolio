-- Hobby module: interests outside work, and the books behind them.
CREATE TABLE hobby (
    id          BIGSERIAL PRIMARY KEY,
    slug        VARCHAR(80)  NOT NULL UNIQUE,
    name        VARCHAR(120) NOT NULL,
    icon        VARCHAR(40)  NOT NULL DEFAULT 'star',   -- name of a front-end glyph
    tagline     VARCHAR(300) NOT NULL,
    body_md     TEXT NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0
);

CREATE TABLE book (
    id                BIGSERIAL PRIMARY KEY,
    slug              VARCHAR(120) NOT NULL UNIQUE,
    hobby_id          BIGINT REFERENCES hobby(id) ON DELETE SET NULL,
    title             VARCHAR(200) NOT NULL,
    subtitle          VARCHAR(300),
    author            VARCHAR(160) NOT NULL,
    published_year    SMALLINT,
    local_title       VARCHAR(200),                    -- title of the edition read, e.g. Vietnamese
    summary_md        TEXT NOT NULL,
    takeaway_md       TEXT NOT NULL DEFAULT '',
    sort_order        INTEGER NOT NULL DEFAULT 0
);

-- Ideas inside a book worth listing one by one (for this book: its five equations).
CREATE TABLE book_highlight (
    id          BIGSERIAL PRIMARY KEY,
    book_id     BIGINT NOT NULL REFERENCES book(id) ON DELETE CASCADE,
    label       VARCHAR(120) NOT NULL,                 -- "Universal gravitation"
    formula     VARCHAR(120),                          -- "F = G·m₁·m₂ / r²"
    person      VARCHAR(120),                          -- "Isaac Newton"
    detail_md   TEXT NOT NULL,
    sort_order  INTEGER NOT NULL DEFAULT 0
);
CREATE INDEX idx_book_highlight ON book_highlight(book_id, sort_order);
