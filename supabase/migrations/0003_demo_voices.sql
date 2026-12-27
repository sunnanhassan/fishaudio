-- Fictional demo celebrity-style voices (no real-person likenesses).
-- `notes` holds the short role label shown on voice cards.
insert into public.voices (type, name, language, category, gender, popularity, is_active, notes, searchable_text)
values
  ('celebrity', 'Captain Viral', 'en', 'character', 'male', 100, true, 'Viral / Meme', 'captain viral meme character'),
  ('celebrity', 'Nova Tech', 'en', 'actor', 'male', 95, true, 'Tech & Visionary', 'nova tech visionary actor'),
  ('celebrity', 'Morgan Echo', 'en', 'actor', 'male', 90, true, 'Deep Narrator', 'morgan echo narrator actor'),
  ('celebrity', 'Stella Wave', 'en', 'musician', 'female', 85, true, 'Pop Star', 'stella wave pop musician'),
  ('celebrity', 'Rex Rhythm', 'en', 'musician', 'male', 80, true, 'Rapper', 'rex rhythm rapper musician'),
  ('celebrity', 'Senator Gray', 'en', 'politician', 'male', 70, true, 'Statesman', 'senator gray politician'),
  ('celebrity', 'Blaze Striker', 'en', 'athlete', 'male', 75, true, 'Footballer', 'blaze striker athlete'),
  ('celebrity', 'Sun Warrior', 'en', 'character', 'male', 65, true, 'Anime Hero', 'sun warrior anime character');
