# Plan 010: Play board and Card carousel

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
The shared `PlayViewModel` gains one event, `TapNumber(number)`. Inside the existing write `Mutex`, it reads a fresh snapshot and lets a pure rule decide: a number not called is recorded exactly as a typed Call is today, and a called number is removed. Removing a Call reuses `PlayRules.reconcile`, the same rule that already fixes wins after a Card edit (spec 003 AC-31, AC-32). It works out which wins no longer hold and which reopened Patterns another Card now completes. The Call and those win changes are then stored in one transaction, and added wins open the Bingo! dialog (AC-6, AC-7). The UI state gains a ready-to-draw `board` (five letter groups, each number with its called state), so Compose and SwiftUI only lay it out. Both screens swap the keypad and Undo for the scrolling board, a strip, and a fixed-height horizontal Cards row of fixed-size Cards.

Three PRs, each one leaving the app working:
- **10a, shared logic:** adds the board state, `TapNumber`, and removing any Call. This is additive: the keypad and Undo still work, so the app is unchanged on screen.
- **10b, the new Play screen in portrait on both platforms:** the board, the strip and the Cards row. It also removes the keypad, Undo and their logic (spec AC-11).
- **10c, landscape on both platforms (AC-19),** then close-out.

## Modules touched
| Module | Change | PR |
|---|---|---|
| `core/database` | `PlayDao.removeCall(gameId, number, add, remove)`, one transaction: delete the Call (its own wins cascade), then apply the win changes. `undoLastCall` is removed in 10b. **No schema change, no migration.** `seq` keeps a gap after a middle removal; Calls are still read `ORDER BY seq`, and a new Call takes `MAX(seq) + 1`. | 10a, 10b |
| `core/database-testing` | `FakePlayDao.removeCall` | 10a |
| `feature/play` | `PlayRules.onTap` and `PlayRules.onRemove`; `TapOutcome`; `TapNumberUseCase`; `PlayRepository.removeCall`; `PlayEvent.TapNumber`; `PlayUiState.board`, `isBoardEnabled`; `PlayMessage.Removed`. 10b removes `Digit`, `Backspace`, `ConfirmCall`, `Undo`, `entry`, `isEntryEnabled`, `canUndo`, `recentCalls`, `CallEntry`, `UndoCallUseCase`, and the `OutOfRange`, `AlreadyCalled` and `Undid` messages. | 10a, 10b |
| `sharedUI` | `ui/play/CallBoard.kt` (new); `PlayScreen` rebuilt; `CallKeypad.kt` deleted; `BingleSizes.playCardWidth`; strings | 10b, 10c |
| `iosApp` | `Features/Play/CallBoardView.swift` (new); `PlayView` rebuilt; `CallKeypadView.swift` deleted; strings | 10b, 10c |

## Domain model & interfaces
```kotlin
// feature/play/domain
internal sealed interface TapOutcome {
    data class Call(val outcome: CallOutcome) : TapOutcome           // not called: as a typed Call today (AC-4)
    data class Removed(val number: Int, val changes: WinChanges) : TapOutcome  // called: AC-5 to AC-7
}

internal object PlayRules {
    fun onTap(snapshot: PlaySnapshot, patterns: List<WinPattern>, number: Int): TapOutcome
    /** The snapshot without [number] and the wins it won, then reconcile: wins that no longer hold, and wins of reopened Patterns. */
    fun onRemove(snapshot: PlaySnapshot, patterns: List<WinPattern>, number: Int): WinChanges
}

internal interface PlayRepository {
    /** Deletes the Call [number] and applies [changes], in one transaction; a failure stores nothing. Success(false): not a Call. */
    suspend fun removeCall(gameId: GameId, number: Int, changes: WinChanges): AppResult<Boolean>
}

internal class TapNumberUseCase(repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId, data: PlayData, number: Int): TapNumberResult  // Called(outcome) | Removed(number, newWins) | Failed
}

// feature/play/presentation
sealed interface PlayEvent { data class TapNumber(val number: Int) : PlayEvent /* … */ }

data class BoardGroupUi(val letter: String, val numbers: List<BoardNumberUi>)   // 15 numbers, in order
data class BoardNumberUi(val number: Int, val isCalled: Boolean)

data class PlayUiState(
    // …
    val board: List<BoardGroupUi> = emptyList(),   // B I N G O, always 75 numbers once loaded
    val isBoardEnabled: Boolean = false,           // false: no active Pattern (AC-8), picker or Bingo! open (AC-10), finishing, finished
)

sealed interface PlayMessage { data class Removed(val call: CallUi) : PlayMessage /* "B-7 removed" (AC-5) */ }
```

