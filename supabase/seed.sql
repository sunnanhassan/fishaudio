-- Placeholder voice catalog (generic voices, NOT celebrity likenesses).
-- Real voices get a `fish_model_id` from Fish Audio's /model endpoint (see clone function).
insert into public.voices (type, name, language, category, gender, popularity, is_active, searchable_text)
values
  ('tts', 'Nova (Female)', 'en', 'general', 'female', 100, true, 'nova female english general'),
  ('tts', 'Orion (Male)', 'en', 'general', 'male', 90, true, 'orion male english general'),
  ('tts', 'Aria (Female)', 'en', 'narration', 'female', 80, true, 'aria female narration'),
  ('tts', 'Echo (Male)', 'en', 'narration', 'male', 70, true, 'echo male narration')
on conflict do nothing;

-- Default remote-config rows
insert into public.app_config (key, title, message, cancelable, confirm_text, dismiss_text, action, enabled)
values
  ('welcome', 'Welcome', 'Clone voices and turn text into speech.', true, 'Get started', null, null, true),
  ('force_update', 'Update available', 'Please update to continue.', false, 'Update', null, 'open_store', false)
on conflict (key) do nothing;
