-- =====================================================================
-- 0001_init.sql — Speech AI (Fish Audio) backend schema
-- =====================================================================
create extension if not exists "pgcrypto";

-- ---------------------------------------------------------------------
-- profiles: one row per Supabase auth user
-- ---------------------------------------------------------------------
create table if not exists public.profiles (
  id uuid primary key references auth.users (id) on delete cascade,
  email text,
  premium boolean not null default false,
  credits int not null default 0,
  used_credits int not null default 0,
  credit_limit int not null default 0,
  reset_days int not null default 7,
  rc_app_user_id text,
  last_reset_at timestamptz,
  next_reset_at timestamptz,
  created_at timestamptz not null default now()
);

create table if not exists public.voices (
  id bigint generated always as identity primary key,
  type text not null check (type in ('celebrity', 'tts')),
  name text not null,
  language text,
  category text,
  gender text,
  image_url text,
  sample_audio_path text,
  fish_model_id text,
  sm_id text,
  popularity int not null default 0,
  is_active boolean not null default true,
  searchable_text text,
  notes text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.jobs (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references public.profiles (id) on delete cascade,
  voice_id bigint references public.voices (id) on delete set null,
  type text not null check (type in ('tts', 'clone')),
  transcript text,
  tags text[] not null default '{}',
  status text not null default 'queued'
    check (status in ('queued', 'processing', 'completed', 'failed')),
  audio_url text,
  error text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create table if not exists public.credit_transactions (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles (id) on delete cascade,
  delta int not null,
  reason text not null,
  meta jsonb not null default '{}'::jsonb,
  created_at timestamptz not null default now()
);

create table if not exists public.reward_ad_claims (
  id bigint generated always as identity primary key,
  user_id uuid not null references public.profiles (id) on delete cascade,
  credits_granted int not null,
  cooldown_seconds int not null,
  next_available_at timestamptz not null,
  created_at timestamptz not null default now()
);

create table if not exists public.app_config (
  key text primary key,
  title text,
  message text,
  cancelable boolean,
  confirm_text text,
  dismiss_text text,
  action text,
  version text,
  enabled boolean not null default true,
  updated_at timestamptz not null default now()
);

create table if not exists public.premium_sync_log (
  id bigint generated always as identity primary key,
  rc_app_user_id text,
  event text,
  is_premium boolean,
  created_at timestamptz not null default now()
);

create index if not exists jobs_user_idx on public.jobs (user_id, created_at desc);
create index if not exists ct_user_idx on public.credit_transactions (user_id, created_at desc);

-- ---------------------------------------------------------------------
-- Row Level Security
-- ---------------------------------------------------------------------
alter table public.profiles enable row level security;
alter table public.voices enable row level security;
alter table public.jobs enable row level security;
alter table public.credit_transactions enable row level security;
alter table public.reward_ad_claims enable row level security;
alter table public.app_config enable row level security;
alter table public.premium_sync_log enable row level security;

create policy "profiles_select_own" on public.profiles for select using (auth.uid() = id);
create policy "profiles_insert_own" on public.profiles for insert with check (auth.uid() = id);
create policy "profiles_update_own" on public.profiles for update using (auth.uid() = id);

create policy "voices_select_auth" on public.voices for select using (auth.role() = 'authenticated');

create policy "jobs_select_own" on public.jobs for select using (auth.uid() = user_id);
create policy "jobs_insert_own" on public.jobs for insert with check (auth.uid() = user_id);
create policy "jobs_update_own" on public.jobs for update using (auth.uid() = user_id);

create policy "ct_select_own" on public.credit_transactions for select using (auth.uid() = user_id);

create policy "rac_select_own" on public.reward_ad_claims for select using (auth.uid() = user_id);

create policy "app_config_select_auth" on public.app_config for select using (auth.role() = 'authenticated');

-- premium_sync_log is service-only (no client policy).

-- ---------------------------------------------------------------------
-- Auto-create a profile when a user signs up
-- ---------------------------------------------------------------------
create or replace function public.handle_new_user() returns trigger
language plpgsql security definer set search_path = public as $$
begin
  insert into public.profiles (id, email, credits, credit_limit)
  values (new.id, new.email, 10, 10);
  return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
  after insert on auth.users
  for each row execute procedure public.handle_new_user();

-- ---------------------------------------------------------------------
-- Credit ledger functions (SECURITY DEFINER — only the Edge Functions call these)
-- ---------------------------------------------------------------------
create or replace function public.deduct_credits(p_user_id uuid, p_amount int, p_reason text)
returns boolean
language plpgsql security definer set search_path = public as $$
declare
  is_premium boolean;
  available int;
begin
  if p_amount <= 0 then return true; end if;

  select premium into is_premium from public.profiles where id = p_user_id;
  if not found then return false; end if;

  if is_premium then
    insert into public.credit_transactions (user_id, delta, reason) values (p_user_id, -p_amount, p_reason);
    return true;
  end if;

  select credits - used_credits into available from public.profiles where id = p_user_id for update;
  if available < p_amount then return false; end if;

  update public.profiles set used_credits = used_credits + p_amount where id = p_user_id;
  insert into public.credit_transactions (user_id, delta, reason) values (p_user_id, -p_amount, p_reason);
  return true;
end;
$$;

create or replace function public.refund_credits(p_user_id uuid, p_amount int, p_reason text)
returns void
language plpgsql security definer set search_path = public as $$
begin
  if p_amount <= 0 then return; end if;
  update public.profiles set used_credits = greatest(used_credits - p_amount, 0) where id = p_user_id;
  insert into public.credit_transactions (user_id, delta, reason) values (p_user_id, p_amount, p_reason);
end;
$$;

create or replace function public.grant_credits(p_user_id uuid, p_amount int, p_reason text)
returns void
language plpgsql security definer set search_path = public as $$
begin
  update public.profiles set credits = credits + p_amount where id = p_user_id;
  insert into public.credit_transactions (user_id, delta, reason) values (p_user_id, p_amount, p_reason);
end;
$$;

create or replace function public.claim_reward_ad(p_user_id uuid)
returns jsonb
language plpgsql security definer set search_path = public as $$
declare
  last_claim timestamptz;
  cooldown int := 300;   -- seconds
  reward int := 5;       -- credits
  balance int;
begin
  select next_available_at into last_claim
    from public.reward_ad_claims
    where user_id = p_user_id
    order by created_at desc
    limit 1;

  if last_claim is not null and last_claim > now() then
    return jsonb_build_object(
      'success', false,
      'eligible', false,
      'cooldownSeconds', greatest(extract(epoch from (last_claim - now()))::int, 0),
      'nextAvailableAt', last_claim
    );
  end if;

  update public.profiles set credits = credits + reward where id = p_user_id;
  insert into public.credit_transactions (user_id, delta, reason) values (p_user_id, reward, 'reward_ad');
  insert into public.reward_ad_claims (user_id, credits_granted, cooldown_seconds, next_available_at)
    values (p_user_id, reward, cooldown, now() + make_interval(secs => cooldown));

  select credits into balance from public.profiles where id = p_user_id;

  return jsonb_build_object(
    'success', true,
    'eligible', true,
    'creditsGranted', reward,
    'newBalance', balance,
    'cooldownSeconds', cooldown,
    'nextAvailableAt', now() + make_interval(secs => cooldown)
  );
end;
$$;
