# Plan 009: Delete Games

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
Deleting is one row: every table under a Game (`cards`, `calls`, `active_patterns`, `wins`, `finished_game_patterns`) already has `ON DELETE CASCADE` on its Game, so `DELETE FROM games WHERE id = ?` removes a Game with everything in it in one statement, and `DELETE FROM games` removes them all. A single statement is atomic, which gives AC-17 for free. Three small PRs, each usable on its own:
- **9a, "Delete game" from the Game's screen:** the DAO queries, a delete use case in `feature/games` (active Games) and in `feature/history` (finished ones). `GameDetailViewModel` and `FinishedGameViewModel` gain a delete event, a prompt in their state, and a `Deleted` effect. The rule "ask only when there's something to lose" (AC-5, AC-5a) is a pure function in `feature/games`. A finished Game always asks.
- **9b, swipe to delete on Home and History:** `HomeViewModel` and `HistoryViewModel` gain a `DeleteGame(id)` event that deletes at once (AC-5b) and a one-shot error effect. Android gets a reusable swipe-to-reveal row; iOS uses `List`'s native `.swipeActions`.
- **9c, "Delete all games" in Settings:** a `DeleteAllGamesViewModel` in `feature/games` observes the active and finished counts, shows the entry only at two or more Games (AC-11), and owns the warning. Settings gets its first ViewModel-backed section on both platforms.

Each feature keeps its own repository over the shared `GameDao` (as today), so `feature/history` doesn't call `feature/games`.

## Modules touched
| Module | Change | PR |
|---|---|---|
| `core/database` | `GameDao.delete(id): Int`, `GameDao.deleteAll(): Int`, `GameDao.observeContents(id): Flow<GameContentsRow>` (Card count with Drafts, Call count), `GameDao.observeCounts(): Flow<GameCountsRow>` (active, finished). Queries only: **no schema change, no migration.** A DAO test proves the cascade. | 9a, 9c |
| `feature/games` | `GameRepository.delete/deleteAll/observeContents/observeCounts`; `DeleteGameUseCase`, `DeleteAllGamesUseCase`; `DeleteRules.needsConfirm`; `GameDetailViewModel` (events, prompt, effect); `HomeViewModel` (`DeleteGame` event, `HomeEffect.DeleteFailed`); new `DeleteAllGamesViewModel` | 9a, 9b, 9c |
| `feature/history` | `HistoryRepository.delete`; `DeleteFinishedGameUseCase`; `FinishedGameViewModel` (events, prompt, effect); `HistoryViewModel` (`DeleteGame` event, `HistoryEffect.DeleteFailed`) | 9a, 9b |
| `sharedLogic` | iOS stores: `GamesViewModelStore.deleteAllGames()`; Koin factories | 9a–9c |
| `sharedUI` | Overflow menu with "Delete game" on Game detail and Finished game; the delete dialog; `SwipeToRevealRow` in the design system; Home and History rows; Settings "Data" section, warning and snackbar; strings; two vector drawables (more, trash) in `composeResources/drawable` | 9a, 9b, 9c |
| `iosApp` | `Menu` with a destructive "Delete game" and an alert on Game detail and Finished game; `.swipeActions` on Home and History; `SettingsModel` and a "Data" section; strings | 9a, 9b, 9c |
| `docs` | Spec status; screen flow (delete paths); tech debt #6 closed; `ARCHITECTURE.md` if it lists Settings as UI-only | each PR as it lands |

