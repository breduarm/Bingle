# Tasks 010: Play board and Card carousel

Spec: [spec.md](spec.md) · Plan: [plan.md](plan.md). Tests come first in each step; `[P]` tasks can run in parallel.

## 10a — Shared logic: the board, tap to call, tap to remove (additive)
- [x] `PlayDaoTest`: `removeCall` deletes a middle Call and keeps the order; its own wins go (cascade); win changes in one transaction; nothing stored on failure; false for a number not called; a new Call after a gap (AC-5, AC-6, AC-20)
- [x] `PlayDao.removeCall`; `FakePlayDao.removeCall`
- [x] `PlayRulesTest`: `onTap` (call or remove); `onRemove` (winning Call, earlier Call of the shape, a win that holds, a reopened Pattern another Card completes, no Call left) (AC-4 to AC-7)
- [x] `TapOutcome`, `PlayRules.onTap`, `PlayRules.onRemove`
- [x] `DefaultPlayRepositoryTest`: `removeCall` maps changes and a failure (the reload is `PlayDaoTest`, AC-20); then `PlayRepository.removeCall`
- [x] `PlayUseCasesTest`: `TapNumberUseCase`; then the use case; Koin
- [x] `PlayViewModelTest`: board (AC-1, AC-3), tap to call (AC-4), tap to remove (AC-5), Bingo! after a removal (AC-7), disabled states (AC-8, AC-10), all 75 called (AC-9), fast taps, double tap, save failure, 36 Cards (AC-18)
- [x] `PlayEvent.TapNumber`, `PlayUiState.board`/`isBoardEnabled`, `PlayMessage.Removed`; the ViewModel
- [x] Docs: spec `In progress`, exec plan, ARCHITECTURE.md
- [x] `/verify`; PR

## 10b — The new Play screen, portrait, both platforms
- [x] Remove the keypad and Undo from the shared logic (plan, Risks): events, state, `CallEntry`, `UndoCallUseCase`, `PlayDao.undoLastCall`, and their tests, after checking that every rule still in force has a board test
- [x] [P] Android: `CallBoard`; `PlayScreen` (chips, board, strip, Cards row); `BingleSizes.playCardWidth`; delete `CallKeypad.kt`; strings; previews
- [x] [P] iOS: `CallBoardView`; `PlayView`; delete `CallKeypadView.swift`; strings; previews
- [ ] Manual: AC-2, AC-3, AC-11 to AC-15 on both platforms (iPhone 17 Pro Max: 4 Cards; a small phone), TalkBack and VoiceOver
- [x] Docs: ARCHITECTURE.md, screen flow
- [ ] `/verify`; PR

## 10c — Landscape, close-out
- [x] [P] Android: side by side when wider than tall (AC-19)
- [x] [P] iOS: the same
- [ ] Manual: rotate during play on both platforms; nothing lost
- [x] Docs: spec `Done`, exec plan to `completed/`, specs README
- [x] `/verify`; PR
