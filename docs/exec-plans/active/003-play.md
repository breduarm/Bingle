# Exec plan 003: play
Spec: ../../specs/003-play/spec.md · Plan: ../../specs/003-play/plan.md · Branch: feat/003-play (step 3a), then one branch each for 3b and 3c

## Progress
- [x] 2026-12-13: spec 003 approved (Q1–Q6 resolved with the proposed answers, PRs #13 and #14)
- [x] 2026-12-13: plan 003 approved by the owner, together with the DB migration 2 → 3 (auto-migration that adds `calls`, `active_patterns` and `wins`) and moving the Card ↔ entity mapping from `feature/cards` to `core/database`
- [x] 2026-12-13: step 3a on `feat/003-play`. Patterns, calls and win rules in `core/model`; the Card mapping moved to `core/database`; `CallEntity`, `ActivePatternEntity`, `WinEntity`, `PlayDao` and the v3 auto-migration; the empty `feature/play` module, wired into `sharedLogic`. `./gradlew build allTests` passes on the Android host and the iOS simulator, and the iOS app builds. Code review: no blockers; its points are fixed
- [ ] next: open PR 3a, then step 3b

## Decision log
- 2026-12-13: new `feature/play` module. Game detail composes its Play entry point in the app layer from `PlayEntryViewModel`, keeping `feature → core` only.
- 2026-12-13: patterns (`WinPattern`, built-ins) and win rules (marks, completion per kind) are data and pure functions in `core/model`, because specs 004 and 005 need them.
- 2026-12-13: marks are derived from the Calls, never stored. Wins are stored, with cascading foreign keys to their Call and their Card, so undo (AC-22) and Card delete (AC-32) remove them in the database.
- 2026-12-13: the Card ↔ entity mapping moves to `core/database`, so `feature/play` reads Cards without depending on `feature/cards` and the Cells encoding exists once.
- 2026-12-13: in-app call keypad, and the Pattern picker is a sheet in Play driven by `PlayViewModel`.

- 2026-12-13 (3a): `core/database` takes `api(core:model)`, not `implementation` as the plan said, because the public `toEntity()`/`toCard()` expose `BingoCard`. The plan is corrected.
- 2026-12-13 (3a): `PlayDao` is an abstract class whose single-row helpers are `internal`, so other modules can only write through its transactions.
- 2026-12-13 (3a): a win's `gameId` must be its Card's Game. The database can't enforce that without a schema change, so 3b's repository checks it. A duplicate win aborts the whole transaction, so `PlayRules` emits wins only for a (Card, Pattern) not yet won.
- 2026-12-13 (3a): the migration test helper `writeVersion1Database` became `writeDatabase(name, statements)` with frozen `VERSION_1_SQL` and `VERSION_2_SQL`.

## Surprises / blockers
- None yet.

## Next session should start by
- If PR 3a is merged: branch `feat/003-play-logic` from `main`, then step 3b in `tasks.md`: move `MainDispatcherTest` to `core/testing`, then write `CallEntryTest` and `PlayRulesTest` first. `DefaultPlayRepository` must check that each win's Card belongs to the Game.
