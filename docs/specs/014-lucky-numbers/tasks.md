# Tasks 014: Lucky numbers mini game

## PR 1: core and data
- [x] Failing tests: `LuckyBuiltInPatternTest` (AC-29a), `LuckyPatternsTest` (AC-11, AC-13, AC-14), `WinRulesTest` updates (AC-20 to AC-23)
- [x] `CardKind` stored on `BingoCard`; remove the layout-derived kind (`CardValidation.kind`, `CardRules.prospectiveKind`, `kindFor`) (AC-8)
- [x] `PatternKind`, `WinPattern.kind`, `isBuiltIn`; `LuckyBuiltInPattern`; `LuckyPatterns`; `WinRules` (AC-20 to AC-23, AC-29a)
- [x] Move `PatternNameRules` / `PatternNameProblem` to `core/common`; update `feature/patterns` and Swift references (R3)
- [x] Failing tests: `LegacyLuckyRuleTest`, `MigrationTest` 4→5 (AC-34)
- [x] Schema v5 entities + `Migration(4, 5)`; export `5.json`; register the migration in the shared `build()` (AC-34)
- [x] `PatternDao.saveLuckyCard` (in `PatternDao`, so the lucky name and shape checks live in one DAO), `PatternDao` kind-aware queries and name/shape checks, `GameDao` `luckyCardCount`, `PlayDao.finishGame` copies `isLucky`, with DAO tests (AC-11, AC-16, AC-29, AC-31, AC-33)
- [x] Mappers: `isLucky` ↔ `CardKind` / `PatternKind`; fakes in `core/database-testing`
- [x] Callers compile: existing Cards are saved as `REGULAR`, everything else is unchanged in behavior
- [x] Docs: bingo rules, glossary, ARCHITECTURE (schema v5), "replaced by spec 014" notes in 002, 003, 005, 008 (012's AC-15 note goes with PR 2)
- [x] `/verify`, PR 1

## PR 2: shared domain and ViewModels
- [x] [P] `feature/cards`: `CardEntry` route (AC-7b, AC-7c) test-first
- [x] [P] `feature/cards`: `SaveCardUseCase` kind, lucky Pattern find/create/name, activation (AC-7d, AC-8, AC-10 to AC-12, AC-16, AC-29) test-first
- [x] `feature/cards`: `CardEditorViewModel` lucky mode, choice, preview, name prompt (AC-6, AC-7, AC-7a, AC-12); `CardListViewModel` by kind (AC-3, AC-4, AC-9)
- [x] [P] `feature/games`: `SetupStep.LuckyCards`, `SetupRules` (AC-33); Game detail state (AC-25, AC-26)
- [x] [P] `feature/play`: catalog with both kinds; `PlayRules` kind matching (AC-21, AC-22, AC-24); `PatternPickerRules` sections and defaults (AC-15 to AC-18, AC-32); `PlayCardMapper` order and tag (AC-27)
- [x] [P] `feature/patterns`: library lucky section, lucky editor mode, lucky save rules (AC-30 to AC-31)
- [x] [P] `feature/history`: lucky tag on Cards and wins (AC-28)
- [x] Everything that reads Patterns follows their kind: `DefaultPatternCatalog`, `ObservePatternLibraryUseCase`, `SavePatternUseCase` (names unique within a kind, AC-30a); history and play resolve `LuckyBuiltInPattern.of` as well as `BuiltInPattern.of` (from the PR 1 review)
- [x] `SaveCardUseCase`: the duplicate check compares Cards of the same kind only (AC-10); the editor's `isLuckyNumbers` follows its mode
- [x] `sharedLogic`: Koin and iOS stores
- [x] `/verify`; PR 2 open

## PR 3: Android UI
- [x] Setup step 3 route and "Step N of 4" (AC-1 to AC-5)
- [x] Card editor lucky mode: Pattern choice, route outline, shape preview, name dialog; regular editor without the lucky tag (AC-6, AC-7 to AC-7d, AC-12)
- [x] Game detail Lucky numbers section (AC-25, AC-26)
- [x] Picker sheet and setup step 4 sections (AC-15 to AC-18)
- [x] Library lucky section, lucky Pattern editor (AC-30 to AC-31)
- [x] Play Cards row, Card detail, Bingo!, Finished game tags (AC-24, AC-27, AC-28)
- [x] Strings `values` + `values-es` (AC-35); semantics checked in the accessibility tree (uiautomator)
- [ ] TalkBack check on a device by the reviewer
- [x] Emulator run with screenshots
- [x] `/verify`, PR 3

## PR 4: iOS UI
- [x] The same screens in SwiftUI (AC-1 to AC-33)
- [x] String Catalog `en` + `es` (AC-35); labels checked in the simulator's accessibility tree
- [ ] VoiceOver check on a device by the reviewer
- [x] Simulator run with screenshots; `/verify`, PR 4

## Wrap-up
- [x] Screen flow updated (PR 3; it describes both platforms)
- [ ] Spec `Done`; exec plan to `completed/`
- [ ] Client reviews the new Spanish strings
