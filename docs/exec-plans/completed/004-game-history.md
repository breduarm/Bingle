# Exec plan 004: Game history
Spec: ../../specs/004-game-history/spec.md · Branch: feat/004-game-history (4a), then feat/004-game-history-ui (4b)

## Progress
- [x] 2026-12-14: spec 004 approved, with Q11 changed by the owner (Drafts are shown in the Finished game view) (PR #19)
- [x] 2026-12-14: plan 004 approved by the owner. There is no migration: `games.finishedAtEpochMs` exists since schema v1
- [x] 2026-12-14: step 4a on `feat/004-game-history`.
  - `Game.finishedAt`.
  - `GameDao.observeFinished` and `getById`.
  - `PlayDao.finishGame`, `observeIsFinished`, and finished guards on every Play write.
  - `FinishGameUseCase`, and the finish prompt and `PlayEffect.Finished` in `PlayViewModel`.
  - `PlayEntryUiState.Hidden` and `GameDetailUiState.Finished`.
  - The new `feature/history` module (repository, `FinishedGameMapper`, `HistoryViewModel`, `FinishedGameViewModel`, `historyModule`) and the iOS `HistoryViewModelStore`.
  - `./gradlew build allTests` passes on the Android host and the iOS simulator, and the iOS app builds. The new states only render blank or hidden for now; the screens come in 4b.
- [x] 2026-12-14: PR 4a (#20) reviewed and merged.
- [x] 2026-12-14: step 4b on `feat/004-game-history-ui`.
  - Android and iOS: the read-only Card grid moved to the design system; "Finish game" in Play's top-bar menu with a confirm dialog; Home's History action; History and the Finished game view; routes; strings.
  - Android run on the emulator: finish → History (back → Home, the Game gone from Home), the Finished game view, and TalkBack labels.
  - iOS builds and launches with the History button. The interactive walk-through, airplane mode, and the 100-Game / 36-Card run are still to do.
- [x] 2026-12-14: PR 4b (#21) reviewed and merged. The owner tested the iOS flow on the simulator: working.
- [x] 2026-12-14: spec 004 closed out (spec Done, this exec plan archived, CLAUDE.md map).
- Open, not confirmed: airplane mode (AC-20) and the 100-Game / 36-Card / 75-Call run (AC-21). Everything is local, with no network code, so AC-20 is expected to hold.

## Decision log
- 2026-12-14: a Game is finished when `games.finishedAtEpochMs` is set. No schema change, and the database stays at version 3.
- 2026-12-14: finishing lives in `feature/play` (`PlayDao.finishGame`, `FinishGameUseCase`, `PlayEffect.Finished`). History and the Finished game view live in a new `feature/history`, which depends only on `core/*`.
- 2026-12-14: Play's write transactions refuse a finished Game, as a backstop behind the navigation (AC-7).
- 2026-12-14: the read-only card grid moves to each platform's design system, so Play and the Finished game view draw Cards the same way (4b).
- 2026-12-14 (4a): Play writes to a finished Game throw `GameFinishedException` in the DAO transaction, so they store nothing, and the repository's existing storage-error mapping shows Play's save error. This needs no new return types through 003's code.
- 2026-12-14 (4a): the Game ↔ `GameEntity` mapping moved to `core/database` (public `toEntity()`/`toGame()`), as the Card mapping did in 003. `feature/history` needs it, and features can't depend on each other.
- 2026-12-14 (4a): `PlayViewModel` sends `PlayEffect.Finished` once, either after its own confirm or when its snapshot shows the Game finished elsewhere. A failed finish keeps the Game active and shows the save error.
- 2026-12-14 (4a): the Finished game view draws each win's shape from the Calls up to its winning Call, so a Single line shows the line that won, not a later one.

- 2026-12-14 (4b): the Android "more" menu uses a "⋮" text glyph (read as "More options"), because the app has no icon library and adding one is a new dependency. iOS uses the system `ellipsis.circle` symbol.
- 2026-12-14 (4b): the Finished game view keeps its top bar empty and shows the nickname as the body header, as Game detail does, so a long nickname can wrap.
- 2026-12-14 (4b): on each Card of the Finished game view, the cells of all its wins are outlined together, and the Patterns it won are named above it.

## Surprises / blockers
- Tech debt #9's trigger ("a third module needs a fake `PlayDao`") was hit by `feature/history`. Paying it needs a shared test-fixtures module (e.g. `core/database-testing`), which the plan doesn't include. So a third copy was added and recorded, and the owner is asked whether to add that module.

## Next session should start by
- Nothing: spec 004 is done. Open owner decision: tech debt #9 (a shared test-fixtures module for `FakePlayDao`).
