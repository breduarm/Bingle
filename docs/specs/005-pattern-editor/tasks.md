# Tasks 005: Pattern editor

Tasks are small and ordered, so each can be checked off on its own. Each is tagged with the acceptance criteria it serves, and `[P]` marks tasks that can run in parallel.

## 5a: Storage, Play and History (PR 1)
### Rules and helpers
- [x] `NameOrderTest` first, then `NameOrder`, the `expect`/`actual` locale comparator in `core/common` (AC-3)
- [x] `PatternRulesTest` first, then `PatternRules` in `core/model`: name key, shape rules (AC-11, AC-14, AC-15). The name length, empty and taken checks move to 5b (see the exec plan)
- [x] `WinRulesTest`: custom-shape cases for the center on standard and lucky Cards (AC-29)

### Storage (migration approved before starting)
- [x] `PatternMapperTest` first: shape encoding, entity ↔ `WinPattern` (AC-22, AC-26)
- [x] `CustomPatternEntity`, `FinishedGamePatternEntity`, `PatternMapper.kt`
- [x] `PatternDaoTest` first: save/update, live names ignoring case, reuse of a deleted name, soft delete clears unfinished Games only and keeps wins, active Game count, reopen (AC-14, AC-16, AC-22, AC-24, AC-25, AC-31)
- [x] `PatternDao`; `BingleDatabase` version 4 with `AutoMigration(3, 4)`; schema `4.json`
- [x] `MigrationTest`: 3 → 4 keeps Games, Cards, Calls and wins
- [x] `PlayDaoTest` first: finish copies referred custom Patterns; a later edit or delete leaves the copy (AC-26)
- [x] `PlayDao.finishGame` copy, `loadFinishedPatterns`
- [x] `FakePatternDao` in `core/database-testing`; `FakePlayDao` gains `loadFinishedPatterns`

### Play
- [x] `DefaultPatternCatalogTest` first, then `DefaultPatternCatalog` replacing `BuiltInPatternCatalog`; bind `PatternDao` (AC-3, AC-22, AC-27)
- [x] `PlayRulesTest`: a changed shape re-checks wins (AC-23)
- [x] `PlayViewModelTest` first: catalog change reconciles; custom Patterns in the picker; `PatternCreated` selects it, also when it arrives later; no active Pattern left opens the picker (AC-23, AC-25, AC-27, AC-28)
- [x] `PlayEvent.PatternCreated`, `PatternPickerUi.canCreate`

### History
- [x] `FinishedGameMapperTest` first: custom wins and active Patterns from the copy (AC-26)
- [x] `FinishedGame.customPatterns`, `DefaultHistoryRepository` reads the copy, mapper resolves it
- [x] `/verify`, then open PR 5a

## 5b: `feature/patterns` (PR 2)
- [x] New `feature/patterns` module (`bingle.kmp.feature`), `settings.gradle.kts`
- [x] `PatternNameRulesTest` and `SavePatternUseCaseTest` first, then `PatternNameRules`, `SavePatternUseCase` and the other use cases (AC-11 to AC-17, AC-24)
- [x] `PatternRepository` and `DefaultPatternRepository`, with tests (AC-3, AC-14, AC-22, AC-24)
- [x] `PatternLibraryViewModelTest` first, then `PatternLibraryViewModel` (AC-3, AC-4, AC-6, errors)
- [x] `PatternEditorViewModelTest` first, then `PatternEditorViewModel`: toggle, clear, name, save, same shape, leave prompts, delete, errors, double save (AC-7 to AC-24)
- [x] `patternsModule`, `PatternsModuleTest`; `appModules` and `AppModulesTest`; `sharedLogic` exports `feature:patterns`; iosMain `PatternsViewModelStore`
- [x] `/verify`, then open PR 5b

## 5c: Screens (PR 3)
### Shared helpers (tech debt #10)
- [x] Android: move `patternName`, the date formatters and the Card title helper to `ui/designsystem`; Play and History unchanged
- [x] iOS: move `PlayText.patternName`, `PlayTag` and the date helpers to `DesignSystem/`; Play and History unchanged

### Android UI
- [x] `ui/settings/SettingsScreen`; Home's "Settings" action (AC-1, AC-2)
- [x] [P] `ui/patterns/PatternLibraryScreen` (built-ins, custom, empty, error), with previews (AC-3 to AC-7)
- [x] [P] `PatternGrid` and `PatternEditorScreen` (name, count, Clear, Save, Delete, prompts, errors), with previews (AC-8 to AC-24)
- [x] Routes `Settings`, `Patterns`, `PatternEditor(patternId?)`; picker "New pattern" with the result back to Play (AC-28)
- [x] Strings and accessibility

### iOS UI
- [x] `Features/Settings/SettingsView`; Home's Settings button (AC-1, AC-2)
- [x] [P] `Features/Patterns`: `PatternLibraryView`/`PatternLibraryModel`, with previews (AC-3 to AC-7)
- [x] [P] `PatternGridView` and `PatternEditorView`/`PatternEditorModel`, with previews (AC-8 to AC-24)
- [x] `AppNavigation` `.settings`, `.patterns`, `.patternEditor(patternId?)`; picker "New pattern" as a full-screen cover with `onSaved` (AC-28)
- [x] `Localizable.xcstrings` and accessibility

## Wrap-up
- [x] `/verify` passes
- [ ] *(Partly done 2026-12-14 by the agent: library, editor, taken name, same shape, leave prompt, picker round trip on both platforms, delete while a Game uses it on Android. Left for the owner: edit while a Game with Calls uses it, a finished Game after an edit, airplane mode, 50 custom Patterns.)* Ran on the emulator and the simulator: library, editor, picker round trip, edit and delete while a Game uses the Pattern, a finished Game after an edit; airplane mode (AC-32); 50 custom Patterns (AC-33); screenshots captured
- [x] Docs updated: ARCHITECTURE.md (`feature/patterns`, schema v4, soft delete and the copy at finish), screen flow, spec 001 AC-5 and spec 003's non-goal point to 005, tech debt #10 paid, CLAUDE.md map
