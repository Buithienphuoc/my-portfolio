-- Seed: Phuoc's GitHub repositories. Summaries written after reading each repository's code.
INSERT INTO tag (slug, name) VALUES
 ('scala','Scala'),('java','Java'),('python','Python'),('cpp','C++'),('typescript','TypeScript'),
 ('langchain','LangChain'),('langgraph','LangGraph'),('multi-agent','Multi-agent'),('rag','RAG'),('llm','LLM'),
 ('hexagonal','Hexagonal Architecture'),('play','Play Framework'),('spring-boot','Spring Boot'),('postgresql','PostgreSQL'),
 ('react','React'),('docker','Docker'),('nlp','NLP'),('pandas','pandas'),('jupyter','Jupyter'),('search','Search algorithms'),
 ('game-ai','Game AI'),('iot','IoT'),('raspberry-pi','Raspberry Pi'),('mqtt','MQTT'),('cmake','CMake'),('thymeleaf','Thymeleaf'),
 ('mysql','MySQL'),('aws','AWS'),('ci-cd','CI/CD'),('ollama','Ollama'),('human-in-the-loop','Human-in-the-loop'),('concurrency','Concurrency')
ON CONFLICT (slug) DO NOTHING;

INSERT INTO project (slug, name, repo_full_name, repo_url, primary_language, category, context, period_label, my_role, tagline, summary_md, is_fork, is_featured, sort_order) VALUES
('mahilo', 'Mahilo (Scala) – Minor Thesis', 'Buithienphuoc/minor-thesis-mahilo', 'https://github.com/Buithienphuoc/minor-thesis-mahilo',
 'Scala', 'AI & Agents', 'RMIT Master of AI – Minor thesis', '2025 – 2026', 'Author and sole developer',
 'A multi-agent framework with experts in the loop, ported from Python to Scala 3 with Hexagonal Architecture.',
$$**Mahilo** is the framework at the heart of my minor thesis, *Agentic Expert-in-the-Loop*. The repository is a full port of the open-source Python Mahilo (v0.5.0) to **Scala 3**, rebuilt around **Hexagonal Architecture**: a pure `domain` and `application` core, and every technology plugged in as an adapter (`adapter-http`, `adapter-langchain4j`, `adapter-llm-anthropic`, `adapter-llm-openai`, `adapter-persistence-sqlite`, `adapter-remote-engine`, a `cli` and a `bootstrap` composition root).

Agents talk to each other through a message broker with queues and background delivery workers. When an agent is unsure it calls `contact_human`, so a real expert can step into the conversation; messages are signed with HMAC and every step is recorded by telemetry. Each agent can run on a different engine: the native engine, **LangGraph4j**, or a **PydanticAI** service in Python reached over REST, and each can use a different LLM (Claude, OpenAI, Gemini, or a free local model through **Ollama**).

The repository ships ready-made scenarios that run offline with a scripted "brain": a dispatcher and a plumber, a sales/marketing/product team, a **dev team** where an author and three reviewers (bugs, design, security) iterate until all approve, an interdisciplinary **research council**, and a 13-agent **novelty council** that debates whether Mahilo itself is novel enough for a Q1 journal. A web UI shows each agent in its own tab and lets you pick the model in Settings. Around 60 automated tests cover the core.

What I learned: how graph-based agent orchestration, tool calling and state management really work underneath LangChain/LangGraph, and how to keep a growing framework clean with ports and adapters.$$, FALSE, TRUE, 1),

('langgraph-langchain-scala', 'Virtual Clinic – LangChain4j + LangGraph4j in Scala', 'Buithienphuoc/LangGraphLangChainScalaExperiment', 'https://github.com/Buithienphuoc/LangGraphLangChainScalaExperiment',
 'Scala', 'AI & Agents', 'Personal research project', '2025 – 2026', 'Author',
 'A "virtual clinic" website with an AI assistant, built to learn every LangChain and LangGraph feature from Scala 3.',
$$A hands-on lab for **LangChain4j** (LLM calls, tools, memory, RAG, guardrails) and **LangGraph4j** (graph workflows, branching, subgraphs, checkpoints, human-in-the-loop), written in **Scala 3** and organized as Hexagonal Architecture: `domain` (models and ports, no libraries), `langchain` (AI adapter), `langgraph` (orchestration that only depends on domain ports) and `backend` (http4s REST API, PostgreSQL, composition root). All data is fake; it is a technical demo, not a medical product.

The conversation graph starts with a **guardrail** that detects red-flag symptoms, then a **router** that classifies intent: FAQ answered with **RAG** over clinic documents (all-MiniLM-L6-v2 embeddings run in-process through ONNX, stored in memory or **pgvector**); a **triage subgraph** that asks follow-up questions across turns until symptoms are complete; **booking** with real tool calling (`findDoctors` → `getAvailableSlots` → `proposeBooking`) that pauses with `interruptBefore` until the patient confirms; a **medication** agent that checks drug interactions and is caught by an output guardrail if it states a dose; and a SOAP summary for the doctor. Conversations are checkpointed in PostgreSQL.

The model is chosen with one variable: a hand-written `FakeChatModel` (no key needed, every node still runs), **Claude** through Anthropic, or a free local model through **Ollama**. An observation panel shows tokens, nodes visited and the graph itself, and end-to-end tests drive the whole API.$$, FALSE, TRUE, 2),

