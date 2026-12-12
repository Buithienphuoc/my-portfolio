-- Seed: Phuoc Bui's profile and CV (source: Phuoc_Bui_CV, March 2026).
INSERT INTO profile (id, full_name, headline, tagline, location, email, github_url, linkedin_url, avatar_slug, summary_md)
VALUES (1, 'Phuoc Bui', 'Java Software Engineer · Master of Artificial Intelligence · Multi-Agent Systems',
 'Building reliable backends, AI agents, and the bridge between them.',
 'Ho Chi Minh City, Vietnam', 'tphuoc1998@gmail.com', 'https://github.com/Buithienphuoc', 'https://www.linkedin.com/in/phuocbui-077018186',
 'avatar',
$$I am a Java software engineer with **more than four years at Bosch Global Software Technologies Vietnam**, where I work on Spring-based backends, software architecture design and containerized deployment.

I hold a **Master of Artificial Intelligence** and a **Bachelor of Information Technology** from **RMIT University Vietnam**. My minor thesis researched LangChain and LangGraph to build **Mahilo**, a multi-agent framework that keeps human experts in the loop, implemented in Scala.

I solve problems independently, work with Product Owners in Germany and Austria, communicate well with stakeholders, and enjoy helping, listening and learning.$$);

INSERT INTO profile_goal (text, sort_order) VALUES
 ('Build AI agents and GenAI tools that improve engineering productivity.', 1),
 ('Develop full-stack web applications that integrate AI models.', 2),
 ('Turn the research my organization and I produce into complete, working products.', 3);

-- ---------------------------------------------------------------------------------- experience
INSERT INTO experience (id, kind, organization, role, location, period_label, start_date, end_date, summary_md, sort_order) VALUES
(1, 'WORK', 'Bosch Global Software Technologies Vietnam', 'Java Software Developer', 'Ho Chi Minh City, Vietnam', 'March 2021 – Present', '2021-03-01', NULL,
$$- **Architecture & delivery:** kick-start new software projects, from architecture design to implementation.
- **Backend:** more than three years of hands-on work with the Spring framework (Spring Boot, Spring Batch).
- **Deployment:** ship applications with Docker and Podman.
- **Tooling:** develop and maintain Eclipse plugin projects; front-end components with Sencha ExtJS and XEditor.
- **Version control:** more than five years with Rational Team Concert (ALM RTC).
- **Support & communication:** hotline tickets, negotiation and presentation with stakeholders.
- **User base of my applications:** DocuNG 1,000–5,000 · Lean Authoring 2,000–10,000 · Delivery Note Generator 200–1,000 · Codex Analysis Tool 100–500 · Mixing 2.x 50–300 · Errata Report Tool 20–100.$$, 1),
(2, 'WORK', 'NFQ Asia – Lemon Swan Project', 'Back End Developer', 'Ho Chi Minh City, Vietnam', 'September 2019 – December 2019', '2019-09-01', '2019-12-31',
$$- Developed web back-end features with the Symfony (PHP) framework in a Scrum team.
- Took part in the full Scrum cycle: daily meetings, two-week sprint planning, grooming, product demos and retrospectives.
- Analyzed an existing website's process and produced use case and activity diagrams for a real project.
- Practiced database management and collaborated with the team through Slack.$$, 2),
(3, 'LEADERSHIP', 'RMIT Developer Club', 'Co-Founder; Vice President', 'RMIT University Vietnam', 'September 2020 – August 2021', '2020-09-01', '2021-08-31',
$$Co-founded a student developer club at RMIT University Vietnam and served as its Vice President (September 2020 – May 2021).$$, 3),
(4, 'LEADERSHIP', 'RMIT University Vietnam – Technology Day', 'Workshop Facilitator', 'Ho Chi Minh City, Vietnam', 'August 2019', '2019-08-01', '2019-08-31',
$$Ran a showcase introducing Raspberry Pi to high-school students visiting the university on Technology Day (the IoT Ping Pong project).$$, 4),
(5, 'ADDITIONAL', 'Circle K Vietnam', 'Part-time Staff', 'Ho Chi Minh City, Vietnam', 'March 2019 – May 2019', '2019-03-01', '2019-05-31',
$$Customer service, translating for foreign customers, coaching new staff and covering extra shifts during staff shortages.$$, 5);
SELECT setval('experience_id_seq', 5);

INSERT INTO experience_item (experience_id, title, detail_md, sort_order) VALUES
(1, 'Errata Report Tool – Use Case 2 (Kick-start, Development and Team Lead) · 2023–present',
 $$20–100 users. Hexagonal Architecture with Spring Batch. Working directly with the Product Owner in Germany: requirement and business analysis, delivering the full scope, debating and defending ideas, negotiation, self-management, working independently.$$, 1),
