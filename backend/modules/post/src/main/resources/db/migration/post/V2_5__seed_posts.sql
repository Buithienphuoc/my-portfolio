-- Seed: first articles.
INSERT INTO tag (slug, name) VALUES ('portfolio','Portfolio'),('architecture','Architecture'),('langgraph','LangGraph'),('multi-agent','Multi-agent'),('scala','Scala'),('ollama','Ollama'),('rag','RAG'),('hexagonal','Hexagonal Architecture')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO post (slug, title, excerpt, body_md, status, published_at) VALUES
('how-this-site-is-built', 'How this site is built',
 'Angular, Play Framework in Scala, PostgreSQL, Hexagonal Architecture and a LangGraph chatbot running on a free Ollama model.',
$$This portfolio is a small system of its own.

## The stack
- **Frontend:** Angular, with a neon grid theme.
- **Backend:** Play Framework in Scala 3, organized as **Hexagonal Architecture**: a shared `core`, one sbt module per domain (profile, pages, projects, posts, mailbox, media) and a separate **chatbot** module. A `bootstrap` module is the only place that wires adapters to ports.
- **Database:** PostgreSQL. Every page, project summary and article you read here is a row in the database, and so is my avatar.

## The assistant
The chat button in the corner talks to a graph built with **LangGraph4j**, using **LangChain4j** to call a free model served by **Ollama**. Each question goes through these nodes:

1. **guard** – rejects empty or oversized input.
2. **route** – decides whether the question is small talk or about me.
3. **retrieve** – finds the most relevant pieces of the knowledge base (embeddings from Ollama, with PostgreSQL full-text search as a fallback).
4. **answer** – asks the model to answer *only* from those pieces and to cite them.

The knowledge base is rebuilt from the database when the server starts, so when I add a project or a post, the assistant knows about it.$$,
 'PUBLISHED', '2026-12-12 09:00:00+07'),
('why-experts-in-the-loop', 'Why multi-agent systems need experts in the loop',
 'The idea behind my minor thesis, Mahilo: let agents collaborate, but let a human expert step in when it matters.',
$$Large language model agents are good at drafting, searching and coordinating, but they are confidently wrong often enough that nobody should let them run a plumbing company, a code review or a research plan alone.

My minor thesis, **Agentic Expert-in-the-Loop: Mahilo, a Multi-Agent Framework**, explores a simple rule: *agents collaborate with each other by default, and call a human expert when they are unsure*. In Mahilo every agent has a `contact_human` tool. The framework routes the conversation to the right person, keeps the state of the graph while it waits, and resumes when the expert answers.

Building it in Scala with Hexagonal Architecture forced me to separate what an agent *is* (domain), how agents talk (application ports) and which LLM or engine runs it (adapters: native, LangGraph4j, PydanticAI). That separation is what lets one scenario mix Claude, Gemini and a local Ollama model in the same team.

You can read the code in the [Mahilo repository](https://github.com/Buithienphuoc/minor-thesis-mahilo) and see it summarized on the Projects page.$$,
 'PUBLISHED', '2026-12-10 20:00:00+07');

INSERT INTO post_tag (post_id, tag_id)
SELECT p.id, t.id FROM post p JOIN (VALUES
 ('how-this-site-is-built','portfolio'),('how-this-site-is-built','architecture'),('how-this-site-is-built','langgraph'),('how-this-site-is-built','ollama'),('how-this-site-is-built','rag'),('how-this-site-is-built','hexagonal'),
 ('why-experts-in-the-loop','multi-agent'),('why-experts-in-the-loop','langgraph'),('why-experts-in-the-loop','scala')
) AS x(slug, tag) ON x.slug = p.slug JOIN tag t ON t.slug = x.tag;
