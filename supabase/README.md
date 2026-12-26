# Supabase backend — Speech AI (Fish Audio)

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
```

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