(1, 'Errata Report Tool – Use Case 1 (Kick-start and Development) · 2023–present',
 $$20–100 users. Working directly with the Product Owner in Germany: requirement and business analysis, delivering complete requirements, problem solving and working independently.$$, 2),
(1, 'Mixing 3.x (Development) · 2023–present',
 $$Collaborating with the SAP team to build a new standalone application that replaces R3, as part of the upgrade to S/4HANA.$$, 3),
(1, 'Mixing 2.x (Maintenance) · 2023–present',
 $$50–300 users. Collaborating with HcP Plants and Bosch Digital; hotline tickets, bug fixes and new requirements.$$, 4),
(1, 'Codex Analysis Tool (Maintenance) · 2021–2023',
 $$100–500 users on EHB Navigator. Collaborating with ETAS engineers; solo squad working directly with the Product Owner in Austria, who gave good feedback.$$, 5),
(1, 'Delivery Note Generator (Maintenance) · 2021–2023',
 $$200–1,000 users. Solo squad; Java 11, Eclipse plugins and the ALM-RTC API.$$, 6),
(1, 'Software Web Analyzer (Support) · 2021–2023',
 $$Full-stack work with Angular (TypeScript) and Spring Boot; teamwork and mentoring interns.$$, 7),
(1, 'Lean Authoring – LEA Project (Support) · 2021–2023',
 $$2,000–10,000 users. Sencha ExtJS; hotline tickets, bug fixes and new requirements.$$, 8);

-- ----------------------------------------------------------------------------------- education
INSERT INTO education (institution, degree, period_label, start_year, end_year, details_md, sort_order) VALUES
('RMIT University Vietnam', 'Master of Artificial Intelligence', 'October 2023 – 2026', 2023, 2026,
$$- **Minor thesis – Agentic Expert-in-the-Loop: Mahilo, a Multi-Agent Framework.** Researched LangChain and LangGraph to design and build Mahilo; studied LLM agent orchestration, graph-based agent workflows, tool calling and state management; designed multi-agent workflows that keep human experts in the loop; implemented the framework in Scala, working one-on-one with my professor (publication in progress).
- **Deep Learning:** the mathematics behind Keras and TensorFlow; CNN, RNN, LSTM and Transformer models.
- **Machine Learning:** soccer result prediction with XGBoost and Random Forest; MLOps deployment on Railway; data engineering.
- **Basic AI Math:** first-order logic, UC Berkeley Pac-Man problems, reinforcement learning to get Pac-Man the highest score.$$, 1),
('RMIT University Vietnam', 'Bachelor of Information Technology', '2016 – 2021', 2016, 2021,
$$- **Capstone Project 2020:** a website with an NLP chatbot (Django back end, ReactJS front end), coded without AI assistants.
- **Software Architecture Design and Implementation:** Spring core (AOP, Dependency Injection, Inversion of Control), Spring Boot MVC, design patterns.
- **Software Engineering Process and Tools:** built a Movie Booking website with Spring Boot as Team Leader and Technical Architect of a five-person team, coaching teammates new to Spring.$$, 2);

-- -------------------------------------------------------------------------------------- skills
INSERT INTO skill_category (id, name, sort_order) VALUES
 (1, 'Programming & frameworks', 1), (2, 'AI & data', 2), (3, 'Tools & deployment', 3), (4, 'Practices', 4);
SELECT setval('skill_category_id_seq', 4);

INSERT INTO skill (category_id, name, sort_order)
SELECT 1, s, ord FROM unnest(ARRAY['Java','Scala','Python','Spring Boot','Spring Batch','Play Framework','JavaScript','TypeScript','Angular','ReactJS','Django','Sencha ExtJS','XEditor','Symfony (PHP)','C++']) WITH ORDINALITY AS t(s, ord);
INSERT INTO skill (category_id, name, sort_order)
SELECT 2, s, ord FROM unnest(ARRAY['LangChain','LangGraph','Multi-agent systems','RAG','XGBoost','Random Forest','Keras','TensorFlow','CNN / RNN / LSTM','Transformers','NLP chatbots','Data engineering']) WITH ORDINALITY AS t(s, ord);
INSERT INTO skill (category_id, name, sort_order)
SELECT 3, s, ord FROM unnest(ARRAY['Docker','Podman','PostgreSQL','Railway','Eclipse plugin development','Rational Team Concert (ALM RTC)','Git & GitHub Actions','Slack']) WITH ORDINALITY AS t(s, ord);
INSERT INTO skill (category_id, name, sort_order)
SELECT 4, s, ord FROM unnest(ARRAY['Hexagonal Architecture','Software & solution architecture','MLOps','Scrum','UML (use case, activity diagrams)','Database management']) WITH ORDINALITY AS t(s, ord);
