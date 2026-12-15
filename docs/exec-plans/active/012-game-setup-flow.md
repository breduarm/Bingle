# Exec plan 012: Game setup flow
Spec: ../../specs/012-game-setup-flow/spec.md · Plan: ../../specs/012-game-setup-flow/plan.md · Branch: feat/012-game-setup-flow

## Progress
- [x] 2026-12-15: spec approved (PR #44); plan and tasks approved by the owner
- [x] 2026-12-15: PR 1, shared logic: SetupRules + Home rows carry the setup step (query-only GameDao change), Edit game `Confirmed` effect, PatternPickerRules and PlayCardMapper pulled out of PlayViewModel (its 74 tests unchanged), GamePatternsViewModel; `/verify` and code review passed
- [ ] next: PR 2, Android UI (tasks.md)

## Decision log
- 2026-12-15: an unfinished setup means "no active Pattern"; the step is derived from Card and active-Pattern counts, so no schema change (spec Q1).
- 2026-12-15: wins from a Pattern change are announced on the screen where the change was made: Game detail or Play, once each (plan R1, owner).
- 2026-12-15: on iOS, Create game becomes a pushed screen instead of a sheet, so the three steps read as one sequence (plan R2).
- 2026-12-15: four PRs: shared logic, Android UI, iOS UI, wrap-up (plan R5).

- 2026-12-15: `GamePatternsViewModel` does not reconcile wins per snapshot as Play does; a win from a Card edit is still announced when Play next opens (spec 003 AC-31).
- 2026-12-15: `GameDao.observeActive()` is kept, though Home now reads `observeActiveWithSetup()`; its tests document the list order.

## Surprises / blockers
- None yet. The unrelated uncommitted change in `iosApp/iosApp.xcodeproj/project.pbxproj` predates this work and is never committed with it.

## Next session should start by
- Reading tasks.md, PR 2: the step indicator and strings first, then the routes in `BingleNavHost`.