('keyloop-service-scheduler', 'Unified Service Scheduler – Keyloop Challenge', 'Buithienphuoc/Keyloop-challenge-case-A', 'https://github.com/Buithienphuoc/Keyloop-challenge-case-A',
 'Scala', 'Full-stack', 'Keyloop technical assessment – Scenario A', '2026', 'Full-stack developer and architect',
 'Car service booking that only confirms a slot when the right bay and a skilled technician are both free, with no double booking under load.',
$$A complete solution to Keyloop's Scenario A: customers book a service appointment for a vehicle at a dealership, and the booking is confirmed only if a **service bay of the right type** and a **technician with the right skill, on shift**, are both free for the whole job. Double booking is impossible, even when many people press *Book* at the same moment.

The backend is **Scala 3 + Play 3** on **PostgreSQL**, split into modules (identity, catalog, vehicles, scheduling, advisory, parts, admin, system), each with domain, application services, ports and Postgres adapters. Correctness under concurrency comes from transaction-scoped PostgreSQL advisory locks, `SELECT … FOR UPDATE` and idempotency keys; a slot is first *held* for a few minutes and a background sweeper releases expired holds. A load test fires 1,000 simultaneous requests at a real server.

Production concerns are covered: Flyway migrations, Anorm with HikariCP, an embedded PostgreSQL so `sbt run` needs no Docker, structured JSON logging, Prometheus metrics, OpenTelemetry tracing, Swagger UI, dev/prod profiles and role-based access (customer, technician, system manager). The **React** web app covers the whole journey. GitHub Actions runs unit tests, lint, Docker images and Selenium end-to-end tests against three API instances behind nginx, then deploys to Azure. A documentation pack adds a technical document, an SRS, a 33-case test specification and every UML diagram.$$, FALSE, TRUE, 3),

('movie-booking-system', 'Movie Booking System', 'TheFutureLegends/Movie-Booking-System', 'https://github.com/TheFutureLegends/Movie-Booking-System',
 'Java', 'Full-stack', 'RMIT – Software Engineering Process and Tools', '2020', 'Team Leader and Technical Architect (team of 5)',
 'A cinema booking website with Spring Boot, Thymeleaf and MySQL, shipped through CI/CD to AWS.',
$$A team project for RMIT's *Software Engineering Process and Tools* course, where I was **Team Leader and Technical Architect** of five students and coached teammates who had never used Spring.

The application is a classic layered **Spring Boot** MVC site: JPA entities (`Movie`, `Reservation`, `User`, `UserProfile`, `WishedOrder`), Spring Data repositories, service interfaces with implementations, and controllers for movies, theaters, reservations, payment, booking history and user profiles, rendered with **Thymeleaf** templates. An admin area manages movies, users and reservations. Design patterns from the architecture course show up in the code, such as an **Iterator** over user lists.

The team practiced a real delivery pipeline: **Travis CI** builds and tests with Maven, builds a **Docker** image, pushes it to Docker Hub and deploys to **AWS Elastic Beanstalk**, with the database on a remote **MySQL** server. The history shows a develop/master branching model with many contributors.$$, FALSE, FALSE, 4),

