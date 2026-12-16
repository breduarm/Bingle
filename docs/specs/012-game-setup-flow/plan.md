# Plan 012: Game setup flow

- **Status:** Approved (owner, 2026-12-15)
- **Spec:** [spec.md](spec.md)

## Approach
The setup flow is **navigation and composition**: almost every piece exists already. Step 1 is the Create game form, and the Edit game form when the player comes back to it. Step 2 is the card list that Game detail already shows. Step 3 is the Pattern picker. The app layer (`BingleNavHost`, `AppNavigation.swift`) builds the steps out of these screens, as it builds Game detail today. Two things are new in shared logic:
1. **Where a Game resumes.** A pure rule maps a Game's contents to its setup step: no active Pattern + no Card → Cards, no active Pattern + a Card → Patterns, otherwise Done. Home's rows carry that step, so a tap navigates at once, with no extra read and no flash of the wrong screen.
2. **A Pattern picker that lives outside Play.** Its selection logic moves out of `PlayViewModel` into a reducer both use. A new `GamePatternsViewModel` drives step 3 and Game detail's new Patterns section and "Change" sheet. Play keeps its own picker, which works as today.

No new module, no new dependency, no schema change, no migration.

## Modules touched
| Module | Change |
|---|---|
| `core/database` | `GameDao`: a new query for active Games with their Card and active-Pattern counts. Query only: no entity or schema change. |
| `core/database-testing` | The fake `GameDao` gets the new query. |
| `feature/games` | `SetupStep`, `SetupRules`; Home rows carry the step; the Edit game ViewModel reports "saved" apart from "closed". |
| `feature/play` | Pattern-picker reducer pulled out of `PlayViewModel`; new `GamePatternsViewModel`; Play's entry label. |
| `sharedLogic` | Koin wiring and iOS ViewModel stores for `GamePatternsViewModel`. |
| `sharedUI` | New setup routes and screens, the step indicator, Game detail's Patterns section and primary action, strings in `values` and `values-es`. |
| `iosApp` | The same on SwiftUI; Create game moves from a sheet to a pushed screen; String Catalog `en` + `es`. New Swift files only: the project uses synchronized folders, so **no `pbxproj` edit**. |

## Domain model & interfaces
`feature/games`:
```kotlin
enum class SetupStep { Cards, Patterns, Done }                       // public: Swift reads it from GameRow

internal object SetupRules {
    /** AC-15, AC-16: where a Game opens from Home. */
    fun resumeStep(cardCount: Int, activePatternCount: Int): SetupStep
}

data class GameRow(val id: String, val nickname: String, val date: LocalDate, val setupStep: SetupStep)

internal interface GameRepository {
    /** Home's only source: each active Game with its setup step (the return type changes from List<Game>). */
    fun observeActiveGames(): Flow<List<GameWithSetup>>
    …
}
internal data class GameWithSetup(val game: Game, val setupStep: SetupStep)
```
`EditGameViewModel` sends a new `CreateGameEffect.Confirmed` on a confirm (saved or unchanged) and keeps `Close` for a cancel, so step 1 can go on to step 2 after a save (AC-9). Edit game opened from Game detail or Finished game keeps closing on save, as today.

`feature/play`:
```kotlin
/** The picker's selection logic, shared by Play and GamePatternsViewModel (pure, no coroutines). */
internal object PatternPickerRules {
    fun open(active: Set<PatternId>, known: List<WinPattern>): Set<PatternId>
    fun toggle(selection: Set<PatternId>, id: PatternId): Set<PatternId>
    fun withCreated(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>): Set<PatternId>
    fun toUi(selection: Set<PatternId>, known: List<WinPattern>, won: Set<PatternId>): PatternPickerUi
}

/** Step 3 (AC-10 to AC-12) and Game detail's Patterns section and "Change" sheet (AC-18, AC-20). */
class GamePatternsViewModel internal constructor(
    gameId: GameId,
    openPickerAtStart: Boolean,          // true for step 3
    observePlay: ObservePlayUseCase,
    setActivePatterns: SetActivePatternsUseCase,
) : ViewModel() {
    val uiState: StateFlow<GamePatternsUiState>
    val effects: Flow<GamePatternsEffect>  // Confirmed: step 3 goes on to Game detail
    fun onEvent(event: GamePatternsEvent) // OpenPicker, TogglePattern, PatternCreated, ConfirmPicker, DismissPicker, SaveErrorShown
}

data class GamePatternsUiState(
    val isLoading: Boolean,
    val active: List<ActivePatternUi>,   // name, 5×5 preview, isWon (AC-18)
    val picker: PatternPickerUi?,        // the type Play uses today
    val isSaving: Boolean,
    val saveFailed: Boolean,
)
```
`PatternPickerUi` and `PatternOptionUi` keep their shape, so Play's picker UI is shared and stays as it is.

