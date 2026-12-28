-- =====================================================================
-- 0004: close client write holes, private cloned voices, library rename/delete
-- =====================================================================

-- Profiles hold credits and premium; only SECURITY DEFINER functions and the
-- signup trigger may write them. Previously a user could PATCH their own credits.
drop policy if exists "profiles_insert_own" on public.profiles;
drop policy if exists "profiles_update_own" on public.profiles;

-- Jobs are created and progressed only by Edge Functions (service role).
-- Clients may rename (title only) and delete their own jobs.
alter table public.jobs add column if not exists title text;
drop policy if exists "jobs_insert_own" on public.jobs;
drop policy if exists "jobs_update_own" on public.jobs;
revoke insert, update on public.jobs from anon, authenticated;
grant update (title) on public.jobs to authenticated;
create policy "jobs_update_title_own" on public.jobs for update
  using (auth.uid() = user_id) with check (auth.uid() = user_id);
create policy "jobs_delete_own" on public.jobs for delete using (auth.uid() = user_id);

-- Cloned voices belong to the user who cloned them; catalog voices have no owner.
alter table public.voices add column if not exists owner_id uuid references public.profiles (id) on delete cascade;
drop policy if exists "voices_select_auth" on public.voices;
create policy "voices_select_catalog_or_own" on public.voices for select
  using (auth.role() = 'authenticated' and (owner_id is null or owner_id = auth.uid()));

-- Library and Credits screens read these; keep them fast.
create index if not exists voices_owner_idx on public.voices (owner_id) where owner_id is not null;

-- Credit functions are SECURITY DEFINER and take any user id, so a signed-in user could call
-- e.g. rpc/grant_credits for themselves. Postgres grants EXECUTE to PUBLIC by default; only the
-- Edge Functions (service role) may call these.
revoke execute on function public.deduct_credits(uuid, int, text) from public, anon, authenticated;
revoke execute on function public.refund_credits(uuid, int, text) from public, anon, authenticated;
revoke execute on function public.grant_credits(uuid, int, text) from public, anon, authenticated;
revoke execute on function public.claim_reward_ad(uuid) from public, anon, authenticated;
grant execute on function public.deduct_credits(uuid, int, text) to service_role;
grant execute on function public.refund_credits(uuid, int, text) to service_role;
grant execute on function public.grant_credits(uuid, int, text) to service_role;
grant execute on function public.claim_reward_ad(uuid) to service_role;
