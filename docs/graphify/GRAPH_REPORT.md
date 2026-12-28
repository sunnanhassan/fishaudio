# Graph Report - Fish Audio  (2026-12-28)

## Corpus Check
- Corpus is ~25,271 words - fits in a single context window. You may not need a graph.

## Summary
- 927 nodes · 2483 edges · 58 communities (27 shown, 31 thin omitted)
- Extraction: 98% EXTRACTED · 2% INFERRED · 0% AMBIGUOUS · INFERRED: 56 edges (avg confidence: 0.84)
- Token cost: 0 input · 0 output

## Community Hubs (Navigation)
- Unit Test Assertions
- HTTP Client and Auth
- Android Files and Permissions
- Onboarding UI Components
- Home Settings Tools UI
- Supabase Edge Functions
- Onboarding State Machine
- Audio Playback
- Ktor Request Building
- Repositories and ApiResult
- Database Schema and Security
- Voice Grid and State Views
- Shared UI Components
- App Shell and Navigation Bar
- ApiClient Endpoints
- Clone Recording Flow
- Library Job List
- Realtime Job Updates
- Device Speech Fallback
- Voice Catalog and Cache
- Routes
- Poppins Typography
- Project Docs and CI
- Navigator and Scaffold
- Dependency Injection
- WAV Recorder
- Network Monitor
- Mic Permission
- Library Filter Tests
- Main Activity
- App Context and Storage
- Recorder Interface
- Legacy Voices Screen
- Application Startup
- Clone Phases
- Legacy Destinations
- Home Screen
- UiState
- App Theme
- Key Value Store
- Settings Screen
- HTTP Client Factory
- Unused Domain Models
- Paywall Stub

## God Nodes (most connected - your core abstractions)
1. `ApiClient` - 39 edges
2. `ApiResult` - 39 edges
3. `apiCall()` - 32 edges
4. `TtsViewModel` - 25 edges
5. `Route` - 24 edges
6. `JobModel` - 22 edges
7. `M2ViewModelTest` - 22 edges
8. `MainScaffold()` - 21 edges
9. `LibraryScreen()` - 21 edges
10. `JobRepository` - 20 edges

## Surprising Connections (you probably didn't know these)
- `CI backend job (Edge Functions + DB tests)` --references--> `Edge Functions (tts, clone, calculate-cost, reward-claim, sync-premium, config)`  [EXTRACTED]
  .github/workflows/ci.yml → supabase/README.md
- `CI android job (build + unit tests)` --references--> `shared/ KMP module`  [EXTRACTED]
  .github/workflows/ci.yml → README.md
- `CI android job (build + unit tests)` --references--> `composeApp/ Android entry module`  [EXTRACTED]
  .github/workflows/ci.yml → README.md
- `CI backend job (Edge Functions + DB tests)` --references--> `Credit ledger and RLS schema`  [EXTRACTED]
  .github/workflows/ci.yml → supabase/README.md
- `Poppins font` --conceptually_related_to--> `shared/ KMP module`  [INFERRED]
  licenses/Poppins-OFL.txt → README.md

## Import Cycles
- None detected.

## Hyperedges (group relationships)
- **CI pipeline validating app and backend** — github_workflows_ci_android_job, github_workflows_ci_backend_job, readme_composeapp_module, supabase_readme_edge_functions [INFERRED 0.75]

## Communities (58 total, 31 thin omitted)

### Community 0 - "Unit Test Assertions"
Cohesion: 0.07
Nodes (13): insertAt(), TextEdit, formatClock(), parse(), relativeTime(), secondsUntil(), TtsDraft, CreditsScreen() (+5 more)

### Community 1 - "HTTP Client and Auth"
Cohesion: 0.08
Nodes (12): createHttpClient(), AuthSession, AuthUser, ApiException, SessionManager, SupabaseConfig, AuthRepository, MemoryStore (+4 more)

### Community 3 - "Android Files and Permissions"
Cohesion: 0.06
Nodes (9): AndroidAudioFiles, createAudioFiles(), hasAudioPermission(), rememberMicPermission(), MicPermissionController, audioFileName(), AudioFiles, audioMimeType() (+1 more)

### Community 4 - "Onboarding UI Components"
Cohesion: 0.08
Nodes (19): PlatformBackHandler(), PlatformBackHandler(), Avatar(), OnboardingTopBar(), PillButton(), ProgressRing(), WaveBars(), Waveform() (+11 more)

### Community 6 - "Supabase Edge Functions"
Cohesion: 0.18
Nodes (22): handler(), decodeBase64(), handler(), handler(), handler(), createServiceClient(), createSupabase(), requireUser() (+14 more)

### Community 7 - "Onboarding State Machine"
Cohesion: 0.10
Nodes (13): DemoVoice, Goal, OnboardingState, OnboardingStep, Goal, Paywall, Result, Synthesizing (+5 more)

### Community 8 - "Audio Playback"
Cohesion: 0.10
Nodes (8): AndroidAudioPlayer, createAudioPlayer(), emotionMarker(), AudioPlayer, createAudioPlayer(), Label(), TtsScreen(), TtsViewModel

### Community 9 - "Ktor Request Building"
Cohesion: 0.12
Nodes (14): BaseConfig, CalculateCostRequest, CalculateCostResponse, CloneRequest, CloneResponse, CreditTransaction, GeneralErrorResponse, GeneralResponse (+6 more)

### Community 10 - "Repositories and ApiResult"
Cohesion: 0.14
Nodes (9): ConfigRepository, CreditRepository, JobRepository, apiCall(), ApiResult, Error, Success, CreditsViewModel (+1 more)

