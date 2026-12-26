# fishaudio

Rebuild of the "Speech AI" voice-clone + TTS Android app (package `com.voicecloner.celebritycloner`)
as a new, original project on the same stack: Kotlin Multiplatform + Compose Multiplatform, with
Fish Audio as the voice engine and Supabase as the backend.

## Modules
- `shared/` — KMP library: Compose UI, theme, navigation, data/domain, DI (all commonMain).
- `composeApp/` — Android application entry (MainActivity, Application, platform glue).

## Build
```bash
./gradlew :composeApp:assembleDebug
```

See the implementation plan in the project's `/plans` notes (or the plan file) for the full
architecture, screens, edge cases, and test strategy.
