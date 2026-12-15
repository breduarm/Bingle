# Plan 008: Game and Card adjustments

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
Three independent changes, each its own small PR, in this order. The first changes a domain rule that import (spec 006) will rely on.
- **8a, empty Cells as FREE:** a pure `CardRules.withEmptyAsFree(layout)` turns empty Cells into FREE. `SaveCardUseCase` applies it before judging a Card that isn't saved as a Draft. The editor judges validity, the leave prompts and the "Lucky numbers" tag on that same filled layout, and shows the empty-Cell count. Drafts keep saving the layout exactly as typed (AC-17). No stored data changes.
- **8b, edit a Game:** a `GameDao.update` query (no schema change), an `UpdateGameUseCase` that reuses the existing `Nickname` rules, and an `EditGameViewModel` that reuses Create game's UI state. Both platforms reuse the Create game form with an "Edit game" title. The Finished game view now *observes* its header (nickname and date) instead of reading it once, so an edit shows at once there.
- **8c, open on Create game:** `HomeViewModel` sends a one-shot `HomeEffect.OpenCreateGame` when its *first* load finds no active Games. A ViewModel lives as long as Home's back-stack entry (Android) or the app process (iOS), so "once per ViewModel" means once per launch (AC-7, AC-8). The app layer turns the effect into navigation.

## Modules touched
| Module | Change | PR |
|---|---|---|
| `core/model` | `CardRules.withEmptyAsFree(layout)`; `CardValidation` unchanged (a Draft is still "not valid as stored") | 8a |
| `feature/cards` | `SaveCardUseCase` fills empty Cells unless saving a Draft; `CardEditorViewModel` judges Save, leave prompts and the tag on the filled layout; `CardEditorUiState.emptyCount`; `CellUi.isMissing` and `EditorError.IncompleteCells` removed (empty Cells are never pointed out now), `EditorError.FlaggedCells` for flagged ones | 8a |
| `core/database` | `GameDao.update(id, nickname, date): Int` (a query, no schema change, no migration) | 8b |
| `feature/games` | `GameRepository.update`, `UpdateGameUseCase`, `EditGameViewModel` (reuses `CreateGameUiState` with `isLoading`, `CreateGameEvent`, `CreateGameEffect.Close`); `HomeEffect.OpenCreateGame` in `HomeViewModel` | 8b, 8c |
| `feature/history` | `FinishedGameViewModel` observes the Game's nickname and date (`GameDao.observeById`) and combines them with the finished Game read once | 8b |
| `sharedLogic` | `GamesViewModelStore.editGame(gameId)`; Koin factory | 8b |
| `sharedUI` | Card editor: the empty-Cell note; route `EditGame(gameId)` from Game detail and the Finished game view; Create game screen reused with a mode; Home collects `HomeEffect` | 8a, 8b, 8c |
| `iosApp` | the same: Card editor note; `EditGameView` (reusing the Create game form) as a sheet from Game detail and the Finished game view; `HomeModel` effect opens the Create game sheet | 8a, 8b, 8c |

## Domain model & interfaces
```kotlin
// core/model
public object CardRules {
    /** Every empty Cell made FREE (spec 008 AC-11). Numbers and FREE Cells are untouched. */
    public fun withEmptyAsFree(layout: CardLayout): CardLayout
}

// feature/cards
data class CardEditorUiState(/* … */ val emptyCount: Int /* AC-14 */)

// feature/games
internal interface GameRepository { /* … */ suspend fun update(id: GameId, nickname: String, date: LocalDate): AppResult<Boolean> } // false: no such Game
internal class UpdateGameUseCase(repository: GameRepository) {
    suspend operator fun invoke(id: GameId, rawNickname: String, date: LocalDate): UpdateGameResult
}
internal sealed interface UpdateGameResult { Updated; InvalidNickname(error); NotFound; Failed(error) }
class EditGameViewModel(gameId: GameId, /* … */) : ViewModel() { val uiState: StateFlow<CreateGameUiState>; val effects: Flow<CreateGameEffect>; fun onEvent(event: CreateGameEvent) }
sealed interface HomeEffect { data object OpenCreateGame : HomeEffect }
class HomeViewModel { /* … */ val effects: Flow<HomeEffect> }
```

## Data
- `GameDao.update(id, nickname, date)` is an `@Query("UPDATE games …")` returning the row count. **No schema change and no migration.**
- 8a stores nothing new: a saved Card's empty Cells are stored as FREE through the existing Cells encoding. Old Drafts are untouched until saved again (AC-17).

