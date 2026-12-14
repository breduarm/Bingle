# Tasks 008: Game and Card adjustments

## 8a: Empty Cells as FREE (PR 1)
- [ ] `CardRulesTest` for `withEmptyAsFree`, then implement (AC-11)
- [ ] `SaveCardUseCaseTest`: empty saved as FREE, standard with the center empty, lucky with empties, flagged or no number refused, Draft saved as typed; then implement (AC-11 to AC-13, AC-15, AC-17)
- [ ] `CardEditorViewModelTest`: tag and `emptyCount` on the filled layout, leave prompts, Save errors, old Draft; rewrite the spec 002 AC-12/AC-28/AC-32 tests to the new criteria; then implement (AC-14 to AC-17)
- [ ] Android and iOS: the empty-Cell note; the flagged-Cells message; remove the "missing" Cell style (AC-14)
- [ ] Docs: glossary (FREE space, Draft), bingo rules (card kinds, validation rule 3), spec 002 AC-12/24/25/28/32 point to 008
- [ ] `/verify`, then open PR 8a

## 8b: Edit a Game (PR 2)
- [ ] `GameDao.update` with `GameDaoTest` (AC-3, AC-4a)
- [ ] `UpdateGameUseCaseTest`, then `GameRepository.update` and `UpdateGameUseCase` (AC-3, AC-6)
- [ ] `EditGameViewModelTest`, then `EditGameViewModel` and Koin (AC-3 to AC-6)
- [ ] `FinishedGameViewModelTest.header follows an edit`, then observe the header (AC-2, AC-3)
- [ ] `sharedLogic`: `GamesViewModelStore.editGame`, `AppModulesTest`
- [ ] Android: Create game screen in edit mode, route `EditGame(gameId)`, "Edit game" in Game detail and the Finished game view (AC-1, AC-2)
- [ ] iOS: the same, as a sheet (AC-1, AC-2)
- [ ] Docs: spec 001 non-goal and spec 004 read-only note point to 008; ARCHITECTURE.md
- [ ] `/verify`, then open PR 8b

## 8c: Open on Create game (PR 3)
- [ ] `HomeViewModelTest` for `HomeEffect.OpenCreateGame`, then implement (AC-7, AC-8, AC-10)
- [ ] Android: `HomeRoute` navigates on the effect (AC-7 to AC-9)
- [ ] iOS: `HomeModel` and `AppNavigation` open the sheet (AC-7 to AC-9)
- [ ] Docs: spec 001 AC-1 points to 008; screen flow
- [ ] `/verify`, then open PR 8c

## Wrap-up
- [ ] Ran on the emulator and the simulator: a lucky-numbers card typed with empties, an old Draft, editing an active and a finished Game, launch with and without Games; airplane mode
- [ ] Spec 008 Done, exec plan archived
