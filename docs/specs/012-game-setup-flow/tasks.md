# Tasks 012: Game setup flow

Keep tasks small and ordered, so each can be checked off on its own. Tag each task with the acceptance criteria it serves. Mark tasks that can run in parallel with `[P]`.

## PR 1: shared logic

### Domain
- [ ] Failing `SetupRulesTest`: no Pattern + no Card → Cards; no Pattern + Card or Draft → Patterns; any Pattern → Done (AC-15, AC-16)
- [ ] `SetupStep`, `SetupRules` in `feature/games/domain`
- [ ] Failing `PatternPickerRulesTest`: open (drops unknown ids), toggle, withCreated, toUi (built-ins first, won marks, canConfirm) (AC-10, AC-20, edge: deleted Pattern)
- [ ] `PatternPickerRules` in `feature/play`; `PlayViewModel` uses it, with **no change** to any `PlayViewModelTest` (AC-21, R3)

### Data
- [ ] Failing `GameDaoTest`: active Games with their Card and active-Pattern counts, same order as `observeActive` (AC-15)
- [ ] `GameDao.observeActiveWithSetup()` + `ActiveGameSetupRow`; `FakeGameDao` gets it (no schema change)
- [ ] Failing `DefaultGameRepositoryTest.\`active games carry their setup step\``; implement `observeActiveGamesWithSetup()`

### Presentation
- [ ] `GameRow.setupStep`; `HomeViewModel` reads the new flow; `HomeViewModelTest` case (AC-15, AC-16)
- [ ] `EditGameViewModel`: a Saved effect apart from Closed; `EditGameViewModelTest` (AC-9)
- [ ] Failing `GamePatternsViewModelTest`: loading, active list with won state, picker opened at start with nothing selected, toggle, PatternCreated, confirm saves and sends Confirmed, can't confirm empty, dismiss saves nothing, save failure keeps the selection, wins stored on confirm (AC-10 to AC-12, AC-18, AC-20, R1)
- [ ] `GamePatternsViewModel`, `GamePatternsUiState`, `GamePatternsEvent`, `GamePatternsEffect`
- [ ] `PlayViewModelTest.\`does not open the picker when the game has active patterns\`` (AC-22)
- [ ] Koin: `PlayModule`, `PlayModuleTest`, `AppModulesTest`; iOS `PlayViewModelStore` exposes `GamePatternsViewModel`
- [ ] `/verify`, code review, PR 1

## PR 2: Android UI
- [ ] [P] `SetupStepIndicator` with its accessibility text (AC-5)
- [ ] [P] Strings in `values` + `values-es` (AC-24); `TranslationCompletenessTest` green
- [ ] `PatternPickerContent` takes callbacks; Play's sheet unchanged
- [ ] Routes `SetupGame`, `SetupCards`, `SetupPatterns`; Create game's Next goes to step 2 (AC-1, AC-3, AC-4, AC-9)
- [ ] `SetupCardsScreen`: list, Add card, Next, Skip for now (AC-6 to AC-8)
- [ ] `SetupPatternsScreen`: full-screen picker, Done, New pattern hand-back (AC-10 to AC-12)
- [ ] Done → Game detail on top of Home (AC-11, AC-13)
- [ ] Home row tap routes by `setupStep`, building the earlier steps underneath (AC-15, AC-16)
- [ ] Game detail: Patterns section, Change sheet, primary "Start playing" / "Resume" (AC-18 to AC-20)
- [ ] Run on the emulator in English and Spanish: new Game, skip Cards, resume at each step, Change, Play and back, TalkBack on the indicator; screenshots
- [ ] `/verify`, code review, PR 2

## PR 3: iOS UI
- [ ] [P] `SetupStepIndicator.swift` with VoiceOver label (AC-5)
- [ ] [P] String Catalog `en` + `es` (AC-24)
- [ ] `PatternPickerView` takes closures; Play's sheet unchanged
- [ ] `AppNavigation`: `.createGame` pushed (also at launch, spec 008 AC-7, AC-8), `.setupGame`, `.setupCards`, `.setupPatterns` (AC-1 to AC-4, AC-9)
- [ ] `SetupGameView`, `SetupCardsView`, `SetupPatternsView`, `GamePatternsModel` (AC-6 to AC-12)
- [ ] Home row tap routes by `setupStep` (AC-15, AC-16)
- [ ] `GameDetailView`: Patterns section, Change sheet, primary action (AC-18 to AC-20)
- [ ] Run on the simulator in English and Spanish, same checks as Android, VoiceOver on the indicator; screenshots
- [ ] `/verify`, code review, PR 3

## PR 4: wrap-up
- [ ] `docs/references/ui/screen-flow.md`: screens and diagram
- [ ] Spec 012 → Done; specs index; exec plan → `completed/`
- [ ] Client reviews the new Spanish strings (AC-24)
