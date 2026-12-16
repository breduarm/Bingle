# Tasks 013: Play round polish

Tasks are ordered. `[P]` marks tasks that can run in parallel. Three PRs, as in specs 010 to 012. PR 1: shared logic, plus the picker sheet on both platforms (removing the picker's confirm event breaks both UIs otherwise). PR 2: Android Card detail and glow. PR 3: iOS Card detail and glow.

## Domain (test first)
- [x] Failing tests for `PatternPickerRules.toggle(keepOne)` and `toUi(savesOnTap, needsOneHint)` (AC-1, AC-3)
- [x] Implement them
- [x] Failing tests for `DeleteCardUseCase` and the fake `PlayRepository.deleteCard` (AC-14)
- [x] Implement `DeleteCardUseCase`, `PlayRepository.deleteCard`

## Data
- [x] `DefaultPlayRepositoryTest.deleteCard removes the Card and its wins`; `…another Game's Card is not deleted` (AC-14)
- [x] Implement `DefaultPlayRepository.deleteCard`; wire `DeleteCardUseCase` in `PlayModule` (+ `PlayModuleTest`)

## Presentation
- [x] `PlayCardMapper`: `wonCells` and `isWon` from the stored wins, with tests (AC-17 to AC-19, AC-21)
- [x] `PlayViewModel`: toggle saves at once, behind the write lock; failed save reverts; `ConfirmPicker` removed and its tests rewritten as toggle tests (AC-1 to AC-7; plan R3)
- [x] `GamePatternsViewModel`: toggle saves at once on Game detail's sheet; step 3 keeps confirm (AC-1, AC-2, AC-4, AC-6, AC-8)
- [x] `PlayViewModel`: `cardDetail` state, `OpenCard`/`CloseCard`, delete prompt and delete; board and Finish disabled while open; closes when the Card leaves (AC-9 to AC-16, edge cases)

## Android UI
- [x] `PatternPickerSheet`: no confirm when `savesOnTap`, close action, `needsOneHint` (AC-1, AC-3)
- [x] `designsystem/WinGlow.kt` + reduced-motion `expect`/`actual`; `ReadOnlyCardGrid` `WinStyle.Glow`; used in Play row and Bingo! (AC-17, AC-20, AC-21)
- [x] Clickable Cards row; `CardDetailScreen`; Play → CardEditor in `BingleNavHost` (AC-9 to AC-15)
- [x] Strings in `values` and `values-es` (AC-23)
- [x] Run on the emulator: English, Spanish, "Remove animations" (also switched on and off mid-round), landscape, edit and delete from Card detail; TalkBack labels and actions checked through the accessibility tree. Not run: TalkBack by ear, 36 Cards

## iOS UI
- [x] [P] `PatternPickerView`: same as Android (AC-1, AC-3)
- [x] [P] `DesignSystem/WinGlow.swift` with Reduce Motion; used in Play row and `BingoView` (AC-17, AC-20, AC-21)
- [x] `CardDetailView`, pushed from `PlayView`; Edit opens the Card editor as a full-screen cover, as everywhere else on iOS (AC-9 to AC-15)
- [x] String Catalog `en` + `es` (AC-23)
- [x] Run on the simulator: Spanish, Reduce Motion (switched on and off while shown), Bingo! → Card detail, edit (detail follows), delete; VoiceOver labels and traits checked through the accessibility tree. Not run: English (same catalog keys), VoiceOver by ear, 36 Cards, landscape (the simulator could not be rotated from here; a landscape preview exists)

## Wrap-up
- [x] `/verify` passes
- [x] Ran on the emulator and the simulator, screenshots captured; the owner checked TalkBack and a 36-Card Game. iOS landscape couldn't be checked: the owner's simulator rotates no app
- [x] Docs updated: spec status `Done`, specs index, screen flow (Play → Card detail → Card editor), GLOSSARY "Card detail"
