# Exec plan 008: Game and Card adjustments
Spec: ../../specs/008-game-card-adjustments/spec.md · Plan: ../../specs/008-game-card-adjustments/plan.md · Branches: feat/008-empty-cells-free (8a), feat/008-edit-game (8b), feat/008-launch-create-game (8c)

## Progress
- [x] 2026-12-14: spec approved (client answers: finished Games editable, the date editable, Create game at every launch with no active Games, option C for empty Cells); plan approved (no migration, no dependency)
- [x] 2026-12-14: 8a, empty Cells as FREE: `CardRules.withEmptyAsFree`, `SaveCardUseCase`, editor (tag, `emptyCount`, leave prompt, errors), Android and iOS tag line, docs (glossary, bingo rules, spec 002 pointers); checked on the Pixel emulator and iPhone 17 Pro simulator
- [x] 2026-12-14: PR 8a (#29) merged
- [x] 2026-12-14: 8b, edit a Game: `GameDao.update` (a query, no migration), `UpdateGameUseCase`, `EditGameViewModel`, `ObserveFinishedGameUseCase` (the header follows an edit); "Edit game" on both platforms from Game detail and the Finished game view; checked on the Pixel emulator and iPhone 17 Pro simulator
- [ ] next: open PR 8b, then 8c (open on Create game) on feat/008-launch-create-game

## Decision log
- 2026-12-14: one new spec for the three changes, replacing criteria of specs 001 and 002 (as spec 004 replaced part of 001 AC-5), rather than reopening the finished specs.
- 2026-12-14: the empty-Cell note (AC-14) is added to the client's option C as a safeguard; it never blocks Save.
- 2026-12-14: the note shares the line above the grid with the "Lucky numbers" tag (plan said "under the grid"), so the grid keeps one reserved height and doesn't jump while typing.
- 2026-12-14: a refused Save is either `FlaggedCells` or `NeedsANumber`; empty Cells are no longer pointed out (`CellUi.isMissing` removed).
- 2026-12-14: "unchanged" on leave compares layouts as Save would store them (empty as FREE), so toggling FREE ↔ empty alone never prompts.
- 2026-12-14: the duplicate check does not fill old Drafts' empty Cells: a Draft is not a Card (spec 002 AC-29).
- 2026-12-14: "Edit game" reuses `CreateGameUiState`/`Event`/`Effect` (plus `isLoading`), so both platforms reuse the Create game form with an `isEditing` flag. A Game that can't be read closes the editor; one deleted before Save is a save failure.
- 2026-12-14: the Finished game view keeps reading Cards, Calls and wins once and now observes only the Game row (`HistoryRepository.observeGame`), rather than re-reading everything on every change.

## Surprises / blockers
- None yet.

## Next session should start by
- Opening PR 8b if not yet open; then 8c on a branch from main once 8b is merged.
