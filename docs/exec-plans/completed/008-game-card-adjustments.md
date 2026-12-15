# Exec plan 008: Game and Card adjustments
Spec: ../../specs/008-game-card-adjustments/spec.md · Plan: ../../specs/008-game-card-adjustments/plan.md · Branches: feat/008-empty-cells-free (8a), feat/008-edit-game (8b), feat/008-launch-create-game (8c)

## Progress
- [x] 2026-12-14: spec approved (client answers: finished Games editable, the date editable, Create game at every launch with no active Games, option C for empty Cells); plan approved (no migration, no dependency)
- [x] 2026-12-14: 8a, empty Cells as FREE: `CardRules.withEmptyAsFree`, `SaveCardUseCase`, editor (tag, `emptyCount`, leave prompt, errors), Android and iOS tag line, docs (glossary, bingo rules, spec 002 pointers); checked on the Pixel emulator and iPhone 17 Pro simulator
- [x] 2026-12-14: PR 8a (#29) merged
- [x] 2026-12-14: 8b, edit a Game: `GameDao.update` (a query, no migration), `UpdateGameUseCase`, `EditGameViewModel`, `ObserveFinishedGameUseCase` (the header follows an edit); "Edit game" on both platforms from Game detail and the Finished game view; checked on the Pixel emulator and iPhone 17 Pro simulator
- [x] 2026-12-14: PR 8b (#30) merged
- [x] 2026-12-14: 8c, open on Create game: `HomeEffect.OpenCreateGame`, decided once by `HomeViewModel`'s first read; Android navigates over Home, iOS opens the sheet; checked with no active Games (Android with the database moved aside and restored, iOS on a temporary simulator) and with Games
- [x] 2026-12-14: PR 8a (#29), 8b (#30) and 8c (#31) merged; spec 008 Done
- Next: spec 009 (delete a Game, even one in Play, and "delete everything" with a warning), then 010 (Play redesign), then 006

## Decision log
- 2026-12-14: one new spec for the three changes, replacing criteria of specs 001 and 002 (as spec 004 replaced part of 001 AC-5), rather than reopening the finished specs.
- 2026-12-14: the empty-Cell note (AC-14) is added to the client's option C as a safeguard; it never blocks Save.
- 2026-12-14: the note shares the line above the grid with the "Lucky numbers" tag (plan said "under the grid"), so the grid keeps one reserved height and doesn't jump while typing.
- 2026-12-14: a refused Save is either `FlaggedCells` or `NeedsANumber`; empty Cells are no longer pointed out (`CellUi.isMissing` removed).
- 2026-12-14: "unchanged" on leave compares layouts as Save would store them (empty as FREE), so toggling FREE ↔ empty alone never prompts.
- 2026-12-14: the duplicate check does not fill old Drafts' empty Cells: a Draft is not a Card (spec 002 AC-29).
- 2026-12-14: "Edit game" reuses `CreateGameUiState`/`Event`/`Effect` (plus `isLoading`), so both platforms reuse the Create game form with an `isEditing` flag. A Game that can't be read closes the editor; one deleted before Save is a save failure.
- 2026-12-14: launch is decided by `HomeViewModel` (one per Home: a back-stack entry on Android, the app on iOS) reading the active Games once in `init`, not from the UI state, so later changes never reopen Create game. A read failure shows Home's error state rather than Create game. On Android the launch navigation is guarded by "Home is the current entry", not `isResumed()`, since it can arrive before Home resumes.
- 2026-12-14 (review): a restored Android back stack (process death, a destroyed activity) gave Home a new ViewModel that sent the effect again, and could reopen Create game right after Cancel. Home now remembers "launch handled" in `rememberSaveable`, which navigation saves with the entry. `SavedStateHandle` in the ViewModel was the alternative, but would add a dependency to `feature/games`. On iOS, `AppNavigation` owns `HomeModel` (one per launch), and the launch sheet opens only while Home is showing.
- 2026-12-14: the Finished game view keeps reading Cards, Calls and wins once and now observes only the Game row (`HistoryRepository.observeGame`), rather than re-reading everything on every change.

## Surprises / blockers
- Accepted: on Android, if the user leaves Home in the moment before the launch read finishes, the buffered effect is delivered when Home shows again, and Create game opens then. The window is one Room read at launch.

## Next session should start by
- Nothing: spec 008 is done. Spec 009 starts with a new spec; its open client questions are where "Delete game" and "Delete everything" live, whether "everything" includes custom Patterns, and confirm dialog vs undo.
