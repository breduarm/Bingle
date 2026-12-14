# Plan 003: Play

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
A new `feature/play` module ([ARCHITECTURE Target](../../ARCHITECTURE.md#target)) holds call entry, marking and win detection. The rules that later specs need too go into `core/model` as pure functions: patterns as data (`WinPattern`, the four built-ins), marks and pattern completion per card kind. Spec 004 shows marks and wins in the finished-game view, and spec 005 adds custom `WinPattern`s. The decisions Play makes are pure functions in `feature/play/domain`, written test-first:
- what one Call does: record it and the new wins, or reject it;
- which wins to add or remove after a Pattern or Card change.

The ViewModel wraps them with storage, the Pattern picker, undo and the Bingo! dialog.

**Marks are never stored.** A Cell is marked when its number is among the Game's Calls, or when it is the FREE center of a standard Card. So a Card edited during play can never show a wrong mark (AC-30). **Wins are stored**, because they depend on history: a won Pattern stops announcing (AC-28), and a win from activating a Pattern takes the latest Call (AC-29). A win row points at its Call and its Card with cascading foreign keys. Undoing a Call (AC-22) or deleting a Card (AC-32) therefore removes its wins in the database, in the same transaction.

Game detail stays composed in the app layer. Its Play entry point comes from a small `PlayEntryViewModel(gameId)` in `feature/play`, next to the header from `feature/games` and the cards section from `feature/cards`.

New tables make the database version 3, through a Room auto-migration that only adds tables. **This migration needs approval.**

Three PRs, as in 002:
- **3a:** model, rules, storage and migration
- **3b:** play logic and ViewModels
- **3c:** screens on both platforms

## Modules touched
| Module | Change | Step |
|---|---|---|
| `core/model` | new: `PatternId`, `WinPattern`, `PatternName`, `BuiltInPattern`, `Win`, `Calls` (1–75, letter), `WinRules` (marks, completed shape per kind) | 3a |
| `core/database` | new `CallEntity`, `ActivePatternEntity`, `WinEntity`, `PlayDao`. `BingleDatabase` goes to version 3 with `AutoMigration(2 → 3)`, and `schemas/…/3.json` is committed. **Gains the Card ↔ `CardEntity` mapping** (moved from `feature/cards`) and a dependency on `core/model` | 3a |
| `feature/cards` | `data/CardMapper.kt` and its test move to `core/database`. `DefaultCardRepository` uses the moved mapping. No behavior change | 3a |
| `feature/play` | **new module** (`bingle.kmp.feature`): domain, data, presentation, di | 3a / 3b |
| `core/testing` | gains `MainDispatcherTest`, which pays tech debt #8. The copies in `feature/games` and `feature/cards` are deleted | 3b |
| `sharedLogic` | depends on and `export`s `feature:play`, adds `playModule` to `appModules`, `PlayDao` in `coreModule`. New iosMain `PlayViewModelStore` | 3a / 3b |
| `sharedUI` | `ui/play/` (Play, Pattern picker sheet, Bingo! dialog, all-Calls sheet, call keypad, compact card grid). New `Play(gameId)` route. Game detail shows the Play entry point | 3c |
| `iosApp` | `Features/Play/` (same screens). `AppNavigation` gets `.play(gameId)`. `GameDetailView` shows the Play entry point and takes an `onPlay` callback | 3c |

`settings.gradle.kts` gets `include(":feature:play")`. New Swift files are picked up by the synchronized group, so **`project.pbxproj` is not edited**.

## Domain model & interfaces
```kotlin
// core/model (pure, no I/O)
object Calls {
    val RANGE = 1..75
    fun columnOf(number: Int): Column          // 7 → B, 52 → G (AC-17); requires number in RANGE
}

@JvmInline value class PatternId(val value: String)

sealed interface PatternName {
    data class BuiltIn(val pattern: BuiltInPattern) : PatternName   // the UI localizes it
    data class Custom(val text: String) : PatternName               // spec 005
}

/** A name plus one or more shapes, each a set of cell indices (row-major, as CardLayout). Data, not code. */
data class WinPattern(val id: PatternId, val name: PatternName, val shapes: List<Set<Int>>) {
    val preview: Set<Int>                       // the first shape, for the picker's 5×5 preview (AC-5)
}

enum class BuiltInPattern(val id: PatternId) {  // ids are stored, so they never change
    SINGLE_LINE(PatternId("single_line")),      // 12 shapes: 5 rows, 5 columns, 2 diagonals
    FOUR_CORNERS(PatternId("four_corners")),    // {0, 4, 20, 24}
    X(PatternId("x")),                          // both diagonals, 9 cells
    BLACKOUT(PatternId("blackout"));            // all 25
    val pattern: WinPattern
}

data class Win(val cardId: CardId, val patternId: PatternId, val callNumber: Int)

object WinRules {
    /** Called number, or the FREE center of a STANDARD card. FREE on a lucky-numbers card: never (AC-18). */
    fun isMarked(card: BingoCard, index: Int, called: Set<Int>): Boolean
    /** The first complete shape, or null. Null for a Draft. Lucky: every cell a called number (AC-25). */
    fun completedShape(card: BingoCard, pattern: WinPattern, called: Set<Int>): Set<Int>?
}

// feature/play/domain (pure)
/** The number being typed: digits only, at most two, leading zero dropped on confirm (AC-11, AC-12). */
data class CallEntry(val digits: String) {
    fun typeDigit(d: Int): CallEntry
    fun backspace(): CallEntry
    fun parse(): Int?                          // null when nothing is typed
}

/** Everything Play reads for one Game. */
data class PlaySnapshot(
    val cards: List<BingoCard>,                // all of them, Drafts included, in list order ("Card N")
    val calls: List<Int>,                      // in the order called
    val activePatterns: Set<PatternId>,
    val wins: List<Win>,
)

sealed interface CallOutcome {
    data object OutOfRange : CallOutcome                                  // AC-13
    data class AlreadyCalled(val number: Int) : CallOutcome               // AC-14
    data object AllCalled : CallOutcome                                   // AC-15
    data class Recorded(val number: Int, val markedCards: Int, val newWins: List<Win>) : CallOutcome  // AC-16, 17, 24
}

data class WinChanges(val add: List<Win>, val remove: List<Win>) { val isEmpty: Boolean }

object PlayRules {
    fun onCall(snapshot: PlaySnapshot, patterns: List<WinPattern>, number: Int): CallOutcome
    /**
     * After a Pattern or Card change (AC-29, AC-31, AC-32). Adds wins for active Patterns that are not
     * yet won, with the latest Call as their winning Call. Removes wins whose Card no longer completes
     * the Pattern. Never removes a win only because its Pattern was made inactive (AC-9).
     */
    fun reconcile(snapshot: PlaySnapshot, patterns: List<WinPattern>): WinChanges
    fun isWon(snapshot: PlaySnapshot, pattern: PatternId): Boolean       // has at least one win
}

interface PatternCatalog { fun observePatterns(): Flow<List<WinPattern>> }   // 003: built-ins only; 005 adds custom

interface PlayRepository {
    fun observeSnapshot(gameId: GameId): Flow<PlaySnapshot>
    fun observeEntry(gameId: GameId): Flow<PlayEntry>         // complete-card count and call count
    suspend fun recordCall(gameId: GameId, number: Int, wins: List<Win>): AppResult<Unit>        // one transaction
    suspend fun undoLastCall(gameId: GameId): AppResult<Int?>                                    // its wins cascade
    suspend fun setActivePatterns(gameId: GameId, ids: Set<PatternId>, newWins: List<Win>): AppResult<Unit>
    suspend fun applyWinChanges(gameId: GameId, changes: WinChanges): AppResult<Unit>
}
// Use cases: ObservePlayUseCase, ObservePlayEntryUseCase, EnterCallUseCase, UndoCallUseCase,
// SetActivePatternsUseCase, ReconcileWinsUseCase.

// feature/play/presentation
PlayEntryViewModel(gameId) → StateFlow<PlayEntryUiState>    // Loading | Disabled (no complete card) | Play | Resume(callCount)
PlayViewModel(gameId)      → StateFlow<PlayUiState>, onEvent(PlayEvent)
PlayUiState(
    isLoading, error: PlayError?,                  // LoadFailed | SaveFailed
    activePatterns: List<PatternChipUi /* id, name, isWon */>,
    picker: PatternPickerUi?,                      // options (id, name, preview, isSelected, isWon), canConfirm
    entry: String, isEntryEnabled, canUndo,
    latestCall: LatestCallUi?,                     // "B-7", markedCards (0 = "not on any card")
    recentCalls: List<String>, callCount, allCalls: List<String>?,   // allCalls non-null while that sheet is open
    message: PlayMessage?,                         // OutOfRange | AlreadyCalled(n) | Undid(n) | ChoosePatterns
                                                   //   | AllPatternsWon | AllNumbersCalled
    cards: List<PlayCardUi /* id, label, number, cells: List<PlayCellUi(text, isFree, isMarked)> */>,
    incompleteCards: Int,                          // AC-19
    bingo: BingoUi?,                               // wins: List<WinUi(cardLabel, cardNumber, patternName, cells, winningCells)>
)
PlayEvent: Digit(d) · Backspace · ConfirmCall · Undo · OpenPicker · TogglePattern(id) · ConfirmPicker ·
           DismissPicker · ShowAllCalls · HideAllCalls · DismissBingo · DismissMessage
```

- **One writer at a time.** `PlayViewModel` handles events one at a time behind a `Mutex`, so a fast double confirm can't record a Call twice. The primary key on `(gameId, number)` is the backstop.
- **Reconcile runs** when Play opens and whenever the snapshot or the catalog changes. Any wins it adds are announced in the Bingo! dialog (AC-29, AC-31), and any it removes disappear silently (AC-32). Recording a Call computes its wins inside `onCall`, so the same transaction stores them (no partial Call).
- **The Bingo! dialog blocks entry.** While `bingo != null`, `Digit`, `ConfirmCall` and `Undo` are ignored, so a fast typist can't dismiss it or call through it. Only `DismissBingo` closes it (UX notes, AC-27).
- **First open (AC-4):** no active Patterns → `picker` opens, and `isEntryEnabled` stays false. If the user dismisses the picker without choosing, Play shows `ChoosePatterns` and a way to reopen the picker.
- **"Card N"** is the Card's position among *all* the Game's Cards, Drafts included, so it matches Game detail (AC-26).
- **Strings:** the shared state carries data (numbers, ids, `PatternName`), and each platform formats it with its own strings, as in 002.
- **As built (3b):** the interface fills gaps in the sketch, with no change in behavior. The reasons are in the exec plan's decision log.
  - `PlayDao` gained `observePlayChanges` + `loadPlay`. `DefaultPlayRepository.observeSnapshot` re-reads the whole snapshot in one transaction on each change, so a Call is never seen without its wins.
  - `PlayViewModel` reads a fresh snapshot inside its lock before every write and reconcile.
  - The win-belongs-to-the-Game check is in the use cases, which hold the snapshot, not in the repository.
  - `PlayDao`'s single-row helpers are `protected`, not `internal`, so wiring tests in other modules can subclass it.
  - `PlayUiState` replaces `PlayError` and the extra messages with flags (`loadFailed`, `saveFailed`, `needsPatterns`, `allPatternsWon`, `allNumbersCalled`); `PlayMessage` keeps the transient ones (`OutOfRange`, `AlreadyCalled`, `Undid`).
  - `PlayEntryUiState` is `Loading | Disabled | Enabled(callCount) | Error`; `Enabled(0)` is "Play".
  - Calls are `CallUi(number, letter)` rather than Strings. `PlayCellUi(number, isFree, isMarked, column, row)` carries the column and row for accessibility. `WinUi(card, patternName, winningCells)` holds the whole `PlayCardUi`.
  - The keypad keeps taking digits while a Call saves; only a second confirm waits. Undo waits for a Call or an Undo in progress.
  - AC-33 has no test of its own: `PlayEvent` has no leave event, so there is nothing to prompt.

## Data
```kotlin
@Entity(tableName = "calls", primaryKeys = ["gameId", "number"],
        foreignKeys = [ForeignKey(GameEntity::class, ["id"], ["gameId"], onDelete = CASCADE)],
        indices = [Index(value = ["gameId", "seq"], unique = true)])
data class CallEntity(val gameId: String, val number: Int, val seq: Int)      // seq: 1, 2, 3… in call order

@Entity(tableName = "active_patterns", primaryKeys = ["gameId", "patternId"],
        foreignKeys = [ForeignKey(GameEntity::class, ["id"], ["gameId"], onDelete = CASCADE)])
data class ActivePatternEntity(val gameId: String, val patternId: String)

@Entity(tableName = "wins", primaryKeys = ["cardId", "patternId"],
        foreignKeys = [
            ForeignKey(CardEntity::class, ["id"], ["cardId"], onDelete = CASCADE),                       // AC-32
            ForeignKey(CallEntity::class, ["gameId", "number"], ["gameId", "callNumber"], onDelete = CASCADE), // AC-22
        ],
        indices = [Index("gameId", "callNumber")])
data class WinEntity(val gameId: String, val cardId: String, val patternId: String, val callNumber: Int)

@Dao interface PlayDao {
    fun observeCalls(gameId: String): Flow<List<CallEntity>>             // ORDER BY seq
    fun observeActivePatternIds(gameId: String): Flow<List<String>>
    fun observeWins(gameId: String): Flow<List<WinEntity>>
    fun observeCallCount(gameId: String): Flow<Int>
    @Transaction suspend fun recordCall(gameId: String, number: Int, wins: List<WinEntity>)   // seq = MAX + 1
    @Transaction suspend fun undoLastCall(gameId: String): Int?          // deletes the highest seq; wins cascade
    @Transaction suspend fun setActivePatterns(gameId: String, ids: List<String>, newWins: List<WinEntity>)
    @Transaction suspend fun applyWinChanges(add: List<WinEntity>, remove: List<WinEntity>)
}
```
- **Migration 2 → 3:** a Room `@AutoMigration` that only creates `calls`, `active_patterns` and `wins`. `games` and `cards` rows are untouched. `MigrationTest` gains `2 to 3 keeps games and cards and adds play tables`, written the same way as the 1 → 2 test (a real v2 file with frozen SQL, opened by Room).
- **`patternId` has no foreign key:** built-in Patterns are code, not rows. The ids are stable strings. A stored id with no matching Pattern (e.g. a custom one deleted in 005) is ignored when read.
- **The Card mapping moves to `core/database`** (`CardEntity.toCard()`, `BingoCard.toEntity()`, the Cells encoding), so `feature/play` reads Cards without depending on `feature/cards`. `core/database` gains `api(project(":core:model"))`, which the [rules](../../standards/architecture-rules.md) allow. It is `api` because the public mapping functions expose `BingoCard`. The tests move with it, unchanged.
- **`DefaultPlayRepository`** combines `CardDao.observeByGame` with the three play flows into one `PlaySnapshot`, and maps storage exceptions to `AppError.Storage` without logging (tech debt #7, as in 002).

## UI
- **Both platforms:**
  - **Play layout:** a top bar with the nickname and a Patterns button. Below it:
    - a row of active Pattern chips, each marked won or open;
    - the latest Call, large ("B-7"), with "marked on 3 cards" or "not on any card";
    - the recent Calls, the call count, and an "All calls" button;
    - the compact Cards, which scroll;
    - pinned at the bottom: the entry field and the call keypad (digits, ⌫, Call) with Undo.
  - **Marks:** a marked Cell gets a filled dauber circle behind its number, not just a color. FREE reads "FREE".
  - **Sheets and dialogs:** the Pattern picker is a sheet with multi-select rows (name and 5×5 preview). The Bingo! dialog is modal: large "BINGO!", one block per win with the Card name, the Pattern and the Card's grid with the winning Cells outlined, and a "Keep playing" button. All calls is a sheet.
- **Android (`sharedUI/ui/play`):**
  - **Screens:** `PlayScreen.kt` (Route + stateless Screen), `PatternPickerSheet.kt`, `BingoDialog.kt`, `CallKeypad.kt`, `PlayCardGrid.kt`.
  - **Navigation:** a new route `Play(gameId)`. Back pops it with no prompt (AC-33).
  - **Game detail:** `GameDetailScreen` gets a Play/Resume button from `PlayEntryViewModel`, disabled with a reason when no Card is complete (AC-1 to AC-3).
  - **Previews:** first open with the picker, playing, Bingo!, every message, and all Patterns won.
- **iOS (`iosApp/iosApp/Features/Play`):**
  - **Views:** `PlayView`/`PlayModel`, `PatternPickerView`, `BingoView`, `CallKeypadView`, `PlayCardGridView`.
  - **Navigation:** pushed on the `NavigationStack` as `.play(gameId)`. The Bingo! view is a `fullScreenCover` with `interactiveDismissDisabled`.
  - **Wiring:** `PlayViewModelStore` (sharedLogic iosMain) provides `playEntry(gameId:)` and `play(gameId:)`.
- **Accessibility:** each Cell reads "B, row 2, 7, marked". The Bingo! dialog is announced (a live region on Android, an `AccessibilityNotification.Announcement` on iOS). Keys are at least 48dp.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | `PlayEntryViewModelTest.\`disabled with no cards or only drafts\``, `` `enabled with one complete card` `` |
| AC-3 | `PlayEntryViewModelTest.\`resume shows the call count\`` |
| AC-4 | `PlayViewModelTest.\`first open shows the picker and no entry\``, `` `dismissing the picker without a pattern asks to choose` `` |
| AC-5 | `BuiltInPatternTest.\`single line has 12 shapes\``, `` `four corners` ``, `` `x has 9 cells` ``, `` `blackout has 25` ``; `PlayViewModelTest.\`picker needs at least one pattern\`` |
| AC-6, AC-7 | `PlayViewModelTest.\`picker shows the current selection and won patterns\``, `` `chips show won or open` `` |
| AC-8 | `PlayRulesTest.\`no win for an inactive pattern\``; `PlayViewModelTest.\`re-adding a pattern makes it active\`` |
| AC-9 | `PlayRulesTest.\`deactivating a won pattern keeps its wins\`` |
| AC-10, AC-11 | `CallEntryTest.\`accepts at most two digits\`` (non-digits can't be sent: the keypad has digits only) |
| AC-12 | `CallEntryTest.\`07 is 7\``; `PlayViewModelTest.\`confirm records the call and clears the entry\`` |
| AC-13 | `PlayRulesTest.\`0 and 76 to 99 are out of range\``; `PlayViewModelTest.\`out of range keeps the digits\`` |
| AC-14 | `PlayRulesTest.\`a repeated number is already called\``; `PlayViewModelTest.\`already called clears the entry and records nothing\`` |
| AC-15 | `PlayRulesTest.\`after 75 calls\``; `PlayViewModelTest.\`entry is disabled when all are called and undo works\`` |
| AC-16 | `WinRulesTest.\`a called number is marked\``; `PlayViewModelTest.\`a call marks every card holding it\`` |
| AC-17 | `CallsTest.\`letter follows the range\`` (1, 15, 16, 30, 31, 45, 46, 60, 61, 75); `PlayRulesTest.\`counts marked cards, zero when on none\`` |
| AC-18 | `WinRulesTest.\`standard free center is marked\``, `` `lucky free cells are never marked` `` |
| AC-19 | `PlayViewModelTest.\`drafts are not shown and are counted\``; `PlayRulesTest.\`a draft never wins\`` |
| AC-20 | `PlayRulesTest.\`36 cards\`` (a correctness check: every card marked); manual: 36 Cards on API 26 and an iPhone SE |
| AC-21 | `PlayViewModelTest.\`recent calls newest first with the count\``, `` `all calls in order` `` |
| AC-22 | `PlayDaoTest.\`undo deletes the last call and its wins\``; `PlayViewModelTest.\`undo unmarks, removes the win and reopens the pattern\``, `` `undo needs no confirmation and says what it undid` `` |
| AC-23 | `PlayViewModelTest.\`undo repeats back to no calls\``, `` `undo is disabled with no calls` `` |
| AC-24 | `PlayRulesTest.\`completing an active pattern wins it with that call\`` |
| AC-25 | `WinRulesTest.\`standard line through the center\``, `` `lucky shape needs every cell a called number` ``, `` `lucky shape with a free cell never completes` ``, `` `any one shape of single line` `` |
| AC-26 | `PlayRulesTest.\`one call several cards and patterns\``; `PlayViewModelTest.\`bingo lists every win with card name and winning cells\``, `` `card number counts drafts` `` |
| AC-27 | `PlayViewModelTest.\`keep playing closes and keeps the wins\``, `` `keypad is ignored while bingo is shown` `` |
| AC-28 | `PlayRulesTest.\`a won pattern is not announced again\``; `PlayViewModelTest.\`all patterns won says so and still takes calls\`` |
| AC-29 | `PlayRulesTest.\`activating a pattern a card already completes wins with the latest call\``; `PlayViewModelTest.\`confirming the picker announces it\`` |
| AC-30 | `PlayRulesTest.\`marks follow the card's current cells\`` |
| AC-31 | `PlayRulesTest.\`an edited card that now completes wins on reconcile\``; `PlayViewModelTest.\`opening play announces it\`` |
| AC-32 | `PlayDaoTest.\`deleting a card deletes its wins\``; `PlayRulesTest.\`an edited card that no longer completes loses its win\`` |
| AC-33 | `PlayViewModelTest.\`leaving needs no prompt\`` (no leave event exists); manual: back on both platforms |
| AC-34 | `PlayDaoTest.\`play survives closing and reopening the database file\``; `PlayViewModelTest.\`reopening restores state without the picker\``; `MigrationTest.\`2 to 3 …\`` |
| AC-35 | Structural: no network dependency in `feature/play` (code review); manual airplane-mode run |
| Edge: save failure | `PlayViewModelTest.\`a failed call, undo or pattern change shows the error and keeps the previous state\`` |
| Edge: undo after a false bingo | `PlayViewModelTest.\`undoing the winning call removes the win\`` |

- **Where tests run:** every domain, ViewModel and DAO test is in `commonTest`, so it runs on the Android host and the iOS simulator. Domain tests are written first.
- **Koin:** `PlayModuleTest`, and `AppModulesTest` extended to resolve the play ViewModels.
- **UI-only ACs** are checked by hand on the emulator and simulator (API 35, API 26, and an iPhone SE for a small screen).

## Decisions (need approval)
1. **New module `feature/play`.** Game detail composes its Play entry point in the app layer.
2. **Patterns and win rules in `core/model`**, as data and pure functions, because specs 004 and 005 need them too.
3. **Marks are derived, wins are stored.** Wins have cascading foreign keys to their Call and their Card.
4. **The database goes to version 3** through an auto-migration that adds `calls`, `active_patterns` and `wins` (stop-and-ask: migration).
5. **The Card ↔ entity mapping moves from `feature/cards` to `core/database`** (stop-and-ask: editing another feature). The alternative is a second copy of the Cells encoding in `feature/play`, which could drift from the first.
6. **An in-app call keypad** (digits, ⌫, Call), as in 002. The iOS number pad has no confirm key, and the keypad must stay pinned while the Cards scroll.
7. **The Pattern picker is a sheet inside Play**, driven by `PlayViewModel`, not a separate route. `docs/references/ui/screen-flow.md` is updated to match in 3c.
8. **Pay tech debt #8** in 3b: `MainDispatcherTest` moves to `core/testing`, because `feature/play` would be the third copy.
9. **Three PRs:** 3a model and storage, 3b play logic and ViewModels, 3c screens.

## Risks & open questions
- **Re-announce after undo:** a win from activating a Pattern (AC-29) takes the latest Call. If that Call is undone, the win goes with it (AC-22), and reconcile may announce the same Card again with the Call before. That is rare, and correct under the spec's rules.
- **Two Play screens for one Game at once:** the lock is per ViewModel. Navigation only ever shows one Play screen, and the iOS store keys it by Game. If both ever ran, a duplicate win would fail its write and show a save error; nothing wrong would be stored. Accepted.
- **A dialog lost to process death:** wins are stored, but an open Bingo! dialog is not. After a relaunch the Pattern shows as "Won", and the dialog does not reappear.
- **Room composite foreign key** from `wins` to `calls (gameId, number)`: the primary key of `calls` is exactly those columns, which SQLite requires. `PlayDaoTest` checks the cascade on both platforms in 3a.
- **Screen height:** the Play screen holds the header, latest Call, a Cards area and the pinned keypad. On API 26 and an iPhone SE the Cards area may show about one Card at a time. It scrolls, and the keypad stays put. Checked by hand.

## New dependencies / ADRs
- **No new library.**
- **DB migration 2 → 3** (auto-migration adding `calls`, `active_patterns`, `wins`): **needs approval.**
- **Editing `feature/cards`** to move the Card mapping (decision 5): **needs approval.**
- No ADR is needed: `feature/play`, `WinPattern` as data and Room follow ARCHITECTURE Target and ADR-0002/0004. Decisions 3 and 5 are recorded here and in the exec plan.
