# Architecture

> **Status:** Each section is marked **Current** (exists in the repo today) or **Target** (agreed in ADRs, not built yet). Agents must not assume a Target module exists. Check `settings.gradle.kts` first.

## Overview
Bingle is built with Kotlin Multiplatform. The shared logic is consumed by native UIs:

```
             ┌──────────────────────── Kotlin Multiplatform ────────────────────────┐
             │  feature/*  (domain · data · presentation/ViewModel)                │
             │  core/*     (model · database · network · auth · common)            │
             │        ▲                                    ▲                       │
             │   sharedUI (Compose)              sharedLogic (iOS umbrella)        │
             └────────▲────────────────────────────────────▲───────────────────────┘
                      │                                    │  Shared.framework (SKIE)
               androidApp (Compose)                  iosApp (SwiftUI)
```

The decision is recorded in [ADR-0001](adr/0001-native-swiftui-shared-logic.md) and [ADR-0002](adr/0002-modularization-core-feature.md).

## Modules

### Current
The skeleton from [ADR-0002](adr/0002-modularization-core-feature.md) is built. The first feature module is `feature/games` (spec 001), with screens on both platforms. `feature/cards` (spec 002) also has screens on both platforms.

| Module | Role |
|---|---|
| `build-logic/convention` | Convention plugins `bingle.kmp.library` (Android + iosArm64 + iosSimulatorArm64, host tests on), `bingle.kmp.feature` (adds core modules, coroutines, ViewModel, Koin, test libs) and `bingle.compose.library`. Android namespaces come from the Gradle path. |
| `core/common` | `AppResult`/`AppError`, `DispatcherProvider`, `IdGenerator`, `String.graphemeLength()` (user-visible characters; `BreakIterator` on Android, composed character sequences on iOS), `NameOrder` (names in the device locale, ignoring case; `Collator` on Android, `localizedCaseInsensitiveCompare` on iOS). Explicit API. |
| `core/model` | `Game` (with `finishedAt`, null while active; spec 004), `GameId`, and the card types and rules: `CardId`, `Cell` (number, FREE or empty), `Column`, `CardLayout` (25 Cells, row-major), `CardKind`, `CellFlag`, `CardRules`/`CardValidation` (ranges, duplicates, kinds, and the prospective kind the editor's tag follows; pure) and `BingoCard` (kind and draft state derived, never stored). For play (spec 003): `Calls` (1–75 and their letter), `WinPattern` (a name plus shapes, as data), `PatternId`, `PatternName`, the four `BuiltInPattern`s, `PatternRules` (custom Patterns' name key and shape rules, spec 005), `Win`, and `WinRules` (marks and pattern completion per card kind; marks are derived from the Calls, never stored). Depends only on kotlinx-datetime. |
| `core/database` | Room KMP with the bundled SQLite driver: `BingleDatabase` (schema v4: `games`; `cards` added by an auto-migration from v1; `calls`, `active_patterns` and `wins` added by an auto-migration from v2; `custom_patterns` and `finished_game_patterns` added by an auto-migration from v3), `GameEntity` (`finishedAtEpochMs` set when a Game is finished, spec 004), `GameDao` (active and finished Games, the finished ones with their win counts), the Game ↔ `GameEntity` mapping (`GameMapper.kt`), `CardEntity` (Cells in one encoded text column, foreign key to `games` with cascade; Room enforces it), `CardDao`, the Card ↔ `BingoCard` mapping and Cells encoding (`CardMapper.kt`, shared by every feature that reads Cards), `CallEntity`, `ActivePatternEntity`, `WinEntity` (cascading foreign keys to its Card and its Call), `PlayDao` (writes only through transactions, all refused once the Game is finished; `finishGame` finishes it once and copies the custom Patterns it refers to into `finished_game_patterns`, spec 005; `loadPlay` reads a Game's Cards, Calls, Patterns and wins in one transaction, re-read on `observePlayChanges`), `CustomPatternEntity` and `PatternDao` (spec 005: custom Patterns, soft-deleted so wins keep their name and shape; a name is unique among live Patterns ignoring case; delete also leaves every unfinished Game's active Patterns), `FinishedGamePatternEntity` (a finished Game's copy of its custom Patterns), the Pattern ↔ entity mapping (`PatternMapper.kt`), and a `bingleDatabaseBuilder` per platform. Schemas are exported to `core/database/schemas/`. DAO tests and the 1 → 2, 2 → 3 and 3 → 4 migration tests (a real older file opened by Room) run on both platforms (Robolectric on the Android host). Spec 009: `GameDao.delete` (one statement; every table under a Game cascades on it, so it removes the Game with its Cards, Calls, active Patterns, wins and finished Pattern copies, or nothing) and `GameDao.observeContents` (Card and Call counts, `GameContentsRow`); `GameDao.deleteAll` (one `DELETE FROM games`, so all go or none do; custom Patterns stay) and `GameDao.observeCounts` (active and finished, `GameCountsRow`). Spec 010: `PlayDao.removeCall` (one transaction: the Call, its wins by cascade, then the win changes; `seq` may have gaps). |
| `core/testing` | `TestDispatcherProvider`, `FakeClock`, `FakeIdGenerator`, and `MainDispatcherTest`, the base class for ViewModel tests. |
| `core/database-testing` | Shared test fakes of `core/database`'s DAOs: `FakePlayDao`, `FakePatternDao` and `FakeGameDao` (since spec 009). Used only by `commonTest` source sets (`feature/games`, `feature/play`, `feature/history`, `sharedLogic`). |
| `feature/cards` | Spec 002: `CardLabel`, `CardEntry` (the editor's typing reducer: focus, auto-advance, when a Cell is judged), `SaveCardUseCase` (validation, Drafts, duplicate Cards), load/observe/delete use cases, `DefaultCardRepository`, and `CardListViewModel` and `CardEditorViewModel`. Koin: `cardsModule`. |
| `feature/play` | Spec 003: `PlayRules` (what a Call records; which wins a Pattern or Card change adds or removes), `PatternCatalog` (`DefaultPatternCatalog`: the built-ins, then the live custom Patterns by name; spec 005), `DefaultPlayRepository` (one consistent snapshot per change), the play use cases, `FinishGameUseCase` (spec 004), and `PlayEntryViewModel` (Game detail's Play entry point, hidden once finished) and `PlayViewModel` (with the finish prompt and a `PlayEffect.Finished` effect). Spec 010: the board, `PlayEvent.TapNumber` → `TapNumberUseCase` → `PlayRules.onTap` (a number not called is called; a called number is removed, anywhere in the order, with `PlayRules.onRemove` reusing `reconcile` for the wins), `PlayUiState.board`/`isBoardEnabled`; taps queue on the write `Mutex`. The keypad, `CallEntry` and Undo are gone (spec 010 AC-11). Koin: `playModule`. |
| `feature/games` | Spec 001: nickname rules, `CreateGameUseCase`, `DefaultGameRepository`, and `HomeViewModel`, `CreateGameViewModel`, `GameDetailViewModel` (`Finished` for a finished Game). Spec 008: `UpdateGameUseCase` and `EditGameViewModel` (Create game's form and state, filled in) edit any Game's nickname and date. Spec 009: `DeleteGameUseCase`, `ObserveGameContentsUseCase`, `DeleteRules` (when "Delete game" asks first), and `GameDetailViewModel`'s `GameDetailEvent`/`GameDetailEffect` (the prompt, then `Deleted`); `HomeEvent.DeleteGame` and `HomeEffect.DeleteFailed` (a row's swipe delete, no prompt); `DeleteAllGamesViewModel` for Settings' "Delete all games" (`DeleteRules.showsDeleteAll`: two Games or more, else hidden), `DeleteAllGamesUseCase`, `ObserveGameCountsUseCase`. Koin: `gamesModule`. |
| `feature/history` | Spec 004: `DefaultHistoryRepository` (finished Games with win counts; one finished Game's play read once, since it never changes, with its nickname and date followed, since spec 008 lets them be edited), `FinishedGameMapper` (wins, Calls in order, Cards with marks and winning cells, Drafts unmarked; from the shared `WinRules`; custom Patterns from the copy made at finish), `HistoryViewModel` and `FinishedGameViewModel`. Spec 009: `DeleteFinishedGameUseCase`, and `FinishedGameViewModel`'s `FinishedGameEvent`/`FinishedGameEffect` (always asks first); `HistoryEvent.DeleteGame` and `HistoryEffect.DeleteFailed` (a row's swipe delete). Koin: `historyModule`. |
| `feature/patterns` | Spec 005: `PatternNameRules` (1–30 user-visible characters, unique ignoring case against the built-ins as shown and the other live custom Patterns), `SavePatternUseCase` (name and shape checks, the same-shape notice, "Save anyway"), load/count/delete use cases, `DefaultPatternRepository`, `PatternLibraryViewModel` and `PatternEditorViewModel` (drawing, naming, leave prompts, delete with the active Game count; the built-in names come from the screen as `BuiltInPatternNames`). Koin: `patternsModule`. |
| `sharedLogic` | **iOS umbrella.** Depends on the core modules and every feature, exports `core/common`, `core/model`, `feature/games`, `feature/cards`, `feature/play`, `feature/history` and `feature/patterns` into the static `Shared` framework, applies SKIE, and starts Koin (`initKoin()`; Swift calls `BingleKoin.shared.start()`). Binds the platform database builder. On iOS, `GamesViewModelStore`, `CardsViewModelStore`, `PlayViewModelStore`, `HistoryViewModelStore` and `PatternsViewModelStore` hand shared ViewModels to SwiftUI and clear them. |
| `sharedUI` | Compose (Android only): `BingleApp`, `ui/designsystem` (`BingleTheme`, `BingleSpacing`, `BingleSizes`, `BingleTag`, `CenteredMessage`, `BingleAlert`, `PatternPreview`, `ReadOnlyCardGrid`, which Play and the Finished game view share, and the shared text: `patternName`, `cardTitle`, `callText` and the date formatters), `ui/games` (Home, Create game, which in edit mode is also "Edit game" (spec 008), Game detail: Route + stateless Screen each; Game detail composes the cards section), `ui/cards` (cards section, Card editor with `CardGrid` and the in-app `CardKeypad`), `ui/play` (Play with the scrolling `CallBoard`, the call strip and the fixed Cards row of compact `PlayCardGrid`s, side by side when wider than tall, spec 010, `PatternPickerSheet`, `AllCallsSheet`, `BingoDialog`, and the "Finish game" top-bar menu with its confirm dialog; Game detail hosts the Play/Resume entry point), `ui/history` (`HistoryScreen` and `FinishedGameScreen`; Home's top bar opens History), `ui/settings` (`SettingsRoute` + `SettingsScreen` over `DeleteAllGamesViewModel` since spec 009; Home's top bar opens it), `ui/patterns` (`PatternLibraryScreen`, `PatternEditorScreen` with `PatternGrid`), `ui/navigation/BingleNavHost` with routes `Home`, `CreateGame`, `SetupGame(gameId)`, `SetupCards(gameId)`, `SetupPatterns(gameId)`, `GameDetail(gameId)`, `CardEditor(gameId, cardId?)`, `Play(gameId)`, `History`, `FinishedGame(gameId)`, `Settings`, `Patterns` and `PatternEditor(patternId?, fromPicker)`, `EditGame(gameId)`; finishing a Game navigates to `History` with the stack popped to Home; a Pattern saved from the picker goes back to the screen under the editor (Play, setup step 3 or Game detail) through its entry's `SavedStateHandle` ([ADR-0008](adr/0008-android-navigation-compose.md)). Spec 012: `ui/designsystem/SetupStepIndicator`; Create game is step 1 (`GameFormMode`: `SetupNew`, `SetupSaved`, `Edit`), `ui/cards/SetupCardsScreen` step 2, `ui/play/SetupPatternsScreen` step 3 (over `GamePatternsViewModel`, with `PatternPickerContent`); Game detail adds a Patterns section with "Change" and a bottom-bar Start playing / Resume; Home opens a Game at its setup step with the earlier steps under it, and each "Next" on step 1 places a fresh step 1 entry. Spec 009: `ui/designsystem/DeleteGame.kt` (the ⋮ menu, the delete prompt and its error, shared by Game detail and the Finished game view); a delete pops back to Home or History. `ui/designsystem/SwipeToRevealRow` (Foundation's `AnchoredDraggableState`: a swipe toward the start reveals "Delete" and never deletes by itself) on the Home and History rows; the screen keeps one row open. |
| `androidApp` | Thin shell: `BingleApplication` starts Koin, `MainActivity` shows `BingleApp`. |
| `iosApp` | SwiftUI app: `iOSApp` starts Koin. `Navigation/AppNavigation` holds a `NavigationStack`. Spec 012: Create game is pushed as setup step 1 (`Route.createGame`, also at launch), then `Route.setupGame(gameId, visit)` (a saved step 1; `visit` is new on each "Next", so a confirmed, locked form is never returned to), `Route.setupCards(gameId)` and `Route.setupPatterns(gameId)`; Home opens a Game at its setup step with the earlier steps under it. `DesignSystem/SetupStepIndicator`; `Features/Cards/SetupCardsView`; `Features/Play/SetupPatternsView` and `GamePatternsModel`; the picker is `PatternPickerList` with `PatternPickerActions`, shown as a sheet by `PatternPickerView` in Play and from Game detail's "Change". "Edit game" (spec 008) is a sheet from Game detail and the Finished game view (`EditGameView`/`EditGameModel`); it and step 1 (`SetupGameView`) reuse `CreateGameContent(mode:)` with `GameFormMode`. `Features/Games` has a View, a stateless Content view and an `@Observable` Model per screen. `Features/Cards` holds the cards section, which Game detail hosts, and the Card editor, presented from Game detail as a full-screen cover so no swipe skips the leave prompt. `Features/Play` holds Play (pushed as `Route.play(gameId)`; `CallBoardView`, the call strip and the fixed Cards row of compact Cards, spec 010), its Pattern picker and All calls sheets, and the Bingo! full-screen cover with interactive dismiss disabled; Game detail shows the Patterns section and a bottom-bar Start playing / Resume. Play's toolbar menu holds "Finish game"; after a finish the path becomes `[.history]`. `Features/History` holds History and the read-only Finished game view (`Route.history`, `Route.finishedGame(gameId)`); Home's toolbar opens History and Settings. `Features/Settings` and `Features/Patterns` hold Settings, the Pattern library and the Pattern editor (`Route.settings`, `Route.patterns`, `Route.patternEditor(patternId?)`, back button hidden so every way out goes through the leave prompt); the Pattern picker opens the editor as a full-screen cover over its sheet. `DesignSystem/` holds colors, `BingleTag`, `BingleTextTag`, `PatternPreview`, `BingleText` (Pattern names, Card titles, Calls), `ReadOnlyCardGridView` (shared by Play and the Finished game view) and the `LocalDate`/`LocalDateTime` ↔ `Date` bridge. The Xcode group is file-system-synchronized, so new Swift files need no `project.pbxproj` edit. A build phase runs `:sharedLogic:embedAndSignAppleFrameworkForXcode`. Spec 009: `DesignSystem/DeleteGame.swift` (the "…" menu and the delete alerts, shared by Game detail and the Finished game view, and `DeleteSwipeAction`, `.swipeActions` with no full swipe, on the Home and History rows); `Features/Settings/SettingsModel` (over `DeleteAllGamesViewModel`) and the "Data" section with its warning, error and a fading confirmation banner. |

**Languages (spec 011):** English (default) and Spanish. Compose reads `sharedUI/.../composeResources/values/` and `values-es/`; the launcher name is in `androidApp/src/main/res/values-es/`. SwiftUI reads `iosApp/iosApp/Localizable.xcstrings` and `InfoPlist.xcstrings` (home-screen name), with `es` in the project's `knownRegions`. `TranslationCompletenessTest` (`sharedUI` host tests) checks both platforms. The built-in Pattern names in every language are in `feature/patterns` `BuiltInPatternNameCatalog`, for the custom-name check.

### Target
| Module | Role |
|---|---|
| `build-logic/convention` | Convention plugins: `bingle.kmp.library`, `bingle.kmp.feature`, `bingle.compose.library`, `bingle.android.application`. |
| `core/common` | Dispatchers, `AppResult`/`AppError`, logging. |
| `core/model` | Pure domain types: `BingoCard`, `Cell`, `Game`, `Call`, `WinPattern`. |
| `core/database` | Room KMP: entities, DAOs, migrations ([ADR-0004](adr/0004-room-kmp-local-db.md)). |
| `core/network` | Ktor client. Arrives together with auth/sync. |
| `core/auth` | `AuthRepository` interface plus platform provider bridges (Google and Facebook). |
| `core/testing` | Fakes, the fixture loader, and test dispatchers. |
| `core/database-testing` | Fakes of `core/database`'s DAOs, shared by tests. |
| `feature/games` | Create, list and edit games. |
| `feature/play` | Call entry, auto-marking, and win detection. |
| `feature/cards` | Manual card create, edit, and delete through the shared card editor (spec 002). Card import (OCR, parse, review in the card editor, save; [ADR-0006](adr/0006-on-device-ocr-mlkit-vision.md)) follows in spec 006; whether it stays here or gets its own `feature/import` is decided in that spec's plan. |
| `feature/auth` | Sign up, log in, log out. |
| `feature/history` | Finished games list and read-only finished-game view (spec 004). |
| `feature/patterns` | Pattern library and pattern editor for custom patterns (spec 005). `WinPattern` in `core/model` is data (named sets of cells), so `feature/play` uses custom patterns without depending on this module. |
| `sharedLogic` | **iOS umbrella.** Depends on every `core/*` and `feature/*` module, `export`s them into `Shared.framework`, starts Koin, and configures SKIE ([ADR-0005](adr/0005-skie-for-swift-interop.md)). |
| `sharedUI` | Compose screens and the design system for Android. |
| `konsist-tests` | Architecture tests that enforce [architecture rules](standards/architecture-rules.md). |

## Inside a feature module (Target)
```
feature/<name>/src/
├── commonMain/kotlin/com/beam/bingle/feature/<name>/
│   ├── domain/        # use cases, pure logic, repository interfaces
│   ├── data/          # repository implementations, mappers
│   ├── presentation/  # <Screen>ViewModel, <Screen>UiState, <Screen>Event
│   ├── platform/      # interfaces for platform capabilities (camera, OCR, PDF…)
│   └── di/            # <Name>Module.kt (Koin)
├── androidMain/       # actual platform implementations
├── iosMain/
└── commonTest/        # domain + ViewModel tests
```

## Data flow (Target)
1. A UI event goes to the ViewModel (`onEvent(Event)`).
2. The ViewModel calls a use case, then the repository, then the DAO or API.
3. The repository exposes `Flow<T>`. The ViewModel maps it into a `StateFlow<UiState>`.
4. **Android:** `collectAsStateWithLifecycle()` in Compose.
5. **iOS:** SKIE exposes `StateFlow` as an `AsyncSequence`, which a SwiftUI `@Observable` wrapper collects in a `.task {}`.

## Platform capabilities (Target)
Each capability is declared as an interface in `commonMain` and implemented per platform, then bound in Koin. `expect`/`actual` is reserved for trivial values such as the platform name.

| Capability | Android | iOS |
|---|---|---|
| Text recognition | ML Kit Text Recognition v2 | Apple Vision `VNRecognizeTextRequest` |
| PDF rendering and text | `PdfRenderer` | PDFKit |
| Camera / picker | CameraX / Photo Picker | `PHPicker` / `UIImagePickerController` |
| Google sign-in | Credential Manager | GoogleSignIn SDK |
| Facebook sign-in | Facebook Login SDK | Facebook Login SDK |