`PlayEntryUiState` is unchanged. Only the screens' label changes, from "Play" to "Start playing" (AC-19).

## Data
- New `GameDao` query: active Games, ordered as today, each with `cardCount` (Drafts included) and `activePatternCount` (`active_patterns` rows), in one `SELECT` with sub-selects, like `observeFinished`. A Room `@Query` change with a new result row (`ActiveGameSetupRow`): **no entity change, no schema bump, no migration.**
- `DefaultGameRepository.observeActiveGames()` reads it and maps it through `SetupRules`. A shared `PlayCardMapper` builds Cards and the Bingo! dialog for both Play and `GamePatternsViewModel`.
- Saving the step 3 selection uses the existing `PlayRepository.setActivePatterns`, in one transaction as today.

## UI
**Navigation, both platforms** (the app layer decides every route):

| From | Action | Back stack after |
|---|---|---|
| Home | Create game | Home → CreateGame (step 1, new) |
| CreateGame | Next (saved) | Home → SetupGame(id) → SetupCards(id) |
| SetupCards | Next / Skip for now | … → SetupCards → SetupPatterns(id) |
| SetupCards | back | Home → SetupGame(id) (step 1, edit form, AC-9) |
| SetupGame | Next | Home → SetupGame → SetupCards |
| SetupGame | back | Home (Game stays saved) |
| SetupPatterns | back | … → SetupCards (nothing saved, AC-12) |
| SetupPatterns | Done | Home → GameDetail(id) (AC-11, AC-13) |
| Home | tap row, step Cards | Home → SetupGame → SetupCards (AC-15) |
| Home | tap row, step Patterns | Home → SetupGame → SetupCards → SetupPatterns (AC-15) |
| Home | tap row, step Done | Home → GameDetail (AC-16) |
| GameDetail | Start playing / Resume | … → Play; back to GameDetail (AC-22, AC-23) |

Building the earlier steps under a resumed step keeps AC-9 and AC-12 true for resumed Games too.

- **Android (`sharedUI`)**
  - New routes `SetupGame(gameId)`, `SetupCards(gameId)`, `SetupPatterns(gameId)` in `BingleNavHost`.
  - `ui/designsystem/SetupStepIndicator.kt` (AC-5), with a `contentDescription` like "Step 2 of 3, Cards".
  - `ui/games/CreateGameScreen.kt`: the step indicator and "Next" when it is step 1. `EditGameRoute` gets a setup variant, `ui/games/SetupGameScreen.kt`.
  - `ui/cards/SetupCardsScreen.kt` reuses `CardListSection`, with "Add card", "Next", and "Skip for now" when the list is empty (AC-6 to AC-8).
  - `ui/play/SetupPatternsScreen.kt` is a full screen around `PatternPickerContent` (AC-10). `PatternPickerContent` takes callbacks instead of `PlayEvent`, so Play, step 3 and Game detail share it.
  - `ui/games/GameDetailScreen.kt`: Patterns section with "Change" → picker sheet (AC-18, AC-20), and the play action as the primary button (AC-19).
  - The "New pattern" hand-back key (`CREATED_PATTERN_KEY`) now works for any route under the Pattern editor, not just Play.
- **iOS (`iosApp`)**
  - `AppNavigation.swift`: routes `.createGame`, `.setupGame`, `.setupCards`, `.setupPatterns`. Create game becomes a pushed screen like the other steps, not a sheet; the launch auto-open (spec 008 AC-7) pushes it on the empty path.
  - `DesignSystem/SetupStepIndicator.swift`.
  - `SetupGameView` (in `Features/Games/CreateGameView.swift`, beside the form it reuses), `Features/Cards/SetupCardsView.swift`, `Features/Play/SetupPatternsView.swift`, `Features/Play/GamePatternsModel.swift`.
  - `PatternPickerView` takes closures instead of `PlayEvent`. `GameDetailView` gets the Patterns section, the "Change" sheet and the primary action.
