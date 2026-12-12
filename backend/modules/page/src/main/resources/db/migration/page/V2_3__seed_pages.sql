-- Seed: one row per route of the site.
INSERT INTO page (slug, nav_label, title, subtitle, body_md, meta_description, nav_order, show_in_nav) VALUES
('home', 'Home', 'Phuoc Bui', 'Enter the grid.',
 $$Welcome to my corner of the grid. Here you will find who I am, what I have built and the research I care about. Ask my AI assistant anything about me, or leave a message in the mailbox.$$,
 'Phuoc Bui – Java software engineer and RMIT Master of Artificial Intelligence. Portfolio, projects and blog.', 1, TRUE),
('projects', 'Projects', 'My Projects', 'Programs I have written, from C++ exercises to multi-agent frameworks.',
 $$Each card below is a GitHub repository. The summaries were written after reading the code of each repository: what it does, how it is built and what I took away from it.$$,
 'Projects by Phuoc Bui: multi-agent AI, LangGraph, Scala, Spring Boot, IoT and more.', 2, TRUE),
('posts', 'Logs', 'Grid Logs', 'Notes and articles.',
 $$Short articles about the things I am building and learning.$$,
 'Articles by Phuoc Bui on AI agents, Scala and software architecture.', 3, TRUE),
('mailbox', 'Mailbox', 'Mailbox', 'Send a transmission.',
 $$Leave me a message together with your email and Facebook link, and I will get back to you.$$,
 'Leave Phuoc Bui a message.', 4, TRUE);