('advanced-programming-data-science', 'Job Ads NLP Pipeline', 'Buithienphuoc/AdvancedProgrammingForDataScience', 'https://github.com/Buithienphuoc/AdvancedProgrammingForDataScience',
 'Jupyter Notebook', 'Data Science', 'RMIT – Advanced Programming for Data Science', 'August 2024', 'Co-author (pair assignment)',
 'Pre-processing and feature engineering for classifying job advertisements into four industries.',
$$A pair assignment (*Milestone I: Natural Language Processing*) built in **Python** notebooks with **pandas** and regular expressions. The dataset is a collection of job advertisements in four folders: Accounting & Finance, Engineering, Healthcare & Nursing, and Sales.

**Task 1** loads every `Job_*.txt` file into a DataFrame (title, web index, company, description, category) and runs a full text-cleaning pipeline: strip special characters, tokenize with the required regex `[a-zA-Z]+(?:[-'][a-zA-Z]+)?`, lowercase, drop words shorter than two letters, remove stop words, remove words that appear only once in the whole collection (term frequency) and remove the 50 most common words by document frequency. It then saves the vocabulary (`vocab.txt`) and the cleaned corpus.

**Task 2** reloads the vocabulary and turns each advertisement into a sparse **count vector** (`count_vectors.txt`), the feature representation for **Task 3**, where classification models compare which representation predicts the job category best.$$, FALSE, FALSE, 5),