**Taps in a row:** each tap launches a coroutine that waits on the write `Mutex`, which is fair (first in, first out). Two fast taps on two numbers are both recorded, in order. Two fast taps on one number call it, then remove it, because each tap decides on the snapshot it reads inside the lock (spec edge cases). No tap is dropped while another saves, unlike today's single confirm.

> **Updated during 10a** (code review, then the client): a kept win must still hold at its own winning Call; one that doesn't is removed. When its Pattern is then open, `reconcile` gives it to every Card that completes it, the same Card by another shape included, with the latest remaining Call, and it is announced (spec AC-7). `TapNumberResult.Unchanged` covers a `removeCall` that found no Call.

**Wins after a removal (AC-6, AC-7):** `onRemove` builds the snapshot without the Call, drops the wins whose winning Call it was, and runs `reconcile`. That removes wins whose Card no longer completes the Pattern, and adds wins, with the latest remaining Call, for active Patterns that are open again and that a Card completes. `TapNumberUseCase` stores them through `removeCall`, and the ViewModel adds the new wins to `bingo`, so Bingo! opens at once, as after a Pattern change. With no Call left, `reconcile` adds nothing.

## Data
- `PlayDao.removeCall(gameId: String, number: Int, add: List<WinEntity>, remove: List<WinEntity>): Boolean`, `@Transaction`:
  - `requireActive`;
  - delete the `calls` row, which cascade-deletes the wins whose `callNumber` it is;
  - `deleteWins(remove)`, then `insertWins(add)`;
  - false when it wasn't a Call.
- No entity, no index, no migration. A test pins that the gap in `seq` is harmless: remove a middle Call, add a new one, and the order is still right.

## UI
- **Android (`sharedUI/ui/play`):**
  - **`CallBoard`:** a `LazyColumn` of five letter boxes. Each box has its letter and 3 rows of 5 number buttons, each at least `BingleSizes.minTouchTarget`. A called number is filled and bold. Semantics: Role.Button, a content description like "B 7, called", and an `onClickLabel` of "call" or "remove call".
  - **`PlayScreen`:**
    - the top bar;
    - the Pattern chips on one line, scrolling sideways when there are many;
    - the board, which takes the remaining height and scrolls;
    - the strip: latest Call, "marked N cards", count, All calls;
    - a `LazyRow` of `PlayCardGrid`s at `BingleSizes.playCardWidth`, about 96dp, which fits 4 across a 440-wide screen.
    - the "incomplete cards" notice stays.
  - `CallKeypad.kt` and the keypad, Undo and out-of-range strings are deleted in 10b.
  - **10c:** `BoxWithConstraints`. When it is wider than tall, the board goes on the left, and the strip and Cards row on the right.
- **iOS (`iosApp/Features/Play`):**
  - **`CallBoardView`:** a `ScrollView` with a `LazyVStack` of the five boxes, each a `Grid` of 3×5 buttons of at least 48pt. Accessibility: the label "B 7", the value "called", and a hint for the action.
  - **`PlayView`:** the same top-to-bottom order, with a horizontal `ScrollView` + `LazyHStack` of `PlayCardGridView` at a fixed width.
  - `CallKeypadView.swift` is deleted in 10b.
  - **10c:** `ViewThatFits` or a `GeometryReader` aspect check for side by side in landscape.
- The Bingo! dialog, the Pattern picker, All calls and Finish game are unchanged.