- **Strings:** new keys for the step names, "Step %1$d of %2$d", "Next", "Skip for now", "Done", "Start playing", the Patterns section title, "Change", and the step 3 hints, in `values` + `values-es` and in the String Catalog `en` + `es`. They use spec 011's term table, and `TranslationCompletenessTest` covers them.
- `docs/references/ui/screen-flow.md`: new navigation diagram and screen rows.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-3, AC-4 | `CreateGameViewModelTest` (existing cases stay: save once, cancel saves nothing); the route change is checked by hand (nav is app-layer) |
| AC-2 | Existing `HomeViewModelTest` launch cases stay green; checked by hand on both platforms |
| AC-5 | Manual: TalkBack and VoiceOver read "Step N of 3, <name>" |
| AC-6, AC-7, AC-8 | `CardListViewModelTest` (existing; the list is reused); Skip shown only for an empty list: by hand |
| AC-9 | `EditGameViewModelTest`: a save, an unchanged confirm and a double confirm report `Confirmed`; cancel reports `Close` |
| AC-10 | `GamePatternsViewModelTest.\`step 3 opens the picker at once with built-ins then custom and nothing selected\`` ; `PatternPickerRulesTest` |
| AC-11 | `GamePatternsViewModelTest.\`confirm saves the selection and sends Confirmed\`` , `.\`cannot confirm with nothing selected\`` |
| AC-12 | `GamePatternsViewModelTest.\`dismiss saves nothing\`` |
| AC-13 | By hand (back stack) |
| AC-14 | Existing repository tests (Game and Cards saved as they go); by hand: kill the app mid-step |
| AC-15, AC-16 | `SetupRulesTest` (all four combinations, Drafts count as Cards); `DefaultGameRepositoryTest.\`active games carry their setup step\``; `HomeViewModelTest.\`rows carry the setup step\`` ; `GameDaoTest.\`active games carry their card and active pattern counts in list order\`` |
| AC-17 | By hand: the row is unchanged |
| AC-18 | `GamePatternsViewModelTest.\`lists the active patterns in catalog order with preview and won state\`` , `.\`ignores an active pattern the catalog no longer has\`` |
| AC-19 | `PlayEntryViewModelTest` (existing: Disabled / Enabled(callCount)) |
| AC-20 | `GamePatternsViewModelTest.\`change opens the picker with the current selection and won marks\`` ; `.\`a change that completes a pattern stores the win and announces it\`` (see Risks R1) |
| AC-21 | `PlayViewModelTest` (every picker case stays green after the reducer is pulled out) |
| AC-22 | `PlayViewModelTest.\`a game set up with patterns opens on the board without the picker\`` |
| AC-23 | Existing `PlayViewModelTest` resume cases |
| AC-24 | `TranslationCompletenessTest` (Android); String Catalog has no stale or missing `es` (Xcode build); client review |
| AC-25 | Nothing in the flow touches the network (no network module exists); by hand in airplane mode |
| Edge: save failure | `GamePatternsViewModelTest.\`a failed save keeps the selection and reports the error\`` |
| Edge: deleted custom Pattern | `PatternPickerRulesTest.\`open drops ids the catalog no longer has\`` |
| Spec 004 AC-6: finished Game | `GamePatternsViewModelTest.\`a finished game's patterns cannot be changed\`` |

## Risks & open questions
- **R1. Wins from "Change" on Game detail (AC-20).** *Resolved by the owner (2026-12-15): each screen announces its own.* A change confirmed on Game detail stores its wins, as Play's picker does, and Game detail shows the Bingo! dialog for them at once, reusing the Bingo! dialog UI. A change in Play is announced in Play, as today. Each win is announced once: Play does not announce it again later.
- **R2. iOS Create game moves from a sheet to a pushed screen.** The steps must read as one sequence, and a sheet for step 1 followed by pushed steps 2 and 3 does not. Launch-time auto-open (spec 008 AC-7, AC-8) keeps its behavior: it pushes onto the empty path, and back shows the empty Home.
- **R3. Pulling the picker logic out of `PlayViewModel`.** Play is the most-used screen. The reducer is pure and moves without behavior change; every existing `PlayViewModelTest` must pass unchanged before anything else builds on it (task order below).
- **R4. Several routes pushed at once on resume (AC-15).** Android: consecutive `navigate` calls in one frame; iOS: one `path` assignment. Both are standard. Checked by hand, including double-tap on a Home row.
- **R5. Size.** Four PRs, each under ~400 lines: (1) shared logic + tests, (2) Android UI, (3) iOS UI, (4) docs close-out and screen flow.

## New dependencies / ADRs
- None. No new library, no new module, no migration, no `pbxproj` edit. The pattern (app-layer composition of feature ViewModels) is ADR-0008's.
