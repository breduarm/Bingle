# Tasks 009: Delete Games

Three PRs: 9a (delete from the Game's screen), 9b (swipe on Home and History), 9c (delete all in Settings). `[P]` tasks can run in parallel.

## 9a — Delete game from Game detail and Finished game
### Data
- [x] `GameDaoTest`: delete removes the Game, its Cards and Drafts, Calls, active Patterns, wins and finished Pattern copies; leaves other Games and custom Patterns (AC-7, AC-8, AC-10). Write first; it settles the cascade question.
- [x] `GameDao.delete(id)`, `GameDao.observeContents(id)` + `GameContentsRow`; `GameDaoTest.observeContents`
### Domain
- [x] `DeleteRulesTest.needsConfirm` (AC-5, AC-5a), then `DeleteRules.needsConfirm`
- [x] `GameRepository.delete/observeContents`; `DeleteGameUseCaseTest` (success, not found, storage error), then `DeleteGameUseCase`
- [x] `HistoryRepository.delete`; `DeleteFinishedGameUseCase` with its test
### Presentation
- [x] `GameDetailViewModelTest`: empty deletes at once; with Cards/Calls prompts with counts; dismiss; confirm → `Deleted` once; double confirm; failure (AC-5 to AC-7, AC-16, AC-17), then `GameDetailEvent`, `GameDetailEffect`, state changes
- [x] `FinishedGameViewModelTest`: always prompts; same cases (AC-5, AC-6, AC-8, AC-16, AC-17), then the ViewModel
- [x] Koin and iOS stores
### Android UI
- [x] [P] Vector drawable (more; trash comes with 9b); strings with plurals
- [x] [P] Game detail: ⋮ menu, dialog, navigation to Home, error alert
- [x] [P] Finished game: the same, navigation to History
### iOS UI
- [x] [P] Game detail: toolbar `Menu`, alert, dismiss on `Deleted`, error alert
- [x] [P] Finished game: the same
### Wrap-up
- [x] Docs: spec status `In progress`, screen flow, tech debt #6
- [x] `/verify`; emulator and simulator run; PR

## 9b — Swipe to delete on Home and History
- [x] `HomeViewModelTest`: `DeleteGame` deletes at once; same id twice deletes once; failure → `DeleteFailed` (AC-5b, AC-16, AC-17), then `HomeEvent` and the ViewModel
- [x] `HistoryViewModelTest`: the same, then `HistoryEvent`, `HistoryEffect`
- [x] [P] Android: `SwipeToRevealRow` (anchors, one open row, close on scroll/tap, RTL, accessibility action); Home and History use it; error alert
- [x] [P] iOS: `.swipeActions` on Home and History rows; error alert
- [x] Manual: AC-3, AC-4 on both platforms, RTL, TalkBack and VoiceOver
- [x] `/verify`; emulator and simulator run; PR

## 9c — Delete all games in Settings
- [x] `GameDaoTest`: `deleteAll` keeps custom Patterns (AC-15); `observeCounts` (AC-11)
- [x] `GameDao.deleteAll()`, `GameDao.observeCounts()` + `GameCountsRow`
- [x] `DeleteRulesTest.showsDeleteAll`, then `DeleteRules.showsDeleteAll`
- [x] `DeleteAllGamesUseCase` with its test
- [x] `DeleteAllGamesViewModelTest`: visibility follows counts; warning with counts; dismiss; confirm → `AllDeleted` once; failure (AC-11 to AC-17), then the ViewModel
- [x] [P] Android: Settings "Data" section, warning dialog, snackbar
- [x] [P] iOS: `SettingsModel`, "Data" section, alert, banner
- [x] Docs: `ARCHITECTURE.md` (Settings has a ViewModel now), screen flow, tech debt
- [x] Docs: spec `Done`, exec plan to `completed/` (after the owner's device check)
- [x] `/verify`; emulator and simulator run; PR
