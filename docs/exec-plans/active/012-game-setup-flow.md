# Exec plan 012: Game setup flow
Spec: ../../specs/012-game-setup-flow/spec.md · Plan: ../../specs/012-game-setup-flow/plan.md · Branch: feat/012-game-setup-flow

## Progress
- [x] 2026-12-15: spec approved (PR #44); plan and tasks approved by the owner
- [ ] next: PR 1, shared logic: SetupRules, PatternPickerRules, GameDao query, GamePatternsViewModel (tasks.md)

## Decision log
- 2026-12-15: an unfinished setup means "no active Pattern"; the step is derived from Card and active-Pattern counts, so no schema change (spec Q1).
- 2026-12-15: wins from a Pattern change are announced on the screen where the change was made: Game detail or Play, once each (plan R1, owner).
- 2026-12-15: on iOS, Create game becomes a pushed screen instead of a sheet, so the three steps read as one sequence (plan R2).
- 2026-12-15: four PRs: shared logic, Android UI, iOS UI, wrap-up (plan R5).

## Surprises / blockers
- None yet. The unrelated uncommitted change in `iosApp/iosApp.xcodeproj/project.pbxproj` predates this work and is never committed with it.

## Next session should start by
- Reading tasks.md, then writing the failing `SetupRulesTest`.
