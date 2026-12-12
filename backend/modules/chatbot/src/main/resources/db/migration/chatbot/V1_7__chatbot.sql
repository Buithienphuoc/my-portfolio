-- Chatbot module: conversations and the knowledge base (RAG) the bot answers from.
CREATE TABLE chat_session (
    id              UUID PRIMARY KEY,
    client_ip_hash  VARCHAR(64),
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    last_active_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TYPE chat_role AS ENUM ('USER', 'ASSISTANT');

CREATE TABLE chat_message (
    id          BIGSERIAL PRIMARY KEY,
    session_id  UUID NOT NULL REFERENCES chat_session(id) ON DELETE CASCADE,
    role        chat_role NOT NULL,
    content     TEXT NOT NULL,
    sources     JSONB NOT NULL DEFAULT '[]'::jsonb,       -- knowledge chunks used for the answer
    graph_trace JSONB NOT NULL DEFAULT '[]'::jsonb,       -- LangGraph nodes visited
    latency_ms  INTEGER,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);
CREATE INDEX idx_chat_message_session ON chat_message(session_id, created_at);

-- One row per chunk of text taken from every other module's content. Rebuilt by the indexer
-- at start-up and on demand. `embedding` is filled when an Ollama embedding model is available;
-- `search_vector` gives a full-text fallback that needs no model.
CREATE TABLE knowledge_chunk (
    id              BIGSERIAL PRIMARY KEY,
    source_type     VARCHAR(40)  NOT NULL,                -- 'profile', 'experience', 'project', 'post', ...
    source_key      VARCHAR(160) NOT NULL,                -- id or slug inside the source module
    source_title    VARCHAR(300) NOT NULL,
    source_url      VARCHAR(300),                         -- link on the site, e.g. /projects/mahilo
    chunk_index     INTEGER NOT NULL DEFAULT 0,
    content         TEXT NOT NULL,
    content_hash    CHAR(64) NOT NULL,
    embedding       REAL[],
    embedding_model VARCHAR(100),
    search_vector   TSVECTOR GENERATED ALWAYS AS
                      (to_tsvector('simple', coalesce(source_title, '') || ' ' || content)) STORED,
    updated_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (source_type, source_key, chunk_index)
);
CREATE INDEX idx_knowledge_chunk_fts ON knowledge_chunk USING GIN (search_vector);
