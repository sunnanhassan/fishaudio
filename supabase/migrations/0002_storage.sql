-- Public bucket for generated audio (written by Edge Functions via service role)
insert into storage.buckets (id, name, public)
values ('audio', 'audio', true)
on conflict (id) do nothing;
