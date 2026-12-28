# my-portfolio

Phuoc Bui's personal portfolio: a neon-grid (Tron Legacy–inspired, original design) website with an AI assistant that answers questions about Phuoc from the site's own database.

| Layer | Technology |
| --- | --- |
| Frontend | Angular 22 (standalone components, signals), Orbitron / Exo 2 / Share Tech Mono fonts, self-hosted |
| Backend | Play Framework 3 + Scala 3, Hexagonal Architecture, one sbt module per domain |
| Database | PostgreSQL 16+, Flyway migrations owned by each module; every page, project and post is a row |
| Chatbot | LangGraph4j graph + LangChain4j, free local model through Ollama (`qwen2.5:3b` + `nomic-embed-text`), RAG over the database |

## Run everything with Docker

```bash
cp .env.example .env          # change ADMIN_TOKEN and APP_SECRET
docker compose up -d --build
```

Open http://localhost:8080. The first start downloads the two Ollama models (about 2.2 GB); until they are ready the assistant replies with the best matching passages instead of a generated answer, and embeddings are filled in automatically within a few minutes.

## Run for development

Requirements: JDK 21, sbt 1.10+, Node 22+, PostgreSQL, [Ollama](https://ollama.com).

```bash
# 1. database
createuser -P portfolio            # password: portfolio
createdb -O portfolio portfolio

# 2. free local models
ollama pull qwen2.5:3b
ollama pull nomic-embed-text

# 3. backend on :9000 (migrations and seed data run at start-up)
cd backend
ADMIN_TOKEN=dev-token sbt bootstrap/run

# 4. frontend on :4200 (proxies /api to :9000)
cd frontend
npm install
npm start
```

Tests: `cd backend && sbt test` (core validation, mailbox rules, and the real LangGraph graph with fake ports).

## Pages

- **Home** – avatar, introduction (RMIT Master of AI, Bachelor of IT), experience, awards, education, skills, leadership, featured projects, latest posts. All from the database.
- **Projects** – the 8 GitHub repositories with a summary written after reading each one's code; detail page per project.
- **Logs** – blog posts written in Markdown.
- **Hobbies** – astronomy & astrophysics, and an introduction to *Five Equations That Changed the World* (Michael Guillen) with its five equations.
- **Mailbox** – visitors leave a message with their email and Facebook link (validated, rate-limited, honeypot spam filter).
- **Admin** (`/admin`) – sign in with `ADMIN_TOKEN` to read and triage messages, write posts, and rebuild the assistant's knowledge base.
- **AI assistant** – the round button in the corner on every page.

## Architecture

```
backend/
├── core/               shared kernel: DomainError, Validation, Tag, Markdown (no libraries)
├── platform/           technical adapters shared by modules: Db (HikariCP), Flyway, Play JSON/HTTP helpers, AdminAuth, RateLimiter
├── modules/
│   ├── media/          images stored in PostgreSQL (avatar, post covers)
│   ├── profile/        owner profile and CV
│   ├── page/           one row per site route (titles, intro text, SEO)
│   ├── projects/       GitHub projects, highlights, tags
│   ├── post/           blog posts (admin CRUD)
│   ├── mailbox/        visitor messages (admin triage)
│   ├── hobby/          hobbies and the books behind them
│   └── chatbot/        AI assistant (LangGraph4j + LangChain4j + Ollama)
└── bootstrap/          Play app: routes, composition root (AppLoader), seeding, KnowledgeSource adapter
```

Every module has the same shape:

```
domain/                 entities and value objects, no framework
application/            inbound ports (use cases), outbound ports (repositories, models), services
adapter/persistence/    PostgreSQL implementation of the outbound ports (Anorm)
adapter/http/           Play controllers: the inbound HTTP adapter
src/main/resources/db/migration/<module>/   the module's own tables and seed data
```

Modules never depend on each other. The chatbot learns about the rest of the site only through its own `KnowledgeSource` port; `bootstrap/SiteKnowledgeSource` implements it with the other modules' use cases. Editing a post re-indexes the knowledge base through a decorator in bootstrap, so the post module knows nothing about the chatbot.

### The assistant's graph

```
START → guard ─(empty / too long)→ END
          └→ route ─(greeting)→ smalltalk → END
                └→ rewrite → retrieve ─(nothing found)→ no_context → END
                                 └→ answer → END
```

- **rewrite** asks the model for a standalone English search query (handles Vietnamese questions and follow-ups).
- **retrieve** is hybrid: cosine similarity over Ollama embeddings plus PostgreSQL full-text search, merged with Reciprocal Rank Fusion; the owner's overview is always included.
- **answer** tells the model to answer only from the retrieved context, in the visitor's language, and returns the sources shown under the reply.
- If Ollama is offline, **answer** falls back to quoting the best passages, so the widget never breaks.

The graph only talks to ports (`LanguageModel`, `EmbeddingModel`, `KnowledgeStore`, `ChatHistory`); LangChain4j's Ollama classes live in `adapter/langchain`.

Database design: [docs/database.md](docs/database.md).

## Configuration (environment variables)

| Variable | Default | Meaning |
| --- | --- | --- |
| `DATABASE_URL` | `postgres://portfolio:portfolio@localhost:5432/portfolio` | PostgreSQL URL (`postgres://` or `jdbc:`) |
| `ADMIN_TOKEN` | empty (admin closed) | Bearer token for `/api/admin/*` and the `/admin` page |
| `APP_SECRET` | dev value | Play secret, set it in production |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama server |
| `OLLAMA_CHAT_MODEL` | `qwen2.5:3b` | any Ollama chat model |
| `OLLAMA_EMBEDDING_MODEL` | `nomic-embed-text` | empty = full-text search only |

## Deploy to Azure

The site runs on Azure Container Apps next to the Service Scheduler ([Keyloop-challenge-case-A](https://github.com/Buithienphuoc/Keyloop-challenge-case-A)): same resource group, Container Apps environment, container registry and PostgreSQL server (its own `portfolio` database). Each app gets its own `https://<app>.<environment>.azurecontainerapps.io` address, so nothing competes for a port.

1. In Azure Cloud Shell (Bash), after the Keyloop set-up has run once:
   ```bash
   curl -fsSL https://raw.githubusercontent.com/Buithienphuoc/my-portfolio/main/deploy/azure/setup.sh -o setup-portfolio.sh
   bash setup-portfolio.sh                    # OLLAMA_MIN_REPLICAS=1 keeps the chatbot's model warm (costs more)
   ```
2. The values it prints are already in the workflow (a repository variable of the same name overrides each). For a new Azure subscription, update them there.
3. Push to `main` or re-run the CI/CD workflow: [.github/workflows/ci-cd.yml](.github/workflows/ci-cd.yml) tests, builds both images, pushes them to the registry and rolls out `portfolio-api` then `portfolio-web`.

The chatbot's model runs in `portfolio-ollama` (CPU, scales to zero). With `WITH_OLLAMA=false` the assistant answers with the best matching passages from the site instead.

## REST API

| Method | Path | |
| --- | --- | --- |
| GET | `/api/navigation`, `/api/pages/:slug` | pages |
| GET | `/api/profile` | profile + CV |
| GET | `/api/projects?category=&tag=`, `/api/projects/:slug` | projects |
| GET | `/api/posts?tag=`, `/api/posts/:slug` | published posts |
| GET | `/api/hobbies`, `/api/books/:slug` | hobbies and books |
| POST | `/api/mailbox` | leave a message |
| POST | `/api/chat` `{ message, sessionId? }` | ask the assistant |
| GET | `/api/chat/:sessionId`, `/api/chatbot/status` | history, model status |
| GET | `/api/media/:slug` | images |
| * | `/api/admin/...` | posts CRUD, mailbox triage, page edits, media upload, re-index (Bearer token) |
