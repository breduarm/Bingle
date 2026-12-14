# Plan 004: Game history

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
**No schema change.** Spec 001 already gave `games` a nullable `finishedAtEpochMs` column for this spec, and Home already lists only Games where it is null. A Game is finished when that column is set. The database stays at version 3. 004 adds only queries and one transaction, so there is **no migration**.

**Finishing lives in `feature/play`**, because the action is on Play and needs Play's Call and win counts.
- A `PlayDao.finishGame(gameId, at)` transaction sets the column only when the Game is active and has at least one Call. It reports whether it did, so a double tap finishes once (AC-5).
- Play's write transactions refuse a finished Game, as a backstop behind the navigation (AC-7). These are: record a Call, undo, set Patterns, and apply wins.
- After a finish, Play sends a one-time `Finished` effect, and each platform navigates to History, with Home under it.

**History and the Finished game view are a new `feature/history` module** ([ARCHITECTURE Target](../../ARCHITECTURE.md#target)), which depends only on `core/*`.
- **History:** one `GameDao` query lists finished Games, with their win counts, in finish order.
- **Finished game view:** it reads the Game row and the existing `PlayDao.loadPlay` snapshot. It rebuilds marks and winning cells with the pure `WinRules`, `Calls` and `BuiltInPattern` from `core/model`, so it repeats no rule that Play owns.
- Because a finished Game never changes, the view reads it once rather than observing it.

**Game detail for a finished Game:** `GameDetailUiState` gains `Finished`, and the screen leaves at once. Nothing navigates there for a finished Game, but this closes any stale back stack (AC-7). Game detail's Play entry point is hidden for a finished Game.

**The read-only card grid** that Play built in 3c is reused as a design-system grid on each platform. It takes a small platform-side cell model, so the Play screen and the Finished game view draw the same Card. This is a UI refactor with no behavior change for Play.

Two PRs:
- **4a:** finish, the read side, `feature/history` with its ViewModels, and tests
- **4b:** screens on both platforms

## Modules touched
| Module | Change | Step |
|---|---|---|
| `core/model` | `Game` gains `finishedAt: Instant?` (null while active) | 4a |
| `core/database` | `GameDao.observeFinished()` (finished Games and win counts) and `GameDao.getById()`. `PlayDao.finishGame()` transaction. Play write transactions refuse a finished Game. `PlayRows` gains `isFinished`. **No new entity, no version change, no migration** | 4a |
| `feature/games` | `GameMapper` maps `finishedAt`. `GameDetailUiState.Finished` | 4a |
| `feature/play` | `FinishGameUseCase`. `PlaySnapshot.isFinished`. `PlayViewModel` gets the finish prompt, the save error and a `PlayEffect.Finished` effect. `PlayEntryUiState` becomes `Hidden` for a finished Game | 4a |
| `feature/history` | **new module** (`bingle.kmp.feature`): domain, data, presentation and di; `HistoryViewModel`, `FinishedGameViewModel` | 4a |
| `sharedLogic` | depends on and `export`s `feature:history`, and adds `historyModule` to `appModules`. New iosMain `HistoryViewModelStore`; `PlayViewModelStore` unchanged | 4a |
| `sharedUI` | `ui/history/` (History, Finished game view). Routes `History` and `FinishedGame(gameId)`. "Finish game" on Play. History entry point on Home. The shared read-only grid moves to `ui/designsystem` | 4b |
| `iosApp` | `Features/History/` (same screens). `AppNavigation` gets `.history` and `.finishedGame(gameId)`. "Finish game" on Play, History on Home, and the shared grid moves to `DesignSystem/` | 4b |

`settings.gradle.kts` gets `include(":feature:history")`. New Swift files are picked up by the synchronized group, so **`project.pbxproj` is not edited**.

## Domain model & interfaces
```kotlin
// core/model
public data class Game(val id: GameId, val nickname: String, val date: LocalDate, val createdAt: Instant, val finishedAt: Instant? = null)

// core/database
public interface GameDao {
    // existing: observeActive(), observeById(id), insert(game)
    /** Finished Games, most recently finished first, each with its number of wins. */
    @Query("SELECT g.*, (SELECT COUNT(*) FROM wins w WHERE w.gameId = g.id) AS winCount FROM games g WHERE g.finishedAtEpochMs IS NOT NULL ORDER BY g.finishedAtEpochMs DESC, g.createdAtEpochMs DESC")
    public fun observeFinished(): Flow<List<FinishedGameRow>>
    public suspend fun getById(id: String): GameEntity?
}
public data class FinishedGameRow(@Embedded val game: GameEntity, val winCount: Int)

public abstract class PlayDao {
    /** Sets `finishedAtEpochMs` when the Game is active and has a Call. False otherwise (already finished, no Calls, no Game). */
    @Transaction public open suspend fun finishGame(gameId: String, atEpochMs: Long): Boolean
    // recordCall / undoLastCall / setActivePatterns / applyWinChanges: no write when the Game is finished
    //   (recordCall and setActivePatterns return false, undoLastCall returns null).
}
public data class PlayRows(/* existing */, val isFinished: Boolean)

// feature/play
internal class FinishGameUseCase(repository: PlayRepository, clock: Clock) {
    suspend operator fun invoke(gameId: GameId): AppResult<Boolean>   // true: finished now
}
sealed interface PlayEffect { data object Finished : PlayEffect }
// PlayEvent: + OpenFinish, ConfirmFinish, CancelFinish
// PlayUiState: + canFinish (≥ 1 Call, no Bingo! open), finishPrompt: FinishPromptUi?(callCount, winCount), isFinishing
// PlayViewModel: + effects: Flow<PlayEffect>
// PlayEntryUiState: + Hidden (finished Game)

// feature/games
// GameDetailUiState: + Finished

// feature/history
internal interface HistoryRepository {
    fun observeFinishedGames(): Flow<List<FinishedGameSummary>>
    suspend fun loadFinishedGame(id: GameId): AppResult<FinishedGame?>
}
internal data class FinishedGameSummary(val game: Game, val winCount: Int)
internal data class FinishedGame(val game: Game, val cards: List<BingoCard>, val calls: List<Int>, val activePatterns: Set<PatternId>, val wins: List<Win>)

sealed interface HistoryUiState { Loading; Empty; Content(rows: List<HistoryRowUi>); Error }
data class HistoryRowUi(val gameId: String, val nickname: String, val date: LocalDate, val winCount: Int)
class HistoryViewModel : ViewModel { val uiState: StateFlow<HistoryUiState> }

sealed interface FinishedGameUiState { Loading; NotFound; Error; Content(...) }
// Content: nickname, date, finishedAt (LocalDateTime in the current time zone), wins: List<FinishedWinUi(card label/number, patternName, call: CallUi)>,
//   patterns: List<PatternResultUi(name, isWon)>, calls: List<NumberedCallUi(position, number, letter)>,
//   cards: List<FinishedCardUi(id, label, number, isDraft, cells (number, isFree, isMarked, column, row), wonPatterns, winningCells per win)>
class FinishedGameViewModel(gameId: GameId) : ViewModel { val uiState: StateFlow<FinishedGameUiState> }
```
- **As built (4a):** a few details differ from the sketch above, with no change in behavior. The reasons are in the exec plan's decision log.
  - Play's writes to a finished Game throw `GameFinishedException` inside their transaction instead of returning false. The repository already turns any storage exception into `AppError.Storage`, so Play shows its save error.
  - `PlayDao.observeIsFinished` feeds `PlayEntry`, and `observePlayChanges` also emits when the Game is finished.
  - The Game ↔ `GameEntity` mapping moved from `feature/games` to `core/database`, as the Card mapping did in 003, so `feature/history` reads Games without depending on `feature/games`.
  - Wins on the same Call are ordered by Card number, then by Pattern.
  - A finished Game seen in Play's snapshot (finished on another screen) also sends `PlayEffect.Finished`, once.
  - `FinishedGame.activePatterns` holds Pattern ids, and the mapper turns them into names, so the domain type stays free of how Patterns are drawn. A win whose Card, Call or Pattern can't be shown is left out of the view rather than failing it, and anything else that fails while building the view shows its error state.
  - Card writes to a finished Game are not refused in storage, only by navigation (Game detail leaves, AC-7), as planned. History's win count includes wins on Patterns the view can't show yet; the two can only differ once spec 005 adds custom Patterns.
- Pure mapping (`FinishedGameMapper`) turns a `FinishedGame` into the `Content` state, and is tested on its own:
  - Wins are sorted by the position of their winning Call.
  - Marks come from `WinRules`, and winning cells from `WinRules.completedShape`.
  - Drafts have no marks.
- Pattern names: built-ins via `BuiltInPattern.of(id)`. An id that is not a built-in is skipped until spec 005, which must keep a finished Game's custom Patterns readable (see Risks).
- `Clock` comes from the app graph, as in `feature/games` and `feature/cards`.

## Data
- **No new table, no column, no version change, no migration.** `finishedAtEpochMs` exists since version 1.
- New queries only: `GameDao.observeFinished`, `GameDao.getById`, the `finishGame` update, a protected `finishedAt(gameId)` read used by the Play transactions and by `loadPlay`, and `observeIsFinished(gameId)` for the Play entry.
- **Finishing is atomic:** one `UPDATE games SET finishedAtEpochMs = :at WHERE id = :id AND finishedAtEpochMs IS NULL`, run inside a transaction that first checks there is a Call. Process death leaves the Game either active or finished (spec edge case).
- **Win counts** come from the `wins` table, which already holds one row per (Card, Pattern) win.

## UI
- **Android (`sharedUI`):**
  - Routes `History` and `FinishedGame(gameId)`.
  - On `PlayEffect.Finished`: `navigate(History) { popUpTo(Home) }`, so back goes to Home (AC-4).
  - Home's top bar gets a "History" action (AC-8).
  - Play: "Finish game" sits in the top bar's overflow menu, away from the keypad (AC-1). There is an `AlertDialog` confirm with the counts (AC-3). The error is shown in Play's existing message line.
  - Game detail: on `Finished`, pop back.
  - `ui/history/HistoryScreen` (list, empty) and `FinishedGameScreen`. The Calls are wrapped chips numbered "1. B-7". Each Card uses the shared grid, and a Draft shows the "Incomplete" tag and "Not played".
- **iOS (`iosApp/Features/History`):**
  - `HistoryView`/`HistoryModel` and `FinishedGameView`/`FinishedGameModel`, with stateless Content views and previews.
  - `AppNavigation`: `.history` and `.finishedGame(gameId)`. After a finish the path becomes `[.history]`.
  - Home gets a toolbar "History" button.
  - Play: "Finish game" goes in a toolbar `Menu`, with a confirmation dialog.
  - `PlayView` gets an `onFinished` callback.
- **Accessibility:**
  - Calls are read as "B 7, call 1 of 20", and each win as one item.
  - Cells are read as in 003, and Drafts as "Incomplete, not played".
  - Nothing relies on color alone, and touch targets are at least 48dp.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | `PlayViewModelTest`: `canFinish is false with no calls`, `canFinish is true after a call`, `canFinish is false while bingo is open` |
| AC-3 | `PlayViewModelTest`: `open finish shows the call and win counts`, `cancel finish changes nothing and keeps the entry` |
| AC-4 | `PlayViewModelTest`: `confirm finish emits finished once saved`; `PlayDaoTest`: `finish game stores the finish time`; `GameDaoTest`: `finished games are ordered by finish time with win counts` (a Game finished through `PlayDao.finishGame` leaves the active list and joins the finished one) |
| AC-5 | `PlayDaoTest`: `finish game twice finishes once`; `PlayViewModelTest`: `double confirm finishes once and emits once` |
| AC-6 | `PlayDaoTest`: `finish keeps cards calls patterns and wins`; `DefaultHistoryRepositoryTest`: `loads a finished game unchanged with drafts`; `PlayUseCasesTest`: `reconcile writes nothing for a finished game` |
| AC-7 | `PlayDaoTest`: `play writes are refused once finished`; `PlayViewModelTest`: `a finished game blocks calls undo and patterns`; `GameDetailViewModelTest`: `a finished game is finished state`; `PlayEntryViewModelTest`: `a finished game hides the play entry` |
| AC-8, AC-9 | Home UI (manual run and previews); `DefaultGameRepositoryTest`: `a finished game keeps its finish time and is not active` (Home's empty state is then spec 001's) |
| AC-10 | `GameDaoTest`: `games without a finish time stay active` (existing rows have null) |
| AC-11 | `GameDaoTest`: `finished games are ordered by finish time with win counts`; `HistoryViewModelTest`: `rows show nickname date and win count` |
| AC-12 | `HistoryViewModelTest`: `no finished games is empty` |
| AC-13 | UI: History → Finished game → back (manual run); `HistoryViewModelTest`: `rows carry the game id` |
| AC-14 | `FinishedGameMapperTest`: `header shows nickname date and finish time in the time zone` |
| AC-15 | `FinishedGameMapperTest`: `wins ordered by winning call with card and letter`, `no wins says no bingo`, `two wins on one call are two entries` |
| AC-16 | `FinishedGameMapperTest`: `calls numbered in call order with letters` |
| AC-17 | `FinishedGameMapperTest`: `cards keep list order and card n`, `marks follow the calls and kinds`, `winning cells per win`, `drafts are unmarked and flagged not played` |
| AC-18 | `FinishedGameMapperTest`: `active patterns show won or not won` |
| AC-19 | `PlayDaoTest`: `a finished game reads back the same after reopening the database file` (real database file, both platforms) |
| AC-20 | No network code exists; manual run in airplane mode |
| AC-21 | Manual run: a 100-Game History and a 36-Card, 75-Call Game on the emulator and the simulator |
| Errors | `PlayViewModelTest`: `a failed finish keeps the game active and shows the error`; `FinishedGameViewModelTest`: `a read failure is error`, `an unknown or active game is not found` |

DAO tests run on both platforms, as in 003.

## Risks & open questions
- **Custom Patterns (spec 005).** A finished Game must still show a custom Pattern's name and shape after it is deleted (spec edge case). 004 knows only built-ins. Spec 005 must keep deleted Patterns readable for finished Games, for example by soft delete or by keeping a copy with the Game. That is a forward note for 005, not work in 004.
- **Play open on two screens** (the accepted risk from 003). If one Play screen finishes the Game, the other one's next write is refused by the DAO. It then shows the save error, and closes when its snapshot reports `isFinished`.
- **The grid refactor** touches Play's UI from 3c. It is limited to moving the grid and changing its input type, and it is checked with the existing previews and a Play run.

## New dependencies / ADRs
- **No new dependency, no migration, no ADR.** The new `feature/history` module follows the target in ARCHITECTURE.md and ADR-0002, as `feature/play` did.
