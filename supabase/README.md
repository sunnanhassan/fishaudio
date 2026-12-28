# Supabase backend — Clonify: AI Voice Clone & TTS

## Layout
- `migrations/0001_init.sql` — schema, RLS, credit-ledger functions.
- `seed.sql` — placeholder voice catalog + remote-config rows.
- `functions/` — Deno Edge Functions (see below).
- `config.jsonc` — local Supabase config (CLI 3.x format).

## Prerequisites
- Docker (running) for the local stack.
- Supabase CLI: `npm i -g supabase` (or `scoop install supabase`).
- Deno (for local function tests): `irm https://deno.land/install.ps1 | iex`.

## Local dev
```bash
supabase start          # local Postgres + Auth + Storage + Realtime
supabase db reset       # apply migrations + seed
supabase functions serve --env-file .env   # run Edge Functions locally
```

Create `supabase/.env` with (never commit it):
```
FISH_AUDIO_API_KEY=your_fish_audio_api_key
# Firebase App Check (leave APP_CHECK_ENFORCE unset or false until the app ships with Firebase)
APP_CHECK_ENFORCE=true
FIREBASE_PROJECT_NUMBER=123456789012
```

## Firebase App Check
`tts`, `clone`, `reward-claim` and `sync-premium` reject calls without a valid
`X-Firebase-AppCheck` token when `APP_CHECK_ENFORCE=true` (403 `app_check_failed`).
Debug builds use the App Check debug provider: copy the debug token from logcat
(`DebugAppCheckProvider`) into Firebase console > App Check > Manage debug tokens.

## Push tokens
`push_tokens` (migration 0005) stores each device's FCM token; users can only write their
own. Sending notifications needs a Firebase service account in the function secrets
(follow-up).

## Edge Functions
| Function | Purpose | Needs Fish Audio |
|---|---|---|
| `tts` | Deduct credits → call Fish Audio `/v1/tts` → store audio → update job | yes |
| `clone` | Deduct credits → call Fish Audio `/model` → save new voice → create job | yes |
| `calculate-cost` | characterCount → creditCost (server-side rate) | no |
| `reward-claim` | Atomic reward-ad claim (cooldown + grant) | no |
| `sync-premium` | Store RevenueCat user id, return premium flag | no |
| `config` | Return an `app_config` row (dialogs / version gate) | no |

Reads served directly by PostgREST (client-side supabase-kt): `voices`, `jobs`,
`credit_transactions`, `profiles` (credit balance).

## Notes / follow-ups
- `revenuecat-webhook` (server-to-server, flips `profiles.premium`) is a follow-up; it
  needs your RevenueCat webhook secret + signature verification. Until then `sync-premium`
  returns the stored flag.
- Fish Audio contract: `POST /v1/tts` (JSON, `model` header, `reference_id`), `POST /model`
  (multipart form: `type=tts`, `train_mode=fast`, `voices` file) → `_id` = `fish_model_id`.
