-- Seed: Phuoc's interest in astronomy and astrophysics, and the book "Five Equations That Changed the World".
INSERT INTO hobby (slug, name, icon, tagline, body_md, sort_order) VALUES
('astronomy', 'Astronomy & Astrophysics', 'orbit',
 'Looking up: stars, galaxies and the physics that makes them shine.',
$$Away from the keyboard, my favourite subject is the sky. **Astronomy** asks what is out there; **astrophysics** asks *why* it behaves the way it does, using the same laws of physics we test on Earth.

What fascinates me most:

- **How stars live and die** – a star is a balance between gravity pulling inward and the energy of nuclear fusion pushing outward. When the fuel runs out, the balance breaks and the star becomes a white dwarf, a neutron star or a black hole.
- **Gravity at every scale** – the same law that drops an apple keeps the Moon in orbit, shapes galaxies and bends light around massive objects.
- **Cosmology** – the expanding universe, the afterglow of the Big Bang, and the open questions of dark matter and dark energy.
- **Mathematics as a telescope** – a few lines of equations can predict things no one has seen yet, from new planets to gravitational waves.

That last point is also why I enjoy AI and software: in both fields, a compact model of the world can explain far more than it looks like it should.$$, 1);

INSERT INTO book (slug, hobby_id, title, subtitle, author, published_year, local_title, summary_md, takeaway_md, sort_order)
SELECT 'five-equations-that-changed-the-world', h.id,
 'Five Equations That Changed the World', 'The Power and Poetry of Mathematics', 'Michael Guillen', 1995,
 '5 phương trình thay đổi thế giới',
$$*Five Equations That Changed the World* by **Michael Guillen** – a physicist and mathematician who taught at Harvard and later became a well-known science journalist – tells the stories behind five equations that reshaped science, technology and the way we see the universe.

Each chapter follows the same arc: the life and times of the person behind the equation, the problem they were trying to solve, the moment the idea came together, and the world that changed because of it. Guillen keeps the mathematics light and the storytelling rich, so the book works for anyone curious about science, not only for physicists. Its subtitle, *The Power and Poetry of Mathematics*, sums up the message: equations are not dry formulas, they are some of the most creative and consequential ideas humans have ever had.

The five equations run from the 17th to the 20th century, and together they cover gravity, fluids, electricity, heat and energy – the foundations of modern physics and engineering.$$,
$$Reading it as someone who loves astrophysics, I noticed how much of the sky these five equations explain. **Newton's gravitation** describes every orbit, from satellites to galaxies. **Einstein's E = mc²** is why stars shine: the Sun turns about four million tonnes of mass into energy every second. And the **second law of thermodynamics** gives the universe its arrow of time.

The other lesson is about people. Every equation in the book came from someone who was curious, stubborn and often doubted. That is a good reminder when I am stuck on a hard research or engineering problem.$$, 1
FROM hobby h WHERE h.slug = 'astronomy';

INSERT INTO book_highlight (book_id, label, formula, person, detail_md, sort_order)
SELECT b.id, x.label, x.formula, x.person, x.detail, x.ord FROM book b
JOIN (VALUES
 ('Universal gravitation', 'F = G·m₁·m₂ / r²', 'Isaac Newton',
  $$The force between two masses grows with their masses and weakens with the square of the distance. One law for falling apples, the Moon, the planets – and, three centuries later, for planning the trajectories that took people to the Moon.$$, 1),
 ('Hydrodynamic pressure', 'P + ½ρv² = constant', 'Daniel Bernoulli',
  $$In a moving fluid, faster flow means lower pressure. Bernoulli's principle helps explain how air flowing over a wing contributes to lift, and it is the starting point of the science of flight.$$, 2),
 ('Electromagnetic induction', 'ε = −dΦ/dt', 'Michael Faraday',
  $$A changing magnetic field creates an electric current. Faraday's discovery is the principle behind electric generators and transformers – in other words, behind almost every power plant and the electrified world we live in.$$, 3),
 ('Second law of thermodynamics', 'ΔS ≥ 0', 'Rudolf Clausius',
  $$In an isolated system, entropy – roughly, disorder – never decreases. Born from the study of steam engines, it limits the efficiency of every engine and gives time its direction, from a cooling cup of coffee to the fate of the universe.$$, 4),
 ('Mass–energy equivalence', 'E = mc²', 'Albert Einstein',
  $$Mass and energy are two forms of the same thing, linked by the speed of light squared. A tiny amount of mass holds an enormous amount of energy: this is what powers the stars, nuclear reactors and, tragically, nuclear weapons.$$, 5)
) AS x(label, formula, person, detail, ord) ON b.slug = 'five-equations-that-changed-the-world';
