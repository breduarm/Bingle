# Exec plan 005: Pattern editor
Spec: ../../specs/005-pattern-editor/spec.md · Plan: ../../specs/005-pattern-editor/plan.md · Branch: feat/005-pattern-editor (5a), then one branch per PR

## Progress
- [x] 2026-12-14: tech debt #9 paid first (`core/database-testing`, PR #23)
- [x] 2026-12-14: spec approved (all open questions as proposed); plan approved, with the 3 → 4 migration
- [x] 2026-12-14: 5a code and tests done (storage v4, `PatternDao`, finish copy, `DefaultPatternCatalog`, `PatternCreated`, History reads copies); build, all tests and the iOS app build pass
- [x] 2026-12-14: 5a reviewed (code-reviewer), fixes applied, `/verify` passed (930 tests, iOS app build); PR opened
- [x] 2026-12-14: 5b code and tests done (`feature/patterns`, wired into `sharedLogic`, `PatternsViewModelStore`)
- [x] 2026-12-14: 5b reviewed (code-reviewer), fixes applied, `/verify` passed (1094 tests, iOS app build); PR opened
- [x] 2026-12-14: 5c screens on both platforms and tech debt #10; run on the Android emulator and the iOS simulator (library, editor, taken name, same shape, leave prompt, picker round trip, delete while active)
- [x] 2026-12-14: PR 5c (#26) reviewed and merged. The owner checked the remaining items: edit while a Game with Calls uses the Pattern, a finished Game after an edit, airplane mode, 50 custom Patterns.
- [x] 2026-12-14: spec 005 closed out (spec Done, this exec plan archived).

## Decision log
- 2026-12-14: custom Patterns are soft-deleted rows; a finished Game copies the custom Patterns it refers to at finish (plan: Approach). Chosen over Pattern versioning, which would have to re-point active Games and their wins on every edit.

- 2026-12-14: `core/model` can't count user-visible characters (`graphemeLength` is in `core/common`, and `core/model` depends on nothing). So `PatternRules` keeps only the name key, `NAME_MAX_LENGTH` and the shape rules; the empty / too long / taken checks (`PatternNameProblem`) go to `feature/patterns` in 5b, as Game nickname rules sit in `feature/games`. Same behavior as planned.
- 2026-12-14: an unreadable custom Pattern row (or copy) is left out of the catalog and the Finished game view instead of failing them, as spec 004 does for wins it can't draw.
- 2026-12-14: `PatternDao.save` refuses to save to a deleted Pattern's id (`PatternDeletedException`, checked before the name), so a stale editor can't bring a deleted Pattern back; an update keeps the stored creation time.
- 2026-12-14: `DefaultPatternCatalog` uses `NameOrder` directly instead of an injected comparator (plan sketch). It's a pure, stateless comparator, and `NameOrderTest` covers it on both platforms; the catalog test only uses names whose order every locale agrees on.
- 2026-12-14 (review): `PlayEvent.PatternCreated` waits for Play's first load, opens a closed picker only when no Bingo! dialog or finish prompt is up, and is ignored while the selection saves. The screen must not send `DismissPicker` while the editor is over the picker (5c).

- 2026-12-14 (5b): the library and editor use the real `DefaultPatternRepository` over `FakePatternDao` in their tests, so the DAO's name and delete rules run there too; no separate fake repository.
- 2026-12-14 (5b): a name over 30 characters can be typed and is refused on Save (AC-13), unlike the Card label, whose input stops at its limit; `nameLength` lets the screen show a counter.
- 2026-12-14 (5b, after review): the leave prompt is decided at once, like the Card editor's: the editor keeps the live custom Patterns (observed) and runs the pure `PatternCheck.of`; if they couldn't be read it offers Save, which reports its own error. The delete prompt opens at once and fills in the active Game count when read (null if that fails). This removes two races where an async read could act on stale input or reopen a dialog after close.
- 2026-12-14 (5b, after review): a save that finds the Pattern deleted meanwhile shows `SAVE_FAILED`, as the Card editor does; `NOT_FOUND` only means the Pattern couldn't be opened.
- 2026-12-14 (5c): Android hands a Pattern saved from the picker back to Play through the `Play` entry's `SavedStateHandle` (`PatternEditor(fromPicker = true)`), as planned. The shared alert layout (`BingleAlert`) and the shape preview (`PatternPreview`) moved to `ui/designsystem` so the Card editor, the picker and the new screens share them.
- 2026-12-14 (5c): on iOS the picker presents the editor itself as a full-screen cover over its sheet; the library pushes it as `Route.patternEditor` with the back button hidden. Delete sits at the bottom of the iOS editor, as in the Card editor, and in the overflow menu on Android, as the plan says.
- 2026-12-14 (5c, after review): the iOS `PatternEditorView` makes its model on first appearance, not in `init`, because the picker's cover rebuilds it on every Play change. Opening the editor is allowed only from the library (`path.last == .patterns`), and Home's History and Settings only from Home itself.
- 2026-12-14 (5c): the iOS name field is filled from the shared state only once the Pattern has loaded. Syncing on every echo dropped letters typed quickly (found in the simulator run).
- 2026-12-14 (5b): the plan's interface sketch differs from the code in names and shape only; plan.md has an "As built (5b)" note.

## Surprises / blockers
- None yet.

## Next session should start by
- Nothing: spec 005 is done.