('berkeley-ai-pacman', 'Berkeley AI – Pac-Man Projects', 'Buithienphuoc/Berkeley-AI-Pacman', 'https://github.com/Buithienphuoc/Berkeley-AI-Pacman',
 'Python', 'AI & Agents', 'RMIT Master of AI – Basic AI Math (study reference)', '2023 – 2024', 'Studied and experimented (fork)',
 'Classic search and adversarial agents for Pac-Man from UC Berkeley CS188.',
$$A fork of an open-source set of solutions to the **UC Berkeley CS188 Pac-Man projects**, which I used as a study reference for the *Basic AI Math* course of my Master of AI.

**Project 1 – Search** implements graph search in `search.py`: depth-first, breadth-first, uniform-cost and **A\***. `searchAgents.py` defines search problems on top of it: the *corners problem* with an admissible, consistent heuristic, the *food search problem* with a food heuristic, and a greedy closest-dot agent.

**Project 2 – Multi-agent** (`multiAgents.py`) plays against ghosts: a reflex agent with a hand-made evaluation (distance to food, danger from ghosts), **Minimax**, **Alpha-Beta pruning** and **Expectimax** agents searching to a configurable depth, plus a better evaluation function. Every project runs with Berkeley's `autograder.py`.$$, TRUE, FALSE, 6),

('iot-pingpong', 'IoT Ping Pong over MQTT', 'Buithienphuoc/IoT_PingPong_publish', 'https://github.com/Buithienphuoc/IoT_PingPong_publish',
 'Python', 'IoT', 'RMIT Technology Day showcase', 'August 2019', 'Co-developer (team of 3)',
 'A ping pong game played across two Raspberry Pi Sense HATs, with the ball passed over MQTT.',
$$Built with Nguyen Anh Minh and Nguyen Phuoc Duy Trung as our showcase for **RMIT Technology Day 2019**, where I introduced Raspberry Pi to visiting high-school students.

Each **Raspberry Pi** with a **Sense HAT** shows half of the table on its 8×8 LED matrix. The player moves a three-pixel bat with the joystick; the ball bounces off the walls. When the ball leaves one board, its position and velocity are published over **MQTT** (Eclipse Paho, public broker `test.mosquitto.org`) and the other Pi picks it up and continues the rally. A miss sends a `win` message so both screens show *Win* or *Lose*. This repository is the publisher side; a cron entry starts it when the Pi boots.$$, FALSE, FALSE, 7),

('sed-learn-cpp', 'SED Learn C++', 'Buithienphuoc/SEDLearnCpp', 'https://github.com/Buithienphuoc/SEDLearnCpp',
 'C++', 'Foundations', 'RMIT – Software Engineering Design (C++)', '2020', 'Author',
 'Weekly C++ exercises in a small menu-driven console program.',
$$My repository for learning **C++** with friends during the Software Engineering Design course, built with **CMake** in CLion.

`main.cpp` greets the user and offers a menu that runs each week's exercise. Week 1–2 tasks live in header-only runner classes: **Task 1** validates a hexadecimal number between 0x00 and 0xFF and converts it to decimal; **Task 2** reads an 8-bit binary string, checks its length and converts it to decimal. Another exercise validates command-line arguments as integers, builds a dynamically allocated array and prints it. Small, but it is where I practiced input validation, `std::string` handling, number bases and manual memory management.$$, FALSE, FALSE, 8);

INSERT INTO project_highlight (project_id, text, sort_order)
SELECT p.id, h.text, h.ord FROM project p
JOIN (VALUES
 ('mahilo', 'Scala 3 port of Mahilo v0.5.0 with Hexagonal Architecture (11 modules)', 1),
 ('mahilo', 'Engines: native, LangGraph4j, PydanticAI over REST', 2),
 ('mahilo', 'Human expert in the loop via contact_human, HMAC-signed messages, telemetry', 3),
 ('mahilo', 'Claude, OpenAI, Gemini or free Ollama models per agent', 4),
 ('mahilo', '13-agent novelty council, dev-team review and research council scenarios', 5),
 ('langgraph-langchain-scala', 'Router + triage subgraph + booking with interruptBefore', 1),
 ('langgraph-langchain-scala', 'RAG with ONNX embeddings and pgvector', 2),
 ('langgraph-langchain-scala', 'Input/output guardrails and drug-interaction tool', 3),
 ('langgraph-langchain-scala', 'Fake, Claude or Ollama model switched by one variable', 4),
 ('keyloop-service-scheduler', 'No double booking: advisory locks, FOR UPDATE, idempotency keys', 1),
 ('keyloop-service-scheduler', 'Load test: 1,000 simultaneous booking requests', 2),
 ('keyloop-service-scheduler', 'Prometheus, OpenTelemetry, Swagger, Flyway, embedded PostgreSQL', 3),
 ('keyloop-service-scheduler', 'CI/CD with Selenium e2e and Azure deployment', 4),
 ('movie-booking-system', 'Led a team of 5 as Technical Architect', 1),
 ('movie-booking-system', 'Travis CI → Docker Hub → AWS Elastic Beanstalk', 2),
 ('advanced-programming-data-science', 'Regex tokenization, stop words, TF/DF filtering', 1),
 ('advanced-programming-data-science', 'Vocabulary and count-vector features', 2),
 ('berkeley-ai-pacman', 'DFS, BFS, UCS, A* with custom heuristics', 1),
 ('berkeley-ai-pacman', 'Minimax, Alpha-Beta, Expectimax agents', 2),
 ('iot-pingpong', 'Two Raspberry Pis sharing one game over MQTT', 1),
 ('sed-learn-cpp', 'Number base conversion and input validation', 1)
) AS h(slug, text, ord) ON h.slug = p.slug;

INSERT INTO project_tag (project_id, tag_id)
SELECT p.id, t.id FROM project p
JOIN (VALUES
 ('mahilo','scala'),('mahilo','langgraph'),('mahilo','langchain'),('mahilo','multi-agent'),('mahilo','human-in-the-loop'),('mahilo','hexagonal'),('mahilo','llm'),('mahilo','ollama'),
 ('langgraph-langchain-scala','scala'),('langgraph-langchain-scala','langchain'),('langgraph-langchain-scala','langgraph'),('langgraph-langchain-scala','rag'),('langgraph-langchain-scala','llm'),('langgraph-langchain-scala','hexagonal'),('langgraph-langchain-scala','postgresql'),('langgraph-langchain-scala','ollama'),
 ('keyloop-service-scheduler','scala'),('keyloop-service-scheduler','play'),('keyloop-service-scheduler','postgresql'),('keyloop-service-scheduler','react'),('keyloop-service-scheduler','typescript'),('keyloop-service-scheduler','docker'),('keyloop-service-scheduler','concurrency'),('keyloop-service-scheduler','ci-cd'),
 ('movie-booking-system','java'),('movie-booking-system','spring-boot'),('movie-booking-system','thymeleaf'),('movie-booking-system','mysql'),('movie-booking-system','docker'),('movie-booking-system','aws'),('movie-booking-system','ci-cd'),
 ('advanced-programming-data-science','python'),('advanced-programming-data-science','nlp'),('advanced-programming-data-science','pandas'),('advanced-programming-data-science','jupyter'),
 ('berkeley-ai-pacman','python'),('berkeley-ai-pacman','search'),('berkeley-ai-pacman','game-ai'),
 ('iot-pingpong','python'),('iot-pingpong','iot'),('iot-pingpong','raspberry-pi'),('iot-pingpong','mqtt'),
 ('sed-learn-cpp','cpp'),('sed-learn-cpp','cmake')
) AS x(slug, tag) ON x.slug = p.slug
JOIN tag t ON t.slug = x.tag;
