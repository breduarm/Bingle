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
- [ ] `core/model`: `Game`, `GameId`
- [ ] Failing `GraphemeLengthTest` (common) → `String.graphemeLength()` actuals (AC-19)
- [ ] Failing `NicknameTest` → `Nickname.validate` (AC-11, AC-12, AC-19)
- [ ] Failing `TodayProviderTest` → `TodayProvider` (AC-8)
- [ ] Failing `CreateGameUseCaseTest` with `FakeGameRepository` → `CreateGameUseCase` (AC-9, AC-10, AC-13)
- [ ] `ObserveActiveGamesUseCase`, `ObserveGameUseCase`

### Data
- [ ] `BingleDatabase` + Android/iOS builders (moved from step 0)
- [ ] `GameEntity`, `GameDao`, schema v1 exported and committed
- [ ] Failing `GameDaoTest` (ordering, reopen file DB) → DAO queries (AC-3, AC-6)
- [ ] `DefaultGameRepository` + mapper; storage errors → `AppError.Storage`

### Presentation
- [ ] `HomeViewModel` + `HomeUiState` + `HomeEvent`, tests (AC-1, AC-2, AC-3)
- [ ] `CreateGameViewModel` + state/event/effect, tests (AC-8, AC-10, AC-11, AC-14, AC-15, AC-19, save failure)
- [ ] `GameDetailViewModel` + state/event, tests (AC-16, AC-18)
- [ ] `gamesModule` (Koin) + `verify()` test; export `feature/games` from the umbrella; iOS ViewModel factory
- [ ] `/verify` passes; open PR 1a

## Step 1b: Screens
### Android UI
- [ ] [P] `HomeScreen` (empty, content, loading previews) (AC-1, AC-2, AC-4, AC-5)
- [ ] [P] `CreateGameScreen` with Material 3 DatePicker, nickname focus, and error states (AC-8, AC-9, AC-11, AC-14, AC-19)
- [ ] [P] `GameDetailScreen` (AC-16, AC-18)
- [ ] Wire routes in `BingleNavHost` (AC-10, AC-14, AC-17)

### iOS UI
- [ ] [P] `HomeView` + `HomeModel`
- [ ] [P] `CreateGameView` + `CreateGameModel`
- [ ] [P] `GameDetailView` + `GameDetailModel`
- [ ] `AppNavigation` `NavigationStack` (AC-10, AC-14, AC-17)

## Wrap-up
- [ ] `/verify` passes
- [ ] Ran on the emulator and the simulator: manual checklist for AC-4, 5, 7 (airplane mode), 9, 14, 17, 18; screenshots captured
- [ ] Docs updated: spec status Done, ARCHITECTURE.md (feature/games is Current), exec plan moved to `completed/`