### Community 12 - "Database Schema and Security"
Cohesion: 0.16
Nodes (16): ct_user_idx, jobs_user_idx, on_auth_user_created, public.app_config, public.claim_reward_ad(), public.credit_transactions, public.deduct_credits(), public.grant_credits() (+8 more)

### Community 13 - "Voice Grid and State Views"
Cohesion: 0.18
Nodes (5): EmptyView(), ErrorView(), LoadingView(), VoiceGridCard(), VoiceListScreen()

### Community 14 - "Shared UI Components"
Cohesion: 0.15
Nodes (6): AppSearchField(), Badge(), ChipRow(), CreditPill(), ScreenHeader(), VoiceCard()

### Community 15 - "App Shell and Navigation Bar"
Cohesion: 0.11
Nodes (4): App(), Tab, ConfigHost(), SplashScreen()

### Community 17 - "Clone Recording Flow"
Cohesion: 0.16
Nodes (5): CloneScreen(), CloneState, CloneViewModel, DoneCard(), PermissionBox()

### Community 18 - "Library Job List"
Cohesion: 0.22
Nodes (6): JobModel, displayTitle(), JobRow(), LibraryScreen(), LibraryViewModel, MenuItem()

### Community 20 - "Device Speech Fallback"
Cohesion: 0.18
Nodes (4): AndroidDeviceSpeaker, createDeviceSpeaker(), createDeviceSpeaker(), DeviceSpeaker

### Community 22 - "Voice Catalog and Cache"
Cohesion: 0.26
Nodes (6): Celebrity, CelebrityListRequest, TtsListRequest, VoiceRepository, TtsState, VoiceListViewModel

### Community 23 - "Routes"
Cohesion: 0.13
Nodes (13): Route, Clone, Credits, Home, Library, Onboarding, Paywall, Settings (+5 more)

### Community 25 - "Project Docs and CI"
Cohesion: 0.19
Nodes (14): CI android job (build + unit tests), CI backend job (Edge Functions + DB tests), SIL Open Font License 1.1 (Poppins), Poppins font, composeApp/ Android entry module, Fish Audio voice engine, fishaudio project (Speech AI rebuild), shared/ KMP module (+6 more)

### Community 26 - "Navigator and Scaffold"
Cohesion: 0.24
Nodes (4): MainScaffold(), OfflineBanner(), Navigator, ToolsScreen()

### Community 29 - "Network Monitor"
Cohesion: 0.24
Nodes (4): AndroidNetworkMonitor, createNetworkMonitor(), createNetworkMonitor(), NetworkMonitor

### Community 30 - "Mic Permission"
Cohesion: 0.21
Nodes (7): MicPermission, Denied, Granted, NotAsked, PermanentlyDenied, MicPermissionController, rememberMicPermission()

### Community 34 - "App Context and Storage"
Cohesion: 0.32
Nodes (3): AppContextHolder, createKeyValueStore(), KeyValueStore

### Community 35 - "Recorder Interface"
Cohesion: 0.29
Nodes (3): createAudioRecorder(), AudioRecorder, createAudioRecorder()

### Community 38 - "Clone Phases"
Cohesion: 0.33
Nodes (6): ClonePhase, Done, Idle, Recorded, Recording, Uploading

### Community 40 - "Legacy Destinations"
Cohesion: 0.40
Nodes (4): Destination, Home, Settings, Voices

### Community 42 - "UiState"
Cohesion: 0.40
Nodes (4): UiState, Content, Error, Loading

## Knowledge Gaps
- **36 isolated node(s):** `Error`, `Granted`, `NotAsked`, `Denied`, `PermanentlyDenied` (+31 more)
  These have ≤1 connection - possible missing edges or undocumented components. (Counts symbols only; 251 node(s) total have ≤1 connection when file, concept and rationale nodes are included.)
- **31 thin communities (<3 nodes) omitted from report** — run `graphify query` to explore isolated nodes.

## Suggested Questions
_Questions this graph is uniquely positioned to answer:_

- **Why does `ApiResult` connect `Repositories and ApiResult` to `Unit Test Assertions`, `HTTP Client and Auth`, `Screen UI Widgets`, `Home Settings Tools UI`, `Ktor Request Building`, `Clone and Credits UI`, `Voice Grid and State Views`, `App Shell and Navigation Bar`, `Voice Catalog and Cache`?**
  _High betweenness centrality (0.075) - this node is a cross-community bridge._
- **What connects `Error`, `Granted`, `NotAsked` to the rest of the system?**
  _36 weakly-connected nodes found - possible documentation gaps or missing edges._
- **Should `Unit Test Assertions` be split into smaller, more focused modules?**
  _Cohesion score 0.07403846153846154 - nodes in this community are weakly interconnected._
- **Why does `AudioRecorder` connect `Recorder Interface` to `Unit Test Assertions`, `Clone and Credits UI`, `Clone Recording Flow`, `WAV Recorder`?**
  _High betweenness centrality (0.055) - this node is a cross-community bridge._
- **Should `HTTP Client and Auth` be split into smaller, more focused modules?**
  _Cohesion score 0.07796610169491526 - nodes in this community are weakly interconnected._
- **Why does `JobRepository` connect `Repositories and ApiResult` to `Unit Test Assertions`, `Screen UI Widgets`, `Audio Playback`, `Clone and Credits UI`, `App Shell and Navigation Bar`, `ApiClient Endpoints`, `Clone Recording Flow`, `Library Job List`, `Dependency Injection`?**
  _High betweenness centrality (0.051) - this node is a cross-community bridge._
- **Should `Screen UI Widgets` be split into smaller, more focused modules?**
  _Cohesion score 0.0898989898989899 - nodes in this community are weakly interconnected._