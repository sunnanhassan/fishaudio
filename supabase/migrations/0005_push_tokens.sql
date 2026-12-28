-- =====================================================================
-- 0005: device push tokens (Firebase Cloud Messaging)
-- =====================================================================
create table if not exists public.push_tokens (
  token text primary key,
  user_id uuid not null references public.profiles (id) on delete cascade,
  platform text not null default 'android' check (platform in ('android', 'ios', 'web')),
  updated_at timestamptz not null default now()
);

create index if not exists push_tokens_user_idx on public.push_tokens (user_id);

alter table public.push_tokens enable row level security;

-- A user registers and refreshes only their own device tokens. Sending happens server-side
-- with the service role, which bypasses RLS.
create policy "push_tokens_select_own" on public.push_tokens for select using (auth.uid() = user_id);
create policy "push_tokens_insert_own" on public.push_tokens for insert with check (auth.uid() = user_id);
create policy "push_tokens_update_own" on public.push_tokens for update
  using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "push_tokens_delete_own" on public.push_tokens for delete using (auth.uid() = user_id);

create or replace function public.touch_push_token() returns trigger
language plpgsql as $$
begin
  new.updated_at := now();
  return new;
end;
$$;

create trigger push_tokens_touch before update on public.push_tokens
  for each row execute procedure public.touch_push_token();