## UI
- **8a:**
  - A plain-text note "N empty cells will be saved as FREE" while any Cell is empty (AC-14). It shares the line above the grid with the "Lucky numbers" tag, since the two mostly show together; the grid already reserves that line's height, so it doesn't resize while typing. (Changed from "under the grid" during 8a.)
  - The flagged-Cells message replaces the old "Fill in or flag every Cell" one.
- **8b:**
  - **Android:** an "Edit game" text button in Game detail's and the Finished game view's top bar opens route `EditGame(gameId)`, the Create game screen in edit mode: title "Edit game", fields filled in, no autofocus. Save or Cancel pops it.
  - **iOS:** the same, as a sheet holding the Create game form in edit mode.
- **8c:**
  - **Android:** `HomeRoute` collects `HomeEffect.OpenCreateGame` and navigates to `CreateGame`, so back returns to Home.
  - **iOS:** `HomeModel` forwards the effect, and `AppNavigation` sets `isCreatingGame = true`.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | UI (previews, manual run): "Edit game" in Game detail and the Finished game view |
| AC-3 | `UpdateGameUseCaseTest` (trimmed, required, 40 characters, date kept as chosen); `GameDaoTest.update changes nickname and date only`; `EditGameViewModelTest` (loads current values, saves, closes) |
| AC-4 | `EditGameViewModelTest` (cancel closes without saving; unchanged confirm closes without saving) |
| AC-4a | `GameDaoTest` (active order follows the new date); History order is by finish time (existing test) |
| AC-5 | `EditGameViewModelTest.\`double confirm saves once\`` |
| AC-6 | `EditGameViewModelTest.\`save failure keeps input and shows error\``, `UpdateGameUseCaseTest` (not found) |
| Finished view refresh (AC-3) | `FinishedGameViewModelTest.\`header follows an edit\`` |
| AC-7, AC-10 | `HomeViewModelTest` (first load empty → one `OpenCreateGame`; first load with Games → none) |
| AC-8 | `HomeViewModelTest` (Games deleted or finished later → no effect; only once per ViewModel); manual run |
| AC-9 | Navigation (manual run): create from the launch screen → Game detail → back → Home |
| AC-11 | `CardRulesTest` (`withEmptyAsFree`); `SaveCardUseCaseTest.\`empty cells are saved as free\``; `CardEditorViewModelTest` (saves and closes; emptying a FREE Cell is no change). FREE Cells already round-trip through storage (spec 002 tests). |
| AC-12, AC-13 | `SaveCardUseCaseTest` (standard with the center empty; lucky numbers with empty Cells) |
| AC-14 | `CardEditorViewModelTest` (the tag and `emptyCount` follow the filled layout) |
| AC-15 | `SaveCardUseCaseTest` and `CardEditorViewModelTest` (flagged → refused; no number → refused; empty alone → saved) |
| AC-16 | `CardEditorViewModelTest` (leave prompts by the filled layout) |
| AC-17 | `CardEditorViewModelTest.\`an old draft with empty cells saves as a card\``; `BingoCard` still a Draft until then |
| AC-18 | Everything is local (manual run in airplane mode) |

**Existing tests that change meaning:** spec 002's tests for AC-12 (empty stays empty), AC-28 (empty blocks Save) and AC-32 (empty leads to the Draft prompt) test behavior this spec replaces. They will be **rewritten to the new criteria**, not deleted, and each rewrite is named in the PR. This is not weakening a test to make a build pass: the approved spec changed.

## Risks & open questions
- **A forgotten number saves silently as lucky numbers.** This is the client's choice (option C). The empty-Cell note and the live tag are the safeguard, and the client can watch for it in use.
- **The "Lucky numbers" tag while typing a standard card:** with empty counted as FREE, the tag shows until the 24th number is typed. That's true of what Save would do, but it may read as noise. If the client dislikes it, the tag could be hidden while the empty-Cell note is up. That's a small follow-up.
- **Launch on Android after the back stack is restored** (process death, or a destroyed activity): a new `HomeViewModel` sends the effect again. *Corrected during 8c:* that is not a cold start (AC-7), and with Create game restored on top it would reopen right after Cancel (AC-8). Home remembers that the launch was handled in `rememberSaveable` state, saved with its back-stack entry, so a restore ignores the new effect; a true cold start has no saved state. No new dependency (a `SavedStateHandle` in the ViewModel would add one).

## New dependencies / ADRs
None. No migration (`GameDao.update` is a query).
