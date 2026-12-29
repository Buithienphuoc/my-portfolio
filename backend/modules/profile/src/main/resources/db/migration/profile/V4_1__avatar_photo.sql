-- New avatar photo. It has its own media slug because seeding never overwrites a stored image.
UPDATE profile SET avatar_slug = 'avatar-presenting', updated_at = now() WHERE id = 1;
