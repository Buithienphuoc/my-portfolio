-- Awards and recognitions, each with an optional photo.
CREATE TABLE award (
    id            BIGSERIAL PRIMARY KEY,
    title         VARCHAR(200) NOT NULL,
    issuer        VARCHAR(160) NOT NULL,
    period_label  VARCHAR(80)  NOT NULL,                 -- "2021 – 2026"
    details_md    TEXT NOT NULL DEFAULT '',
    image_slug    VARCHAR(120),                          -- media_asset.slug (media module)
    image_alt     VARCHAR(300),
    sort_order    INTEGER NOT NULL DEFAULT 0
);

INSERT INTO award (title, issuer, period_label, details_md, image_slug, image_alt, sort_order) VALUES
('Milestone Merit Award – 5 Years of Dedication', 'Bosch Global Software Technologies', '2021 – 2026',
$$Presented by Bosch in recognition of **five years of dedication**, from 2021 to 2026.$$,
'bosch-milestone-award',
'Bosch Milestone Merit Award: a glass plaque on a wooden base engraved with the name Bùi Thiên Phước, 5 Years of Dedication, 2021 - 2026', 1);
