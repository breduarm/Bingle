# Tasks 004: Game history

Tasks are small and ordered, so each can be checked off on its own. Each is tagged with the acceptance criteria it serves, and `[P]` marks tasks that can run in parallel.

## 4a: Finish, read side and ViewModels (PR 1)
### Model and storage
- [x] `Game.finishedAt`; `GameMapper` maps it, with tests (AC-6, AC-10)
- [x] `GameDaoTest` first: active and finished lists, finish order, win counts, existing rows stay active (AC-4, AC-10, AC-11)
- [x] `GameDao.observeFinished`, `FinishedGameRow`, `GameDao.getById`
- [x] `PlayDaoTest` first: finish stores the time, finishes once, needs a Call, keeps everything, refuses Play writes once finished, `loadPlay` reports it (AC-2, AC-4 to AC-7)
- [x] `PlayDao.finishGame`, the finished guards in the Play transactions, `PlayRows.isFinished`

### Play
- [x] `FinishGameUseCase` and `PlayRepository.finishGame`, with tests (AC-4, AC-5)
- [x] `PlayViewModel`: finish prompt, confirm, cancel, error, `PlayEffect.Finished`, and the finished snapshot blocking writes, all test-first (AC-1 to AC-5, AC-7)
- [x] `PlayEntryUiState.Hidden` and `GameDetailUiState.Finished`, with tests (AC-7)

### History
- [x] New `feature/history` module (`bingle.kmp.feature`), `settings.gradle.kts`
- [x] `FinishedGameMapper` test-first: header, wins, Calls, Cards, Drafts, Patterns (AC-14 to AC-18)
- [x] `HistoryRepository` and `DefaultHistoryRepository`, with tests, including the reopen test (AC-6, AC-11, AC-19)
- [x] `HistoryViewModel` and `FinishedGameViewModel`, with tests (AC-11 to AC-13, errors)
- [x] `historyModule`, `HistoryModuleTest`; `appModules` and `AppModulesTest`; iosMain `HistoryViewModelStore`
- [x] `/verify`, then open PR 4a

## 4b: Screens (PR 2)
### Android UI
- [ ] Move the read-only grid to `ui/designsystem`, Play unchanged
- [ ] Play: "Finish game" in the overflow menu, confirm dialog, error, navigate on `Finished` (AC-1 to AC-5)
- [ ] Home: "History" action (AC-8, AC-9); Game detail: leave on `Finished` (AC-7)
- [ ] [P] `ui/history`: `HistoryScreen` (list, empty) and `FinishedGameScreen`, with previews (AC-11 to AC-18)
- [ ] Routes `History` and `FinishedGame(gameId)`; back from History goes to Home (AC-4)
- [ ] Strings and accessibility

### iOS UI
- [ ] Move the read-only grid to `DesignSystem/`, Play unchanged
- [ ] Play: "Finish game" menu and confirmation dialog, `onFinished` (AC-1 to AC-5)
- [ ] Home: "History" button; Game detail: leave on `Finished`
- [ ] [P] `Features/History`: `HistoryView`/`HistoryModel`, `FinishedGameView`/`FinishedGameModel`, with previews
- [ ] `AppNavigation` `.history` and `.finishedGame(gameId)`; after a finish the path is `[.history]`
- [ ] `Localizable.xcstrings` and accessibility

## Wrap-up
- [ ] `/verify` passes
- [ ] Ran on the emulator and the simulator: finish, History, Finished game view, airplane mode, and 100 finished Games with a 36-Card, 75-Call Game; screenshots captured
- [ ] Docs updated: spec status; ARCHITECTURE.md (`feature/history`, `Game.finishedAt`, the new routes); CLAUDE.md map; screen flow if anything moved; spec 001 AC-5 and spec 003's non-goal point to 004
