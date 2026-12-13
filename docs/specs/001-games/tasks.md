# Tasks 001: Games

Keep tasks small and ordered, so each can be checked off on its own. Each task is tagged with the acceptance criteria it serves. Tasks marked `[P]` can run in parallel.

## Step 0: Code skeleton (`chore/code-skeleton`, separate PR, pays tech-debt #1)
- [x] Add approved dependencies to `gradle/libs.versions.toml`, with versions checked against Kotlin 2.4.21, AGP 9.1.1 and CMP 1.12.2
- [x] `build-logic/convention`: `bingle.kmp.library`, `bingle.kmp.feature`, `bingle.compose.library`
- [x] `core/common`: `AppResult`, `AppError`, `DispatcherProvider`, `IdGenerator` (explicit API)
- [x] `core/model`: empty module wired up
- [x] `core/database`: Room KMP + KSP + bundled SQLite wired, schema export dir. `BingleDatabase` and builders moved to step 1a (Room rejects a database with no entities)
- [x] `core/testing`: `TestDispatcherProvider`, `FakeClock`, `FakeIdGenerator`
- [x] `sharedLogic` as umbrella: depends on/exports core, `initKoin()`, SKIE, framework `baseName = "Shared"`
- [x] `androidApp`: `BingleApplication` starts Koin; `sharedUI` app shell with an empty `BingleNavHost` and theme
- [x] `iosApp`: `import Shared`, start Koin in `iOSApp.swift` (no pbxproj edit expected)
- [x] Remove template code (Greeting, Platform, ContentView, template tests), as approved
- [x] Mark ADR-0003/0004/0005 Accepted; write the navigation ADR; update ARCHITECTURE.md (Current) and CLAUDE.md map
- [x] Update tech-debt tracker (#1 done; #2 and #3 moved to a follow-up chore)
- [x] `/verify` passes; app launches on the emulator and the simulator

## Step 1a: Shared code (`feat/001-games`)
### Domain (test-first)
- [x] `core/model`: `Game`, `GameId`
- [x] Failing `GraphemeLengthTest` (common) → `String.graphemeLength()` actuals (AC-19)
- [x] Failing `NicknameTest` → `Nickname.validate` (AC-11, AC-12, AC-19)
- [x] Failing `TodayProviderTest` → `TodayProvider` (AC-8)
- [x] Failing `CreateGameUseCaseTest` with `FakeGameRepository` → `CreateGameUseCase` (AC-9, AC-10, AC-13)
- [x] `ObserveActiveGamesUseCase`, `ObserveGameUseCase`

### Data
- [x] `BingleDatabase` + Android/iOS builders (moved from step 0)
- [x] `GameEntity`, `GameDao`, schema v1 exported and committed
- [x] Failing `GameDaoTest` (ordering, reopen file DB) → DAO queries (AC-3, AC-6)
- [x] `DefaultGameRepository` + mapper; storage errors → `AppError.Storage`

### Presentation
- [x] `HomeViewModel` + `HomeUiState` (no events: navigation only), tests (AC-1, AC-2, AC-3, read error)
- [x] `CreateGameViewModel` + state/event/effect, tests (AC-8, AC-10, AC-11, AC-14, AC-15, AC-19, save failure)
- [x] `GameDetailViewModel` + state (no events), tests (AC-16, AC-18, read error)
- [x] `gamesModule` (Koin) + graph test (common, both platforms; Koin's `verify()` is JVM-only); export `feature/games` from the umbrella; iOS `GamesViewModelStore`
- [x] `/verify` passes; open PR 1a

## Step 1b: Screens
### Android UI
- [x] [P] `HomeScreen` (empty, content, loading previews) (AC-1, AC-2, AC-4, AC-5)
- [x] [P] `CreateGameScreen` with Material 3 DatePicker, nickname focus, and error states (AC-8, AC-9, AC-11, AC-14, AC-19)
- [x] [P] `GameDetailScreen` (AC-16, AC-18)
- [x] Wire routes in `BingleNavHost` (AC-10, AC-14, AC-17). On `NavigateToDetail`, **replace** Create game with Game detail: Create game stays in its saving state after success

### iOS UI
- [x] [P] `HomeView` + `HomeModel`
- [x] [P] `CreateGameView` + `CreateGameModel`
- [x] [P] `GameDetailView` + `GameDetailModel`
- [x] `AppNavigation`: `NavigationStack` for Game detail, Create game as a sheet (AC-10, AC-14, AC-17); Game detail opens after the sheet closes

## Wrap-up
- [x] `/verify` passes
- [x] On an API 26 emulator (oldest supported): AC-19 counts (family emoji, flag) match iOS; the bundled SQLite driver loads (owner reported all remaining checks passed, 2026-12-12)
- [x] Android (API 35 emulator): AC-1 to AC-19 checked by hand, including airplane mode, force-stop, and double taps on Cancel and on a row; bundled SQLite driver loads
- [x] iOS (simulator): Create game sheet, date picker, nickname focus, Game detail, back (checked by the owner, 2026-12-12)
- [x] Docs updated: spec status Done, ARCHITECTURE.md (feature/games is Current), exec plan moved to `completed/`
