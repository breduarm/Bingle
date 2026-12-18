# Exec plan 014: lucky-numbers
Spec: ../../specs/014-lucky-numbers/spec.md · Branches: feat/014-lucky-numbers (PR 1), feat/014-shared-logic (PR 2), feat/014-android-ui (PR 3), feat/014-ios-ui (PR 4)

## Progress
- [x] 2026-12-17: spec approved; plan approved (migration 4→5 deleting old lucky Cards, `room-testing` test dependency, `PatternNameRules` moved to `core/common`, built-in-named lucky Patterns keep the text of the language at creation)
- [x] 2026-12-17: PR 1 core and data (#53, merged): kinds stored, lucky built-ins, `LuckyPatterns`, `WinRules`, schema v5 + `MIGRATION_4_5`, `PatternDao.saveLuckyCard`, `PatternNameRules` in `core/common`, docs
- [x] 2026-12-18: PR 2 shared domain and ViewModels: lucky Card editor (route, choice, name prompt), lists by kind, `SetupStep.LuckyCards`, Game-scoped lucky Patterns in Play and the picker, lucky library and editor, history tags, iOS stores
- [x] 2026-12-18: PR 3 Android UI: setup step 3, lucky Card editor (choice sheet, route marks, shape preview, name dialog), Game detail sections, picker and step 4 sections, library section and lucky Pattern editor (locked shape, ShapeTaken), Play / Card detail / Bingo! / Finished game tags, en + es strings; emulator run
- [x] 2026-12-18: PR 3 merged (#55)
- [x] 2026-12-18: PR 4 iOS UI (#56, merged): the same screens in SwiftUI (setup step 3 as `SetupCardsView(lucky:)`, choice sheet, route-marked Cells, shape preview, name sheet, Game detail sections, picker and step 4 sections, library section, lucky Pattern editor, Play / Card detail / Bingo! / Finished game), String Catalog en + es; simulator run in English and Spanish

- [x] 2026-12-18: wrap-up: spec Done, this plan moved to completed
- [ ] The client reviews the new Spanish strings (AC-35)
- [ ] The owner checks TalkBack and VoiceOver on a device

## Decision log
- 2026-12-17: a Game's lucky Patterns are derived from its valid lucky Cards and won lucky Patterns, not stored (plan, Data).
- 2026-12-17: a new lucky shape is activated on save only once the Game's setup is done, so "no active Pattern" still means "setup not finished" (AC-33).
- 2026-12-17: `room-testing` was **not** added after all: `core/database` already tests migrations by writing a real older file (`VERSION_n_SQL` + `writeDatabase`) and opening it with Room, so 4 → 5 uses the same harness (`VERSION_4_SQL`). No new dependency.
- 2026-12-17: `saveLuckyCard` lives in `PatternDao`, not `CardDao` (an interface, no transactions), so the lucky name and shape uniqueness checks are in one place.
- 2026-12-17: until PR 2, every Card is saved as regular and the regular editor shows no lucky tag (spec 014 AC-8).
- 2026-12-18: the plan's `LuckyPatternSource` became methods of `feature/cards`' `CardRepository` (`observeLuckyPatterns`, `customPatterns`, `activePatternIds`, `saveLucky`), which already wraps the DAOs; `RegularPatternNames` is passed to the editor as a Koin parameter.
- 2026-12-18: signatures that differ from plan.md: `SaveCardUseCase(…, kind, patternName, builtInPatternNames: List<String>)` (the editor holds `RegularPatternNames`); `PatternPickerRules.open(active, known, firstTime)`, with the Game's lucky Patterns already in `known` (`PlayData.patterns`) instead of a `gameLucky` argument. `firstTime` is set only by setup's Patterns step, so a Game left with no active Pattern after setup still opens its picker empty (spec 003 Q2).
- 2026-12-18: a lucky shape matches a regular Pattern's shape with or without the center, since a lucky Card's FREE center is not one of its Cells (spec 014 edge case: 24 numbers and the center FREE is "Blackout").
- 2026-12-18: Game-scoped lucky Patterns are applied once, in `ObservePlayUseCase` (`PlayData.patterns`), so wins, the picker, the active list and Bingo! all agree (AC-13, AC-32).
- 2026-12-18: the regular and lucky built-in names stay plain strings; a new lucky Pattern named after a regular built-in takes the name in the app's language at that moment (plan, approved).
- 2026-12-18: until PRs 3 and 4, `SetupStep.LuckyCards` resumes at the Patterns screen and the two new dialogs (`NameLuckyPattern`, `ShapeTaken`) render nothing on either platform; neither can be reached before the lucky screens exist (superseded on Android by PR 3 and on iOS by PR 4). Swift previews pass the new fields explicitly (Kotlin defaults aren't visible to Swift).
- 2026-12-18: PR 3 replaces the Android bridges: `SetupStep.LuckyCards` opens setup step 3, and both dialogs render. A win names a lucky Pattern as "Name (Lucky numbers)" in text (Bingo!, Card detail, Play chips, Finished game), the tag being a word, not a color. Lucky Card rows carry the "Lucky numbers" tag everywhere they are listed (AC-9), under a "Lucky numbers" heading too; in Play's Cards row it sits under the Card. Game detail splits regular and lucky active Patterns through `GamePatternsUiState.activeRegular` / `activeLucky`, so iOS renders the same groups.
- 2026-12-18: PR 4: the iOS stores' `newLuckyCardEditor` / `newLuckyPatternEditor` are renamed `luckyCardEditor` / `luckyPatternEditor`: Objective-C treats a `new…` method as a constructor, so Kotlin/Native exported them to Swift as `doNew…`.
- 2026-12-18: PR 4: iOS asks the new lucky Pattern's name in a sheet, not an alert. An alert closes on any button, so a refused name (empty, taken) would hide the prompt; the sheet stays open and shows why under the field, as Android's dialog does. A swipe down is "Keep editing". It waits for an alert to finish closing before it opens ("Save anyway" on the duplicate warning leads straight to it), and can't be dismissed or edited while the save runs, when the ViewModel ignores events.
- 2026-12-18: found on the emulator: the lucky Pattern editor drew the center as FREE. `PatternCellUi.isCenter` is now false for a lucky Pattern (AC-30a), with a ViewModel test.

## Surprises / blockers
- …

## Next session should start by
- Nothing left to build. Open: the client's review of the Spanish strings and the owner's TalkBack / VoiceOver check; tick them here when done. Next feature: spec 006 import, when the owner says go.