## Domain model & interfaces
> **Updated during 9a** (see the exec plan's decision log): the prompt's counts and flags live on each screen's `Content` (`cardCount`, `callCount`, `isDeletePromptShown`, `isDeleting`, `deleteFailed`) instead of a `DeletePromptUi`; `DeleteRules.needsConfirm(isFinished, GameContents)`; the error event is `DeleteErrorShown`; a failed delete shows an alert, not a snackbar; the shared delete UI is in `ui/designsystem` and `DesignSystem/`.
>
> **Updated during 9c:** `DeleteRules.showsDeleteAll(GameCounts)`; `DeleteAllGamesUseCase` returns `AppResult<Int>` (Games deleted); the events are `DeleteAllTapped`, `DeleteAllConfirmed`, `DeleteAllDismissed` and `DeleteErrorShown`; a failed count read hides the section.

```kotlin
// core/database
public data class GameContentsRow(val cardCount: Int, val callCount: Int)   // cards include Drafts
public data class GameCountsRow(val active: Int, val finished: Int)
public interface GameDao {
    /* … */
    @Query("DELETE FROM games WHERE id = :id") public suspend fun delete(id: String): Int          // 0: no such Game
    @Query("DELETE FROM games") public suspend fun deleteAll(): Int
    @Query("SELECT (SELECT COUNT(*) FROM cards WHERE gameId = :id) AS cardCount, (SELECT COUNT(*) FROM calls WHERE gameId = :id) AS callCount")
    public fun observeContents(id: String): Flow<GameContentsRow>
    @Query("SELECT COUNT(CASE WHEN finishedAtEpochMs IS NULL THEN 1 END) AS active, COUNT(finishedAtEpochMs) AS finished FROM games")
    public fun observeCounts(): Flow<GameCountsRow>
}

// feature/games — domain
internal object DeleteRules {
    /** AC-5, AC-5a: ask when the Game has any Card (Drafts included) or Call, or is finished. */
    fun needsConfirm(isFinished: Boolean, cardCount: Int, callCount: Int): Boolean
    /** AC-11: "Delete all games" shows at two or more Games in total. */
    fun showsDeleteAll(active: Int, finished: Int): Boolean
}
internal class DeleteGameUseCase(repository: GameRepository) { suspend operator fun invoke(id: GameId): AppResult<Boolean> }
internal class DeleteAllGamesUseCase(repository: GameRepository) { suspend operator fun invoke(): AppResult<Unit> }

// feature/games — presentation
/** The confirm prompt (AC-5). Counts are 0 when there's nothing; the UI then leaves out the counts line. */
data class DeletePromptUi(val nickname: String, val date: LocalDate, val cardCount: Int, val callCount: Int)

sealed interface GameDetailUiState { /* … */ data class Content(/* …, */ val deletePrompt: DeletePromptUi?, val isDeleting: Boolean, val deleteFailed: Boolean) }
sealed interface GameDetailEvent { DeleteTapped; DeleteConfirmed; DeleteDismissed; ErrorShown }
sealed interface GameDetailEffect { data object Deleted }   // → Home (AC-7)

sealed interface HomeEvent { data class DeleteGame(val id: String) }   // swipe, no prompt (AC-5b)
sealed interface HomeEffect { OpenCreateGame; DeleteFailed }            // DeleteFailed: AC-17, a snackbar/alert

class DeleteAllGamesViewModel : ViewModel() { val uiState: StateFlow<DeleteAllGamesUiState>; val effects: Flow<DeleteAllGamesEffect>; fun onEvent(e: DeleteAllGamesEvent) }
data class DeleteAllGamesUiState(val isVisible: Boolean, val activeCount: Int, val finishedCount: Int, val isWarningShown: Boolean, val isDeleting: Boolean, val deleteFailed: Boolean)
sealed interface DeleteAllGamesEvent { Tapped; Confirmed; Dismissed; ErrorShown }
sealed interface DeleteAllGamesEffect { data object AllDeleted }       // "All games deleted" (AC-15)

// feature/history — same shape: DeleteFinishedGameUseCase; FinishedGameEvent/Effect (Deleted → History, AC-8);
// FinishedGameUiState.Content gains deletePrompt/isDeleting/deleteFailed; HistoryEvent.DeleteGame; HistoryEffect.DeleteFailed.
```
- **Double tap (AC-16):** each ViewModel ignores a confirm (or a row delete of the same id) while one is in flight, and sends `Deleted` once.
- **The screen's own Game vanishing:** after a delete, `observeGame` emits null. Game detail and Finished game keep their last content while `isDeleting`/after `Deleted`, so the user never sees a "not found" flash before navigating.
- Game detail's prompt counts come from `GameDao.observeContents`; Finished game already has its Cards and Calls in state.

## Data
- Four queries on `GameDao`; two small result rows. **No schema change and no migration.**
- **Cascade check:** the first task is a DAO test that a deleted Game takes its Cards, Calls, active Patterns, wins and finished Pattern copies with it, and leaves custom Patterns and other Games alone (AC-10). Nothing in the code relies on the cascade yet. If Room turns out not to enforce foreign keys on this driver, `delete` becomes a `@Transaction` that deletes the children first. Still no migration. I'll stop and tell you before taking that path.
- Card images: none are stored yet (spec 006).

## UI
- **9a, Android:** Game detail and Finished game keep the visible "Edit game" button and add a ⋮ `IconButton` with a `DropdownMenu` holding "Delete game" in the error color (a vector drawable, since the project has no icons library). An `AlertDialog`: title "Delete game?", the nickname and date, the counts line when there are any, "This can't be undone.", "Cancel" and "Delete" (error color). `Deleted` pops to Home (Game detail) or History (Finished game). A failure shows a snackbar and keeps the screen (AC-17).
- **9a, iOS:** a toolbar `Menu` ("…" image `ellipsis.circle`) with `Button("Delete game", role: .destructive)`, next to "Edit game". `.alert` with a destructive "Delete". `Deleted` dismisses the view.
- **9b, Android:** `SwipeToRevealRow` in `ui/designsystem`, built on Compose Foundation's `AnchoredDraggableState` (already a dependency): two anchors (closed, open at the button's width, ≥ 48dp); the swipe can't go past the button, so it never deletes (AC-3). The screen holds the id of the one open row (AC-4); scrolling (`listState.isScrollInProgress`), tapping the content, or opening another row closes it. Layout direction comes from Compose, so RTL flips for free. Each row adds a `CustomAccessibilityAction("Delete")`. A failure shows an alert.
- **9b, iOS:** `.swipeActions(edge: .trailing, allowsFullSwipe: false) { Button(role: .destructive) { … } label: { Label("Delete", systemImage: "trash") } }` on Home and History rows. The system already keeps one row open, closes on scroll and tap, flips for RTL, and exposes the action to VoiceOver.
- **9c, both:** Settings gains a "Data" section under Patterns, only when `isVisible` (AC-11, AC-12). The warning dialog builds its counts line from active and finished counts, leaving out a zero ("5 finished games"). "Delete all" is the destructive, non-default button. After `AllDeleted`: an Android snackbar; on iOS a short banner overlay that fades out (no new dependency).
- Strings go in `sharedUI` `composeResources/values/strings.xml` and the iOS string catalog, with plurals for the counts.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | UI (previews, manual run): "Delete game" in the menus |
| AC-3, AC-4 | Android: a Compose UI test is not set up in this repo, so manual run on the emulator (swipe stops at the button; scroll, tap, other row close it; RTL with a forced RTL locale). iOS: system behavior, manual run. |
| AC-5, AC-5a | `DeleteRulesTest` (empty active → no confirm; a Draft, a Card, or a Call → confirm; finished → confirm); `GameDetailViewModelTest` (empty → deletes at once, no prompt; with Cards → prompt with counts); `FinishedGameViewModelTest` (always prompts, counts from the Game) |
| AC-5b | `HomeViewModelTest.\`delete game deletes at once\``; `HistoryViewModelTest` likewise |
| AC-6 | `GameDetailViewModelTest` and `FinishedGameViewModelTest` (dismiss → no delete, prompt closed) |
| AC-7, AC-8 | `GameDaoTest.\`delete removes the game and everything in it\`` (Cards, Drafts, Calls, active Patterns, wins, finished Pattern copies); ViewModel tests (`Deleted` sent once) |
| AC-9 | Existing `HomeViewModelTest` (Empty after the last active Game goes; no `OpenCreateGame` after the first load) and `HistoryViewModelTest` (Empty) |
| AC-10 | `GameDaoTest.\`delete leaves other games and patterns alone\`` |
| AC-11, AC-12 | `DeleteRulesTest.showsDeleteAll` (0, 1, 1+1, 2+0, 0+2); `DeleteAllGamesViewModelTest` (visibility follows the counts as they change); `GameDaoTest.observeCounts` |
| AC-13, AC-14 | `DeleteAllGamesViewModelTest` (Tapped → warning with counts; Dismissed → nothing deleted) |
| AC-15 | `GameDaoTest.\`deleteAll keeps custom patterns\``; `DeleteAllGamesViewModelTest` (`AllDeleted`, then hidden) |
| AC-16 | Each ViewModel: `double confirm deletes once` (a fake repository that suspends until released) |
| AC-17 | Each ViewModel: `delete failure keeps state and reports it`; `DeleteGameUseCaseTest`/`DeleteAllGamesUseCaseTest` (storage error → Failure) |
| AC-18 | Existing `HomeViewModelTest` (first load empty → `OpenCreateGame`); manual run |
| AC-19 | Everything is local (manual run in airplane mode) |

## Risks & open questions
- **Room and foreign keys:** see Data. A test settles it first.
- **Swipe and "tap the row" on Android:** the row is also a tap target that opens the Game. While open, a tap closes it instead (AC-4). The anchored drag must not steal vertical scrolls; it only claims horizontal drags.
- **Game detail's visible "Edit game" plus a ⋮ menu** is what the spec's UX notes mean by "next to". If you'd rather have both inside the ⋮ menu, it's a small UI change.
- **iOS destructive swipe animation:** `role: .destructive` animates the row out at once; if the delete fails, the row comes back when the list re-emits, and an alert says it failed.

## New dependencies / ADRs
None. Compose Foundation's `AnchoredDraggableState` and SwiftUI's `.swipeActions` are already available. No migration, no `.pbxproj` edit (the Xcode project uses synchronized folders).
