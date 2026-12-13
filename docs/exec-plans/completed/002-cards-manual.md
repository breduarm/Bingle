# Exec plan 002: cards-manual
Spec: ../../specs/002-cards-manual/spec.md · Plan: ../../specs/002-cards-manual/plan.md · Branch: feat/002-cards-manual (step 2a), then feat/002-cards-editor-logic (2b) and feat/002-cards-ui (2c)

## Progress
- [x] 2026-12-13: plan 002 approved by the owner, together with the DB migration 1 → 2 (auto-migration that adds `cards`) and `androidx.room:room-testing` as a test-only dependency
- [x] 2026-12-13: step 2a on `feat/002-cards-manual`. Card types and rules in `core/model`, `CardEntity`/`CardDao` and the v2 auto-migration, and `feature/cards` domain, data and DI. 240 test runs pass on both platforms, there are no build warnings, and the iOS app builds
- [x] 2026-12-13: step 2b on `feat/002-cards-editor-logic`. `CardEntry` reducer (test-first), `CardListViewModel`, `CardEditorViewModel`, the Koin bindings and the iOS `CardsViewModelStore`. Tests pass on the Android host and the iOS simulator
- [x] 2026-12-13: step 2c on `feat/002-cards-ui`. Game detail cards section, Card editor, grid and keypad on Android and iOS. Android smoke run on the API 35 emulator: add, auto-advance, flags with reasons, save, draft, reopen, delete. The iOS app launches on the simulator
- [x] manual checklist (owner): AC-1–3, 8, 16–19, 26, 32–36, 42, 44 on API 35, API 26 and the simulator; small screens; TalkBack and VoiceOver on the grid. Signed off by the owner

- [x] 2026-12-13: PRs #9, #10 and #11 merged; spec 002 Done

## Decision log
- 2026-12-13: new `feature/cards` module. Game detail is composed in the app layer from `feature/games` (header) and `feature/cards` (cards section), keeping `feature → core` only.
- 2026-12-13: card rules (kinds, validation, drafts) are pure functions in `core/model`, because specs 003 and 006 need them.
- 2026-12-13: in-app numeric keypad instead of the system keyboard, so auto-advance, FREE and judging timing live in tested shared code.
- 2026-12-13: Cells stored as one encoded text column; kind and draft state are derived on read, never stored.
- 2026-12-13: iOS Card editor is a `fullScreenCover`, so no swipe can skip the leave prompt.

- 2026-12-13 (2a): the migration test writes a real v1 database file and lets Room migrate it, on both platforms. `room-testing` was approved but not added, because it isn't needed.
- 2026-12-13 (2a): `SaveCardUseCase` checks duplicates whenever the layout is valid, whichever button was used; only a still-invalid Draft and "Save anyway" skip it. An edit keeps the Card's id and `createdAt`, and an edit of a vanished Card returns `CardNotFound`.
- 2026-12-13 (2a): `observeCards` fails its flow on a storage error or unreadable row; the 2b ViewModels must `.catch` it into an Error state, as in 001.

- 2026-12-13 (2b): the editor's interface fills gaps in the plan sketch, with no change in behavior:
  - `Digit(value: Int)` instead of a `Char`, because a Kotlin `Char` reaches Swift as a `UInt16`.
  - `MakeFree(index)` and `MakeNumber(index)` carry the Cell, so a Cell's accessibility action can target any Cell, not only the focused one. The state exposes `focusedIndex` for the keypad.
  - `KeepEditing` closes any dialog, including "Cancel" in the delete confirmation. Back while a dialog is open does the same.
  - `isLuckyNumbers: Boolean` instead of `kindTag: CardKind?`, as in `CardRow`, so the UI never compares kinds.
  - `CellUi.isMissing` points out empty Cells after a refused Save (AC-28), until each one is filled.
  - `EditorError.LoadFailed`: a Card that can't be read, has vanished, or belongs to another Game. Leaving then closes at once.
- 2026-12-13 (2b): the editor's "Lucky numbers" tag follows the FREE Cells live, even while some Cells are still empty: the layout is judged as if every non-FREE Cell held a number (`CardRules.prospectiveKind` in `core/model`, which `CardValidation.kind` shares, so the rule exists once). The card list still shows the tag only on valid Cards (AC-7).
- 2026-12-13 (2b): a label longer than 20 characters can't be entered (AC-15): `LabelChanged` beyond the limit is ignored, so the field stops at 20.
- 2026-12-13 (2b): Backspace empties the focused number Cell (a Cell holds at most one pending digit, so that is also the digit being typed). Focus never moves back.
- 2026-12-13 (2b, review): a leave prompt judges the layout as if committed but leaves the entry alone, so "Keep editing" keeps a Cell still being typed unjudged and ready for its next digit (AC-35). Discard works only from a leave prompt, Delete only with no dialog open, Close is sent once, and a Cell index outside the grid is ignored.

- 2026-12-13 (2c): `CellUi` also carries each Cell's column, row and allowed range, so both apps build "B, row 2, 22, out of range 1 to 15" without re-implementing the column ranges in Swift.
- 2026-12-13 (2c): Game detail on Android is one lazy list: the Game header, then the card rows, so 36 Cards scroll smoothly (AC-8). "Add card" is the floating action button on Android and a toolbar button on iOS, plus a button in the iOS empty state.
- 2026-12-13 (2c): the reason for each flagged Cell is listed in text under the grid; the Cell itself shows a "!" marker and an error border.

## Surprises / blockers
- (2c) The keypad, as Scaffold's bottom bar, sat under the gesture navigation bar until it applied `navigationBarsPadding()` itself.
- (2c) The installed iPhone SE (3rd generation) simulator runtime is below the app's deployment target, so it can't be used for the small-screen check. The smallest supported simulator here is the iPhone 16e.
- (2c) Xcode also adds empty `explicitFileTypes` / `explicitFolders` keys to `project.pbxproj` (format only). Still never committed.
- Room enforces foreign keys on both platforms (checked by test), so the `cards → games` cascade is live.
- Kotlin/Native rejects a comma in a backtick test name. Use "and" instead.
- `project.pbxproj` has an uncommitted Xcode re-sort (reorder only, checked 2026-12-12). Never commit it.

## Next session should start by
- Spec 002 is Done. Next is spec 003 (play): draft its spec first. The forward notes in spec 002 (win detection per kind, Drafts never played, editing after Calls) feed into it.
- In 2b's tests, "99" can't be typed in B or I: "9" completes at once (AC-18). Out-of-range values that can't be typed reach the editor only pre-filled (AC-14).
