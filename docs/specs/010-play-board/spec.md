# Spec 010: Play board and Card carousel

- **Status:** In progress
- **Owner:** <human>
- **Related:** [spec 003](../003-play/spec.md) (Play: Calls, marks, wins, Undo, Bingo!), [spec 004](../004-game-history/spec.md) (Finish game from Play), [spec 005](../005-pattern-editor/spec.md) (the Pattern picker), [bingo rules](../../references/bingo-rules-us-75.md), [compose standards](../../standards/compose.md) (48dp touch targets), [glossary: Call, Card, Cell, Pattern, Mark](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 5
- **Source:** client feedback on the build of specs 001–005, 2026-12-14

## Problem
At the table, the player hears a number and has to type it on a keypad, then confirm. The client finds that slower than they'd like, and they can't see at a glance which numbers have already been called. Fixing a mistyped number only works for the last Call. The Cards sit in a long vertical list under the keypad, so with several Cards the player scrolls up and down to see them. The client asked for a Play screen that looks like the caller's board in the hall: all 75 numbers, tap one to call it, tap it again to take it back, and the Cards side by side underneath.

## Goals
- Call a number with one tap on a board of all 75 numbers, which also shows every number called so far.
- Take back any Call, not only the last one, with one tap on its number.
- Show the Cards in a horizontal row below the board, small but readable, several at once.
- Keep the other rules of spec 003 as they are: what a Call marks, wins, Bingo!, the Pattern picker, Finish game.

## Non-goals (out of scope)
- Marking a Cell by tapping it on a Card. Marks still come only from Calls.
- A new color theme. The reference picture's colors are not part of this spec.
- Other bingo variants (Principle 4).
- Card import (spec 006).
- Changing Game detail, History or the Finished game view.

## User stories
1. As a player, I want to tap the number I hear on a board, so that a Call is one tap.
2. As a player, I want the board to show which numbers are called, so that I can check what I missed.
3. As a player who tapped the wrong number, even a few Calls ago, I want to tap it again to take it back, so that a slip is fixed in one tap.
4. As a player with several Cards, I want to see them side by side under the board, so that I can follow them while I call.

## Acceptance criteria
### The board
- **AC-1:** Given Play is open with at least one active Pattern, then it shows a board with all 75 numbers in five letter groups, in order: B 1–15, I 16–30, N 31–45, G 46–60, O 61–75. Each group is labeled with its letter and shows its 15 numbers in 3 rows of 5 ([reference](../../references/ui/play-board-reference.png)).
- **AC-2:** Given the board, then every number is a touch target of at least 48dp (48pt on iOS). When the board doesn't fit, it scrolls up and down; the Cards row stays in place (AC-13). There are no letter tabs.
- **AC-3:** Given the board, then a called number looks different from one not called, and not by color alone (for example, a filled background and bold text).
- **AC-4:** Given a number not yet called, when the user taps it, then it is recorded at once as the next Call, with no confirmation, exactly as a confirmed entry is in spec 003 (AC-12, AC-16, AC-17, AC-24 to AC-29). It shows as called on the board at once.
- **AC-5:** Given a number already called, when the user taps it, then that Call is removed at once, with no confirmation, wherever it is in the order of Calls:
  - it is gone from the list of every Call (spec 003 AC-21) and from the count;
  - its Cells are unmarked on every Card;
  - its number shows as not called on the board;
  - the user sees that it was removed (e.g. "B-7 removed"), so a slip is noticed.
  Tapping the number again calls it again, as the newest Call (AC-4).
- **AC-6:** Given a Call is removed (AC-5), then every win that no longer holds is removed: a win holds only while its Card still completes its Pattern with the remaining Calls up to its winning Call (spec 003 AC-24). A Pattern left with no win is open again, as with Undo in spec 003 AC-22.
- **AC-7:** Given a Call is removed and a Pattern is open again (AC-6), when a valid Card still completes that active Pattern with the remaining Calls, another Card or the same Card by another shape (e.g. it won with a row and has since completed a column), then that win is announced at once in the Bingo! dialog, with the latest remaining Call as its winning Call, as when a Card is edited after Calls (spec 003 AC-31). Given no Call is left, nothing is announced.
- **AC-8:** Given no active Pattern (spec 003 AC-4), then the board can't be used, and Play asks the user to choose a Pattern first.
- **AC-9:** Given all 75 numbers are called, then every number shows as called and Play says every number has been called (spec 003 AC-15). Any number can still be tapped to remove its Call.
- **AC-10:** Given the Bingo! dialog is open, then the board can't be tapped through it.
- **AC-11:** Given Play, then neither the keypad nor the Undo button of spec 003 is shown: the board replaces the keypad, and tapping a called number replaces Undo (AC-5). Spec 003 AC-10 to AC-14, AC-22 and AC-23 no longer apply to Play; the rules they set for marks and wins hold through AC-4 to AC-7.

### The latest Call and the Patterns
- **AC-12:** Given Play, then the active Patterns are shown on one line under the top bar with their won or open state, with a way to open the Pattern picker (spec 003 AC-6 to AC-9). Given a Game has Calls, then a strip between the board and the Cards shows the latest Call with its letter and how many Cards it marked (including "not on any card"), the total number of Calls, and a way to see every Call in order (spec 003 AC-17, AC-21). There is no Undo button (Q9).

### The Cards
- **AC-13:** Given a Game with valid Cards, then the bottom of the screen shows them in one horizontal row that stays in place while the board scrolls. They are in the same order as Game detail, each at its true 5×5 shape (never stretched), with called numbers marked as in spec 003.
- **AC-14:** Given the Cards row, then every Card has the same size on every device: small enough that at least 4 whole Cards fit across a 440pt-wide phone (such as an iPhone 17 Pro Max), and its numbers still readable. A narrower screen shows as many whole Cards as fit, at least one.
- **AC-15:** Given more Cards than fit, when the user swipes the row sideways, then it scrolls to the next Cards, and the user can see that there are more (a scroll indicator, or a part of the next Card).
- **AC-16:** Given a Call marks a Cell on a Card that is scrolled out of view, then the latest Call's "marked N cards" (AC-12) counts it, and the Cell shows marked when that Card is scrolled into view.
- **AC-17:** Given a Game holds Drafts, then they are not shown in the row, and Play still says how many incomplete Cards are not being checked (spec 003 AC-19).
- **AC-18:** Given a Game with 36 valid Cards, when the user taps a number to call it or to remove it, then the board, the marks and any Bingo! appear with no noticeable delay, and scrolling the board and the Cards stays smooth (spec 003 AC-20).

### Orientation, persistence, offline
- **AC-19:** Given the device is turned to landscape, then the board is on one side and the Cards row on the other, and nothing is lost.
- **AC-20:** Given the user leaves Play and comes back, or the app is relaunched, then the board shows the same called numbers and the list of Calls has the same Calls in the same order, with removed Calls gone (spec 003 AC-33, AC-34).
- **AC-21:** Given the device has no network connection and the user is not signed in, then everything in this spec works as it does online.

## Edge cases & errors
- **A mis-tap on a number not called:** it is called at once (AC-4). Tapping it again removes it (AC-5).
- **A mis-tap on a called number:** its Call is removed at once (AC-5). The message makes the slip visible, and one more tap calls it again, now as the newest Call. The client chose speed over a confirmation here.
- **Removing the winning Call of a win:** the Card no longer completes the Pattern, so the win is removed (AC-6). Removing an earlier Call that the winning shape used does the same. Another Card that still completes the reopened Pattern wins at once (AC-7).
- **The latest Call is scrolled out of view on the board:** the strip shows it (AC-12); to remove it, the user scrolls to its number.
- **A deleted custom Pattern:** a win of a custom Pattern deleted during the Game (spec 005) is not checked again when a Call is removed, because its shape is no longer in the Pattern library; it keeps its winning Call (tech debt).
- **Two fast taps on two numbers:** both are recorded, in the order tapped.
- **A double tap on one number:** it is called, then removed. This follows from AC-4 and AC-5.
- **Save failure** when calling or removing: the user sees an error, and the board and the Cards show the state from before the tap (spec 003). No partial Call or win is kept.
- **One Card:** the row shows that Card alone.
- **A small phone:** the board scrolls (AC-2); the Cards row keeps at least one whole Card on screen.
- **Large text (accessibility font sizes):** the board's numbers stay readable, and the board scrolls further.
- **TalkBack and VoiceOver:** each board number is a button read with its letter and state ("B 7, called" or "B 7, not called"). Its action says what a tap will do ("call" or "remove call"). The Cards row can be scrolled with accessibility actions.

## UX notes
- **Reference:** [play-board-reference.png](../../references/ui/play-board-reference.png), from the client (iPhone 17 Pro Max). It shows the letter groups as boxes of 3 rows of 5 large numbers, called numbers filled and bold, and 4 small Cards in a row at the bottom. Its colors and the round back button are not part of this spec.
- **Play, from top to bottom:** the top bar (nickname, Finish game menu); the active Patterns on one line; the board, which scrolls; the strip with the latest Call, the count and All calls; the Cards row. The client wants the screen as clean as possible.
- **Landscape:** the board, which scrolls, on one side; the strip and the Cards row on the other.
- **The Cards row:** fixed-size Cards (AC-14); in the reference a Card is about 100pt wide.
- **States:** Pattern picker first (AC-8); playing; Call removed; all Patterns won; all 75 called; incomplete Cards notice; save error; Bingo!.

## Open questions
None. Q1 to Q9 were answered by the client on 2026-12-15, and the answers are in the acceptance criteria:
- **Q1. One tap, or confirm?** One tap calls the number at once, with no confirmation (AC-4).
- **Q2. A tap on an already-called number?** It removes that Call at once, with no confirmation, wherever it is in the order, and it is gone from the list of Calls (AC-5, AC-6). This replaces spec 003 AC-14 ("already called") for the board.
- **Q3. Board layout and touch size.** Numbers keep the 48dp minimum touch target, and the board scrolls; no letter tabs (AC-1, AC-2).
- **Q4. Card size.** At least 4 Cards fit across an iPhone 17 Pro Max; smaller devices show what fits, at least one (AC-14).
- **Q5. Layout.** As proposed: the Pattern chips under the top bar; the latest Call, the count and All calls on a strip between the board and the Cards (AC-12).
- **Q6. Landscape.** As proposed: the board on one side, the Cards on the other (AC-19).
- **Q7. The keypad.** Removed from Play (AC-11).

- **Q8. A reopened Pattern that another Card completes** (answered 2026-12-15, as proposed): it is a Bingo, announced at once with the latest remaining Call as its winning Call (AC-7). The client added on 2026-12-15 that the same Card completing it by another shape is a Bingo again too: the table won, but with different numbers.
- **Q9. Undo** (answered 2026-12-15): the Undo button is removed, to keep the screen as clean as possible; tapping a called number takes its place (AC-11).
