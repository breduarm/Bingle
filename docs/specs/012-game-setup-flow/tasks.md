# Tasks 012: Game setup flow

Keep tasks small and ordered, so each can be checked off on its own. Tag each task with the acceptance criteria it serves. Mark tasks that can run in parallel with `[P]`.

## PR 1: shared logic

### Domain
- [x] Failing `SetupRulesTest`: no Pattern + no Card → Cards; no Pattern + Card or Draft → Patterns; any Pattern → Done (AC-15, AC-16)
- [x] `SetupStep`, `SetupRules` in `feature/games/domain`
- [x] Failing `PatternPickerRulesTest`: open (drops unknown ids), toggle, withCreated, toUi (built-ins first, won marks, canConfirm) (AC-10, AC-20, edge: deleted Pattern)
- [x] `PatternPickerRules` in `feature/play`; `PlayViewModel` uses it, with **no change** to any `PlayViewModelTest` (AC-21, R3)

### Data
- [x] Failing `GameDaoTest`: active Games with their Card and active-Pattern counts, same order as `observeActive` (AC-15)
- [x] `GameDao.observeActiveWithSetup()` + `ActiveGameSetupRow`; `FakeGameDao` gets it (no schema change)
- [x] Failing `DefaultGameRepositoryTest.\`active games carry their setup step\``; `GameRepository.observeActiveGames()` now returns `GameWithSetup`

### Presentation
- [x] `GameRow.setupStep`; `HomeViewModel` reads the new flow; `HomeViewModelTest` case (AC-15, AC-16)
- [x] `EditGameViewModel`: a `Confirmed` effect apart from `Close`; `EditGameViewModelTest` (AC-9)
- [x] Failing `GamePatternsViewModelTest`: loading, active list with won state, picker opened at start with nothing selected, toggle, PatternCreated, confirm saves and sends Confirmed, can't confirm empty, dismiss saves nothing, save failure keeps the selection, wins stored on confirm (AC-10 to AC-12, AC-18, AC-20, R1)
- [x] `GamePatternsViewModel`, `GamePatternsUiState`, `GamePatternsEvent`, `GamePatternsEffect`
- [x] `PlayViewModelTest.\`a game set up with patterns opens on the board without the picker\`` (AC-22)
- [x] Koin: `PlayModule`, `PlayModuleTest`, `AppModulesTest`; iOS `PlayViewModelStore` exposes `GamePatternsViewModel`
- [x] `/verify`, code review, PR 1

## PR 2: Android UI
- [x] [P] `SetupStepIndicator` with its accessibility text (AC-5)
- [x] [P] Strings in `values` + `values-es` (AC-24); `TranslationCompletenessTest` green
- [x] `PatternPickerContent` takes callbacks; Play's sheet unchanged
- [x] Routes `SetupGame`, `SetupCards`, `SetupPatterns`; Create game's Next goes to step 2 (AC-1, AC-3, AC-4, AC-9)
- [x] `SetupCardsScreen`: list, Add card, Next, Skip for now (AC-6 to AC-8)
- [x] `SetupPatternsScreen`: full-screen picker, Done, New pattern hand-back (AC-10 to AC-12)
- [x] Done → Game detail on top of Home (AC-11, AC-13)
- [x] Home row tap routes by `setupStep`, building the earlier steps underneath (AC-15, AC-16)
- [x] Game detail: Patterns section, Change sheet, primary "Start playing" / "Resume" (AC-18 to AC-20)
- [x] Run on the emulator in English and Spanish: new Game, skip Cards, resume, step 1 ↔ 2 three times then back to Home, Change, Play and back; screenshots (TalkBack reading of the indicator: left to the owner's device check)
- [x] `/verify`, code review, PR 2

## PR 3: iOS UI
- [x] [P] `SetupStepIndicator.swift` with VoiceOver label (AC-5)
- [x] [P] String Catalog `en` + `es` (AC-24)
- [x] Remove `action_play` and `action_confirm_create` from the String Catalog **and** both Compose `strings.xml` files (unused on Android since PR 2; kept there until iOS drops them, as `TranslationCompletenessTest` checks iOS keys against Android), and drop `action_done` from that test's `iosOnly` set
- [x] `PatternPickerView` takes closures; Play's sheet unchanged
- [x] `AppNavigation`: `.createGame` pushed (also at launch, spec 008 AC-7, AC-8), `.setupGame`, `.setupCards`, `.setupPatterns` (AC-1 to AC-4, AC-9)
- [x] `SetupGameView`, `SetupCardsView`, `SetupPatternsView`, `GamePatternsModel` (AC-6 to AC-12)
- [x] Home row tap routes by `setupStep` (AC-15, AC-16)
- [x] `GameDetailView`: Patterns section, Change sheet, primary action (AC-18 to AC-20)
- [ ] Run on the simulator in English and Spanish, same checks as Android, VoiceOver on the indicator; screenshots (step 1 seen in both languages; the walk-through and VoiceOver are the owner's check, computer use being off)
- [x] `/verify`, code review, PR 3

## PR 4: wrap-up
- [ ] `docs/references/ui/screen-flow.md`: screens and diagram
- [ ] Spec 012 → Done; specs index; exec plan → `completed/`
- [ ] Client reviews the new Spanish strings (AC-24)
