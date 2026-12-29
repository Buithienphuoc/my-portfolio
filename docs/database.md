# Database design

PostgreSQL, migrated by Flyway at start-up. Each module owns its tables and ships its own scripts under
`src/main/resources/db/migration/<module>/`; versions are ordered globally. New migrations must use a version above the highest one already released (currently 3.2), or Flyway refuses to start on an existing database:

| Version | Module | Tables |
| --- | --- | --- |
| V1_0 | core | `tag` |
| V1_1 | media | `media_asset` |
| V1_2 / V2_2 | profile | `profile`, `profile_goal`, `experience`, `experience_item`, `education`, `skill_category`, `skill` + CV seed |
| V1_3 / V2_3 | page | `page` + one row per route |
| V1_4 / V2_4 | projects | `project`, `project_highlight`, `project_tag` + 8 repositories |
| V1_5 / V2_5 | post | `post`, `post_tag` + 2 articles |
| V1_6 | mailbox | `guest_message` |
| V1_7 | chatbot | `chat_session`, `chat_message`, `knowledge_chunk` |
| V3_0 / V3_1 | hobby | `hobby`, `book`, `book_highlight` + astronomy and *Five Equations That Changed the World* |
| V3_2 | page | `hobbies` route |
| V4_0 | profile | `award` + the Bosch Milestone Merit Award |
| V4_1 / V4_2 | profile | new avatar photo, then a wider crop (`profile.avatar_slug`) |

Cross-module references use stable slugs instead of foreign keys (`profile.avatar_slug`, `award.image_slug`, `post.cover_slug` → `media_asset.slug`), so a module's tables can move without breaking another module's constraints. Inside a module, real foreign keys with `ON DELETE CASCADE` keep data consistent.

```mermaid
erDiagram
  media_asset {
    bigint id PK
    varchar slug UK
    varchar content_type
    int byte_size
    bytea data
    varchar alt_text
  }
  profile {
    smallint id PK "always 1"
    varchar full_name
    varchar headline
    varchar tagline
    varchar location
    varchar email
    varchar github_url
    varchar linkedin_url
    varchar avatar_slug
    text summary_md
  }
  profile_goal {
    bigint id PK
    varchar text
    int sort_order
  }
  experience {
    bigint id PK
    experience_kind kind "WORK|LEADERSHIP|ADDITIONAL"
    varchar organization
    varchar role
    varchar period_label
    date start_date
    date end_date "null = current"
    text summary_md
  }
  experience_item {
    bigint id PK
    bigint experience_id FK
    varchar title
    text detail_md
  }
  award {
    bigint id PK
    varchar title
    varchar issuer
    varchar period_label
    text details_md
    varchar image_slug
    varchar image_alt
  }
  education {
    bigint id PK
    varchar institution
    varchar degree
    smallint start_year
    smallint end_year
    text details_md
  }
  skill_category {
    bigint id PK
    varchar name UK
  }
  skill {
    bigint id PK
    bigint category_id FK
    varchar name
  }
  page {
    bigint id PK
    varchar slug UK
    varchar nav_label
    varchar title
    varchar subtitle
    text body_md
    int nav_order
    bool show_in_nav
    bool is_published
  }
  tag {
    bigint id PK
    varchar slug UK
    varchar name
  }
  project {
    bigint id PK
    varchar slug UK
    varchar repo_full_name UK
    varchar repo_url
    varchar category
    varchar tagline
    text summary_md
    bool is_fork
    bool is_featured
  }
  project_highlight {
    bigint id PK
    bigint project_id FK
    varchar text
  }
  project_tag {
    bigint project_id PK
    bigint tag_id PK
  }
  post {
    bigint id PK
    varchar slug UK
    varchar title
    varchar excerpt
    text body_md
    varchar cover_slug
    post_status status "DRAFT|PUBLISHED|ARCHIVED"
    timestamptz published_at
  }
  post_tag {
    bigint post_id PK
    bigint tag_id PK
  }
  guest_message {
    bigint id PK
    varchar sender_name
    varchar email
    varchar facebook_url
    varchar subject
    text content
    message_status status "NEW|READ|ARCHIVED|SPAM"
    varchar client_ip_hash
    timestamptz created_at
  }
  chat_session {
    uuid id PK
    varchar client_ip_hash
    timestamptz last_active_at
  }
  chat_message {
    bigint id PK
    uuid session_id FK
    chat_role role
    text content
    jsonb sources
    jsonb graph_trace
    int latency_ms
  }
  knowledge_chunk {
    bigint id PK
    varchar source_type
    varchar source_key
    varchar source_title
    varchar source_url
    int chunk_index
    text content
    char content_hash
    real_array embedding
    tsvector search_vector "generated"
  }

  experience ||--o{ experience_item : has
  skill_category ||--o{ skill : groups
  project ||--o{ project_highlight : has
  project ||--o{ project_tag : tagged
  tag ||--o{ project_tag : ""
  post ||--o{ post_tag : tagged
  tag ||--o{ post_tag : ""
  hobby {
    bigint id PK
    varchar slug UK
    varchar name
    varchar tagline
    text body_md
  }
  book {
    bigint id PK
    varchar slug UK
    bigint hobby_id FK
    varchar title
    varchar author
    smallint published_year
    varchar local_title
    text summary_md
    text takeaway_md
  }
  book_highlight {
    bigint id PK
    bigint book_id FK
    varchar label
    varchar formula
    varchar person
    text detail_md
  }
  hobby ||--o{ book : inspires
  book ||--o{ book_highlight : has
  chat_session ||--o{ chat_message : contains
  media_asset |o..o{ profile : "avatar_slug"
  media_asset |o..o{ post : "cover_slug"
```

## Notes

- **Knowledge base.** `knowledge_chunk` is derived data: the indexer rebuilds it from every other module at start-up, after each post change and on demand (`POST /api/admin/chatbot/reindex`). Chunks whose text did not change keep their embedding (matched by `content_hash`), so re-indexing is cheap. `search_vector` is a generated column with a GIN index for the full-text fallback.
- **Embeddings** are stored as `REAL[]` and compared in memory (the corpus is a few dozen chunks). For a much larger site, switch the column to `pgvector`'s `vector` type; only `PgKnowledgeStore` changes.
- **Privacy.** The mailbox and chat store a SHA-256 hash of the visitor's IP (for rate limiting), never the IP itself.
- **Editing content.** Posts and page texts can be edited from `/admin`. Profile, CV and project summaries are seeded by migrations; change them with a new migration (e.g. `V3_4__update_projects.sql`) or directly in SQL.