## Test strategy
| AC | Test |
|---|---|
| AC-1 | `PlayViewModelTest.board has 75 numbers in five letter groups` |
| AC-2 | Manual: 48dp on both platforms; the board scrolls; the Cards row stays fixed |
| AC-3 | `PlayViewModelTest.board marks called numbers`; manual: not by color alone |
| AC-4 | `PlayRulesTest.tapping a number not called records it`; `PlayViewModelTest.tap calls a number at once with its wins` |
| AC-5 | `PlayRulesTest.tapping a called number removes it`; `PlayViewModelTest.tap on a called number removes it from the board, the count and every call`; `PlayViewModelTest.a removed number can be called again as the newest`; `PlayDaoTest.removeCall deletes a middle call and keeps the order` |
| AC-6 | `PlayRulesTest.a win whose shape lost an earlier call is won again by another shape with the latest call`; `PlayRulesTest.a win that no longer holds at its call is not re-won while another card holds the pattern`; `PlayDaoTest.removeCall can re-add a win with the key of one the call cascades away`; `PlayViewModelTest.a card that completes the reopened pattern by another shape shows bingo again`; `PlayRulesTest.removing a winning call removes its win`; `PlayRulesTest.removing an earlier call of the winning shape removes the win`; `PlayRulesTest.a win that still holds is kept`; `PlayDaoTest.removeCall applies win changes in one transaction` |
| AC-7 | `PlayRulesTest.a reopened pattern another card completes wins with the latest call`; `PlayRulesTest.removing the only call adds nothing`; `PlayViewModelTest.a removal that reopens a pattern shows bingo` |
| AC-8 | `PlayViewModelTest.board is disabled without an active pattern` |
| AC-9 | `PlayViewModelTest.all 75 called still removes on tap` |
| AC-10 | `PlayViewModelTest.taps are ignored while bingo is shown` |
| AC-11 | Manual (no keypad, no Undo); the 10b diff deletes them |
| AC-12 | Existing `latestCall`/`callCount`/All calls tests; manual: layout |
| AC-13 to AC-15 | Manual on both platforms: order, fixed shape, 4 Cards on an iPhone 17 Pro Max simulator, a narrower phone, swipe |
| AC-16, AC-17 | Existing `PlayViewModelTest` marked-cards and incomplete-cards tests |
| AC-18 | Existing 36-Card performance test, plus `PlayViewModelTest.removing a call with 36 cards`; manual scroll check |
| AC-19 | Manual: rotate on both platforms (10c) |
| AC-20 | `PlayDaoTest.a removed call stays removed after reopening the database file` |
| AC-21 | Covered: nothing here touches the network |
| Edge: fast taps | `PlayViewModelTest.two fast taps on two numbers record both in order`; `PlayViewModelTest.a double tap calls then removes` |
| Edge: save failure | `PlayViewModelTest.a failed removal keeps the call and shows the error`; `PlayDaoTest.removeCall stores nothing on failure` |

## Risks & open questions
- **Removing the keypad and Undo removes their tests.** Spec AC-11 removes those features, so in 10b their tests go with them:
  - `CallEntryTest`;
  - `PlayViewModelTest`'s digit, confirm, out-of-range and Undo cases;
  - `PlayDaoTest`'s `undoLastCall` cases.
  This drops a feature; no test is weakened to make a build pass. Every rule those tests guarded that still applies gets a board test first: a Call marks, it wins, the last Call is removed with its win, and a removed Call frees its number. **Please confirm when approving this plan.**
- **One tap can remove a Call by mistake.** That is the client's choice (spec Q2). The "B-7 removed" message makes it visible.
- **A tap can show Bingo! again.** Re-calling a removed winning number announces the win again. That is correct, since the Card is complete again.
- **Card width is fixed at about 96dp (cell about 17dp).** Numbers are about 10sp, readable per the client's reference. With large text they may clip; the Cards keep their size and the text scales down to fit.
- **Small phones:** the board, the strip and one Card row must fit. On a short screen the board keeps at least about two rows of numbers visible and scrolls.

## New dependencies / ADRs
None. Everything is in Compose Foundation (`LazyColumn`, `LazyRow`, `BoxWithConstraints`) and SwiftUI. There's no ADR, because the 48dp rule is kept (spec Q3).
