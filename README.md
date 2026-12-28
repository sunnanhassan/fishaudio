# fishaudio

**Clonify: AI Voice Clone & TTS**: a voice-clone + TTS Android app (package `com.voicecloner.celebritycloner`), rebuilt from the "Speech AI" app
as a new, original project on the same stack: Kotlin Multiplatform + Compose Multiplatform, with
Fish Audio as the voice engine and Supabase as the backend.

## Modules
- `shared/` — KMP library: Compose UI, theme, navigation, data/domain, DI (all commonMain).
- `composeApp/` — Android application entry (MainActivity, Application, platform glue).

## Setup
Server settings come from `local.properties` (git-ignored), not from source:
```properties
# Phone: your PC's Wi-Fi IP. Emulator: http://10.0.2.2:54321
supabase.url=http://192.168.1.18:54321
supabase.anonKey=<publishable key from `supabase status`>
```
CI uses the `SUPABASE_URL` / `SUPABASE_ANONKEY` environment variables instead.

## Build and test
```bash
./gradlew :composeApp:assembleDebug        # debug APK
./gradlew :shared:testDebugUnitTest        # Kotlin unit tests
cd supabase/functions && deno check */index.ts && deno test   # Edge Functions
supabase test db                           # RLS + credit-ledger tests (needs the local stack)
```
`.github/workflows/ci.yml` runs all of the above on every push and pull request.

## Project map
`docs/graphify/GRAPH_REPORT.md` and `docs/graphify/graph.html` are a knowledge graph of the
codebase (built with graphify). Regenerate after big changes.

See the implementation plan in the project's `/plans` notes (or the plan file) for the full
architecture, screens, edge cases, and test strategy.
