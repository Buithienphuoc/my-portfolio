-- A still wider crop of the avatar photo, under its own media slug because seeding never overwrites a stored image.
UPDATE profile SET avatar_slug = 'avatar-presenting-wider', updated_at = now() WHERE id = 1;
