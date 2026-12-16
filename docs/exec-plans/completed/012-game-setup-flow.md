# Exec plan 012: Game setup flow
Spec: ../../specs/012-game-setup-flow/spec.md · Plan: ../../specs/012-game-setup-flow/plan.md · Branch: feat/012-game-setup-flow

## Progress
- [x] 2026-12-15: spec approved (PR #44); plan and tasks approved by the owner
- [x] 2026-12-15: PR 1, shared logic: SetupRules + Home rows carry the setup step (query-only GameDao change), Edit game `Confirmed` effect, PatternPickerRules and PlayCardMapper pulled out of PlayViewModel (its 74 tests unchanged), GamePatternsViewModel; `/verify` and code review passed
- [x] 2026-12-15: PR 2, Android UI: step indicator, three setup routes, Game detail Patterns section and bottom-bar Play entry, Home routes by step; checked on an emulator in Spanish and English; `/verify` and code review passed
- [x] 2026-12-15: PR 3, iOS UI: Create game pushed as step 1, setup routes, Game detail Patterns section and bottom bar, Home routes by step, String Catalog; old `action_play` / `action_confirm_create` removed on both platforms; `/verify` and code review passed; step 1 seen on the simulator in both languages, the walk-through left to the owner
- [x] 2026-12-15: PR 3 (#47) merged after the owner's iOS walk-through
- [x] 2026-12-15: PR 4, wrap-up: screen-flow.md, spec Done, this plan moved to completed
- [ ] open: the client reviews the new Spanish strings (AC-24)

## Decision log
- 2026-12-15: an unfinished setup means "no active Pattern"; the step is derived from Card and active-Pattern counts, so no schema change (spec Q1).
- 2026-12-15: wins from a Pattern change are announced on the screen where the change was made: Game detail or Play, once each (plan R1, owner).
- 2026-12-15: on iOS, Create game becomes a pushed screen instead of a sheet, so the three steps read as one sequence (plan R2).
- 2026-12-15: four PRs: shared logic, Android UI, iOS UI, wrap-up (plan R5).

- 2026-12-15: `GamePatternsViewModel` does not reconcile wins per snapshot as Play does; a win from a Card edit is still announced when Play next opens (spec 003 AC-31).
- 2026-12-15: `GameDao.observeActive()` is kept, though Home now reads `observeActiveWithSetup()`; its tests document the list order.
- 2026-12-15: Android: each "Next" on step 1 replaces the step 1 entry with a fresh one. `EditGameViewModel` stays locked (`isSaving`) after a confirm by design, so reusing the entry left the player stuck on a second visit (code review).
- 2026-12-15: `action_play` and `action_confirm_create` stay in the Compose strings until PR 3 removes them from iOS too: `TranslationCompletenessTest` requires every iOS key on Android.
- 2026-12-15: iOS: `Route.setupGame` carries a `visit: UUID`, new on each "Next", for the same reason as Android's fresh step 1 entry. Step 1 has no Cancel on iOS: the system back leaves, hidden while saving.
- 2026-12-15: iOS Game detail shows the Bingo! cover only after the picker sheet's `onDismiss`, not when the picker state clears, so the cover isn't dropped with the closing sheet (code review).
- 2026-12-15: the picker sheet doesn't block back during a save on Setup step 3; `PatternPickerUi` exposes no saving flag. A local write, so left as is (review nit).

## Surprises / blockers
- The owner's pending Xcode re-save of `project.pbxproj` dropped `es` from knownRegions; committed in PR 2 with `es` restored (owner's choice).

## Next session should start by
- Nothing: spec 012 is done. Next is spec 006 (import), when the owner says go; it joins the Cards step.
