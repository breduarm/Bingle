# Exec plan 003: play
Spec: ../../specs/003-play/spec.md · Plan: ../../specs/003-play/plan.md · Branch: feat/003-play (step 3a), then one branch each for 3b and 3c

## Progress
- [x] 2026-12-13: spec 003 approved (Q1–Q6 resolved with the proposed answers, PRs #13 and #14)
- [x] 2026-12-13: plan 003 approved by the owner, together with the DB migration 2 → 3 (auto-migration that adds `calls`, `active_patterns` and `wins`) and moving the Card ↔ entity mapping from `feature/cards` to `core/database`
- [ ] next: step 3a (model, rules, storage, migration)

## Decision log
- 2026-12-13: new `feature/play` module. Game detail composes its Play entry point in the app layer from `PlayEntryViewModel`, keeping `feature → core` only.
- 2026-12-13: patterns (`WinPattern`, built-ins) and win rules (marks, completion per kind) are data and pure functions in `core/model`, because specs 004 and 005 need them.
- 2026-12-13: marks are derived from the Calls, never stored. Wins are stored, with cascading foreign keys to their Call and their Card, so undo (AC-22) and Card delete (AC-32) remove them in the database.
- 2026-12-13: the Card ↔ entity mapping moves to `core/database`, so `feature/play` reads Cards without depending on `feature/cards` and the Cells encoding exists once.
- 2026-12-13: in-app call keypad, and the Pattern picker is a sheet in Play driven by `PlayViewModel`.

## Surprises / blockers
- None yet.

## Next session should start by
- Reading the plan, then working through `tasks.md` step 3a from the top: `CallsTest` first.
