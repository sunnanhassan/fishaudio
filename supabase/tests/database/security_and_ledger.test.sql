-- pgTAP: row-level security, locked credit functions, and credit-ledger behaviour.
-- Run with: supabase test db
begin;
create extension if not exists pgtap with schema extensions;
select plan(32);

-- Two users. The signup trigger creates their profiles (10 credits each).
insert into auth.users (id, email) values
  ('11111111-1111-1111-1111-111111111111', 'a@test.local'),
  ('22222222-2222-2222-2222-222222222222', 'b@test.local');

-- Data owned by each user, inserted as the service owner (bypasses RLS).
insert into public.jobs (id, user_id, type, status, title, transcript) values
  ('aaaaaaaa-0000-0000-0000-000000000001', '11111111-1111-1111-1111-111111111111', 'tts', 'completed', 'A job', 'hello'),
  ('bbbbbbbb-0000-0000-0000-000000000001', '22222222-2222-2222-2222-222222222222', 'tts', 'completed', 'B job', 'secret');
insert into public.voices (type, name, owner_id) values
  ('tts', 'A clone', '11111111-1111-1111-1111-111111111111'),
  ('tts', 'B clone', '22222222-2222-2222-2222-222222222222');
insert into public.voices (type, name) values ('celebrity', 'Catalog voice');

-- ---------------------------------------------------------------------------
-- Ledger functions (called by Edge Functions as the service role)
-- ---------------------------------------------------------------------------
select is(public.deduct_credits('11111111-1111-1111-1111-111111111111', 4, 'tts'), true, 'deduct within balance succeeds');
select is((select used_credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 4, 'deduct raises used_credits');
select is(public.deduct_credits('11111111-1111-1111-1111-111111111111', 7, 'tts'), false, 'deduct beyond remaining balance fails');
select is((select used_credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 4, 'failed deduct changes nothing');
select is(public.deduct_credits('11111111-1111-1111-1111-111111111111', 0, 'tts'), true, 'zero deduct is a no-op');

select lives_ok($$ select public.refund_credits('11111111-1111-1111-1111-111111111111', 4, 'refund') $$, 'refund runs');
select is((select used_credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 0, 'refund restores used_credits');
select lives_ok($$ select public.refund_credits('11111111-1111-1111-1111-111111111111', 50, 'refund') $$, 'over-refund runs');
select is((select used_credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 0, 'refund never goes below zero');

select is((public.claim_reward_ad('11111111-1111-1111-1111-111111111111') ->> 'success')::boolean, true, 'first reward claim succeeds');
select is((select credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 15, 'reward adds 5 credits');
select is((public.claim_reward_ad('11111111-1111-1111-1111-111111111111') ->> 'success')::boolean, false, 'second claim inside cooldown is refused');
select is((select credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 15, 'refused claim grants nothing');

select is(
  (select count(*)::int from public.credit_transactions where user_id = '11111111-1111-1111-1111-111111111111'),
  4, 'ledger has one row per change (deduct, 2 refunds, reward)');

update public.profiles set premium = true where id = '22222222-2222-2222-2222-222222222222';
select is(public.deduct_credits('22222222-2222-2222-2222-222222222222', 999, 'tts'), true, 'premium deduct always succeeds');
select is((select used_credits from public.profiles where id = '22222222-2222-2222-2222-222222222222'), 0, 'premium deduct does not consume credits');

-- ---------------------------------------------------------------------------
-- As user A through the API role
-- ---------------------------------------------------------------------------
set local role authenticated;
select set_config('request.jwt.claims', '{"sub":"11111111-1111-1111-1111-111111111111","role":"authenticated"}', true);
select set_config('request.jwt.claim.sub', '11111111-1111-1111-1111-111111111111', true);

select is((select count(*)::int from public.profiles), 1, 'A sees only their own profile');
select is((select count(*)::int from public.jobs), 1, 'A sees only their own jobs');
select is((select count(*)::int from public.jobs where transcript = 'secret'), 0, 'A cannot read B''s job');
select is((select count(*)::int from public.credit_transactions where user_id <> '11111111-1111-1111-1111-111111111111'), 0, 'A cannot read B''s ledger');
select is((select array_agg(name order by name) from public.voices where name in ('A clone', 'B clone', 'Catalog voice')),
  array['A clone', 'Catalog voice'], 'A sees catalog voices and their own clone, not B''s');

-- Writes that must not work
update public.profiles set credits = 99999, premium = true where id = '11111111-1111-1111-1111-111111111111';
reset role;
select is((select credits from public.profiles where id = '11111111-1111-1111-1111-111111111111'), 15, 'A cannot change their own credits');
set local role authenticated;

select throws_ok(
  $$ insert into public.jobs (user_id, type, status) values ('11111111-1111-1111-1111-111111111111', 'tts', 'completed') $$,
  '42501', null, 'A cannot insert jobs directly');
select throws_ok(
  $$ update public.jobs set status = 'completed', audio_url = 'http://evil' where id = 'aaaaaaaa-0000-0000-0000-000000000001' $$,
  '42501', null, 'A cannot change job status or audio');
select throws_ok(
  $$ select public.grant_credits('11111111-1111-1111-1111-111111111111', 5000, 'hack') $$,
  '42501', null, 'A cannot call grant_credits');
select throws_ok(
  $$ select public.claim_reward_ad('11111111-1111-1111-1111-111111111111') $$,
  '42501', null, 'A cannot call claim_reward_ad directly');

-- Push tokens: own rows only.
select lives_ok(
  $$ insert into public.push_tokens (token, user_id) values ('tok-a', '11111111-1111-1111-1111-111111111111') $$,
  'A can register their own push token');
select throws_ok(
  $$ insert into public.push_tokens (token, user_id) values ('tok-b', '22222222-2222-2222-2222-222222222222') $$,
  '42501', null, 'A cannot register a token for B');
reset role;
insert into public.push_tokens (token, user_id) values ('tok-b-real', '22222222-2222-2222-2222-222222222222');
set local role authenticated;
select is((select count(*)::int from public.push_tokens), 1, 'A sees only their own push tokens');
update public.push_tokens set user_id = '11111111-1111-1111-1111-111111111111' where token = 'tok-b-real';
reset role;
select is((select user_id::text from public.push_tokens where token = 'tok-b-real'), '22222222-2222-2222-2222-222222222222', 'A cannot take over B''s push token');
set local role authenticated;

-- Allowed: rename and delete own job; deleting B's job silently affects nothing.
update public.jobs set title = 'Renamed' where id = 'aaaaaaaa-0000-0000-0000-000000000001';
delete from public.jobs where id = 'bbbbbbbb-0000-0000-0000-000000000001';
reset role;
select is((select title from public.jobs where id = 'aaaaaaaa-0000-0000-0000-000000000001'), 'Renamed', 'A can rename their own job');
select is((select count(*)::int from public.jobs where id = 'bbbbbbbb-0000-0000-0000-000000000001'), 1, 'A cannot delete B''s job');

select * from finish();
rollback;
