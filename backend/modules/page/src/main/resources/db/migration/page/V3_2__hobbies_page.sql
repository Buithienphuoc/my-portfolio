-- New route: /hobbies (between Logs and Mailbox in the navigation).
UPDATE page SET nav_order = 5 WHERE slug = 'mailbox';
INSERT INTO page (slug, nav_label, title, subtitle, body_md, meta_description, nav_order, show_in_nav) VALUES
('hobbies', 'Hobbies', 'Hobbies', 'Beyond the code: the sky, and the equations that explain it.',
 $$When I am not building software or AI agents, I am usually reading about the universe. Here is what I love outside work, and a book that connected it all for me.$$,
 'Phuoc Bui''s hobbies: astronomy, astrophysics and the book Five Equations That Changed the World.', 4, TRUE);
