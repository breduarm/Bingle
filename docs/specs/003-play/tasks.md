# Tasks 003: Play

Keep tasks small and ordered, so each can be checked off on its own. Tag each task with the acceptance criteria it serves. Mark tasks that can run in parallel with `[P]`.

## 3a: Model, rules and storage (PR 1)
### Domain (`core/model`, test-first)
- [x] Write failing `CallsTest` for the letter of each range boundary (AC-17)
- [x] Implement `Calls`
- [x] Write failing `BuiltInPatternTest`: shapes of Single line (12), Four corners, X (9 cells), Blackout (25), stable ids (AC-5)
- [x] Implement `PatternId`, `PatternName`, `WinPattern`, `BuiltInPattern`, `Win`
- [x] Write failing `WinRulesTest`: marks per kind, completion per kind, a Draft never completes (AC-16, AC-18, AC-25)
- [x] Implement `WinRules`

### Data (`core/database`)
- [x] Move the Card mapping and the Cells encoding from `feature/cards` to `core/database`, with its tests unchanged. `core/database` depends on `core/model`, and `DefaultCardRepository` uses the moved mapping (decision 5)
- [x] Add `CallEntity`, `ActivePatternEntity`, `WinEntity`, and `PlayDao` with its transactions
- [x] `BingleDatabase` version 3 with `AutoMigration(2 → 3)`; commit `schemas/…/3.json`
- [x] Write `PlayDaoTest`: call order, a repeated number is refused, undo deletes the last Call and its wins, a Card delete removes its wins, survives reopen (AC-22, AC-32, AC-34)
- [x] Write `MigrationTest.\`2 to 3 keeps games and cards and adds play tables\``

### Module
- [x] Create `feature/play` (`bingle.kmp.feature`, plus `core:database`); add it to `settings.gradle.kts`, and add the `sharedLogic` dependency, `export`, and `PlayDao` binding
- [x] `/verify`, then open PR 3a

## 3b: Play logic and ViewModels (PR 2)
### Domain (`feature/play`, test-first)
- [ ] Write failing `CallEntryTest` (AC-11, AC-12)
- [ ] Implement `CallEntry`
- [ ] Write failing `PlayRulesTest.onCall`: out of range, already called, all called, marked-card count, new wins, won Pattern not again, Drafts never win, 36 Cards (AC-13 to AC-17, AC-19, AC-20, AC-24, AC-26, AC-28)
- [ ] Write failing `PlayRulesTest.reconcile`: activation wins with the latest Call, edited Card wins or loses, deactivation keeps wins, nothing without Calls (AC-8, AC-9, AC-29 to AC-32)
- [ ] Implement `PlaySnapshot`, `CallOutcome`, `WinChanges`, `PlayRules`
- [ ] `PatternCatalog` with the built-in implementation; `PlayRepository` and `DefaultPlayRepository`, with a fake-DAO test
- [ ] Use cases: observe play and entry, enter a call, undo, set active Patterns, reconcile wins

### Presentation
- [ ] Move `MainDispatcherTest` to `core/testing`, delete the two copies, and mark tech debt #8 paid
- [ ] `PlayEntryViewModel` + `PlayEntryUiState`, with tests (AC-1 to AC-3)
- [ ] `PlayViewModel` + `PlayUiState` + `PlayEvent`, with tests for every transition in the plan's test strategy (AC-4 to AC-34, save failures)
- [ ] `playModule`, `PlayModuleTest`, `appModules` and `AppModulesTest`; iosMain `PlayViewModelStore`
- [ ] `/verify`, then open PR 3b

## 3c: Screens (PR 3)
### Android UI
- [ ] [P] `ui/play`: `PlayScreen` (Route + Screen), `CallKeypad`, `PlayCardGrid`, previews
- [ ] [P] `PatternPickerSheet`, `BingoDialog`, all-Calls sheet
- [ ] `Play(gameId)` route; Game detail Play/Resume entry point (AC-1 to AC-3)
- [ ] Strings and accessibility: Cell descriptions, Bingo! announcement, 48dp keys

### iOS UI
- [ ] [P] `Features/Play`: `PlayView`/`PlayModel`, `CallKeypadView`, `PlayCardGridView`
- [ ] [P] `PatternPickerView`, `BingoView` (full-screen cover, dismiss disabled), all-Calls sheet
- [ ] `AppNavigation` `.play(gameId)`; `GameDetailView` Play/Resume entry point and `onPlay`
- [ ] `Localizable.xcstrings` and accessibility

## Wrap-up
- [ ] `/verify` passes
- [ ] Ran on the emulator and the simulator (including 36 Cards and a small screen), screenshots captured
- [ ] Docs updated: spec status, ARCHITECTURE.md (`feature/play`, schema v3), CLAUDE.md map, screen flow (picker as a sheet), glossary (`Win` is stored per Card and Pattern)
