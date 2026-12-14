# Spec 004: Game history

- **Status:** Done
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Home, AC-1 to AC-5), [spec 002](../002-cards-manual/spec.md) (card list, "Card N", Drafts), [spec 003](../003-play/spec.md) (Play, Calls, Undo, wins, AC-21 to AC-34), [screen flow](../../references/ui/screen-flow.md) (Finish game, History, Finished game), [bingo rules](../../references/bingo-rules-us-75.md) (calls, win patterns), [glossary: Game, Card, Call, Pattern, Bingo, Draft](../../GLOSSARY.md), [tech debt #6](../../exec-plans/tech-debt-tracker.md) (no Game delete), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 10

## Problem
After spec 003, a Game never ends. When the caller closes the night, the Game stays on Home next to tonight's and next week's Games, and with every visit to the hall Home fills up with Games that are over. A player who leaves the hall can still change them by accident: one stray Call or Undo, or an edited Card, rewrites what happened. The player also wants to look back: which Card won, with which Pattern, on which Call, and what numbers came out. The player needs to finish a Game once it is over, so that it leaves Home and is kept, unchanged, in a History they can browse on the device, offline and with no account.

## Goals
- Finish a Game from Play, with a confirmation, so it leaves Home and moves to History.
- Keep a finished Game exactly as it was when finished: its Cards, its Calls in order, its active Patterns, and its wins.
- List finished Games in History, newest first, on the device, with no account.
- Show a finished Game in a read-only view: its Cards with their marks, its Calls in the order called, and its wins (Card, Pattern, winning Call).
- Show the History entry point on Home.

## Non-goals (out of scope)
- Reopening a finished Game, or any change to it (Calls, Undo, Patterns, Cards). See Q2.
- Deleting a Game, active or finished. It stays tech debt #6 (see Q7).
- Searching, filtering, or grouping History; statistics across Games (most called numbers, win rate).
- Sharing or exporting a finished Game.
- Sync of History across devices: spec 007 and later.
- Finishing a Game automatically (for example, when every Pattern is won, or after a set time).
- Settings and custom Patterns: spec 005. The Settings entry point on Home stays hidden until 005 ships.

## User stories
1. As a player whose night at the hall is over, I want to finish the Game, so that Home only shows Games I am still playing.
2. As a player, I want a finished Game to be locked, so that a stray tap later cannot change what happened.
3. As a player, I want to browse my past Games, newest first, so that I can find last Friday's Game.
4. As a player, I want to see which Card won, with which Pattern, on which Call, and every number called in order, so that I can check a claim or remember the night.
5. As a player with no signal and no account, I want History to work offline.

## Acceptance criteria
**Finishing a Game**
- **AC-1:** Given a Game has at least one Call, when Play is shown, then it offers a "Finish game" action. It is not on the number keypad and is not next to Undo or the Call button, so it cannot be tapped by mistake between Calls.
- **AC-2:** Given a Game has no Calls, when Play is shown, then "Finish game" is not offered (see Q3).
- **AC-3:** Given the user taps "Finish game", then they are asked to confirm. The prompt says that a finished Game can no longer be changed, and shows the number of Calls and the number of wins (e.g. "20 calls, 2 bingos"). On cancel, nothing changes and the user stays in Play with the number entry ready.
- **AC-4:** Given the user confirms, then the Game is finished: it is stored with the moment it was finished, it no longer appears on Home, and it appears at the top of History (AC-11). The user lands on History. Going back from there shows Home, not Play or Game detail.
- **AC-5:** Given the user confirms twice quickly (double tap), then the Game is finished exactly once and History lists it once.
- **AC-6:** Given a Game is finished, then its Cards, Card labels, Card order, Calls and their order, active Patterns, and wins are kept exactly as they were at the moment it was finished. Drafts are kept too, and are shown (AC-17).
- **AC-7:** Given a Game is finished, then there is no way in the app to add a Call, Undo a Call, change its active Patterns, or add, edit, or delete its Cards. A finished Game never opens in Game detail, Play, the Pattern picker, or the Card editor.

**Home**
- **AC-8:** Given spec 004 is shipped, when Home is shown, then it shows a "History" entry point, whether or not any Game is finished. This replaces the History part of spec 001 AC-5. The Settings entry point stays hidden until spec 005.
- **AC-9:** Given every Game is finished, when Home is shown, then it shows the empty state of spec 001 AC-1, with "Create game", and the History entry point.
- **AC-10:** Given spec 004 ships while Games exist, then every existing Game stays active, whether or not it has Calls or wins, and stays on Home until the user finishes it.

**History**
- **AC-11:** Given one or more finished Games, when History is shown, then each is listed as one row with its nickname, its Game date, and its number of wins ("No bingo" when it has none). Rows are ordered by the moment the Game was finished, most recent first.
- **AC-12:** Given no Game is finished, when History is shown, then it shows an empty state that explains finished Games appear here once a Game is finished from Play.
- **AC-13:** Given History lists a finished Game, when the user taps its row, then the Finished game view opens for that Game. Going back returns to History with the same list and scroll position.

**Finished game view**
- **AC-14:** Given the Finished game view is open, then its header shows the nickname, the Game date, and the date it was finished (in the device locale), and nothing on the screen can change the Game (AC-7).
- **AC-15:** Given the finished Game has wins, then the view lists each win with the Card (its label, or "Card N" as in spec 002 AC-5), the Pattern, and the winning Call with its letter (e.g. "B-7"). Wins are ordered by their winning Call, earliest first. Given it has no wins, then the view says "No bingo in this game".
- **AC-16:** Given the finished Game has Calls, then the view shows the total number of Calls and every Call with its letter, in the order called, first Call first, each with its position (e.g. "1. B-7", "2. I-22").
- **AC-17:** Given the finished Game has Cards, then the view shows every Card in the Game, Drafts included, in the same order and with the same labels or "Card N" as in Game detail. Each Card that was played is a 5×5 grid with the Cells marked by the Game's Calls, using the same marking rules as Play (spec 003 AC-16 and AC-18). A Card that won shows which Pattern(s) it won, and for each win, the Cells of the completed shape are shown. A Draft is shown as it was saved, with an "Incomplete" tag and the words "Not played", and with no marks, because Drafts are never marked or checked for wins (spec 003); the tag and the words say so, not color alone.
- **AC-18:** Given the finished Game had active Patterns, then the view lists them, each shown as won or not won.
- **AC-19:** Given a finished Game, when the app is closed and relaunched, then History lists it in the same place, and its Finished game view shows the same Cards, Calls, Patterns, and wins.

**Offline and performance**
- **AC-20:** Given the device has no network connection and the user is not signed in, when the user finishes a Game, opens History, or opens a Finished game view, then every action in this spec works as it does online.
- **AC-21:** Given a finished Game with 36 Cards and 75 Calls, and a History with 100 finished Games, when the user opens History, scrolls it, and opens that Game, then both screens appear with no noticeable delay and scroll smoothly.

## Edge cases & errors
- **Finishing with open Patterns:** allowed. Not every Pattern has to be won (AC-18 shows which were not).
- **A Game with no Cards or only Drafts** cannot reach Play (spec 003 AC-2), so it cannot be finished. It stays on Home until Game delete exists (tech debt #6).
- **Same nickname and date:** two finished Games may share them (spec 001 AC-13). Both are listed; the finish order tells them apart.
- **Several wins on one Call** (one Card or several): each is its own entry in AC-15, all with the same winning Call.
- **A Card's "Card N" name** is fixed at the moment the Game is finished, since its Cards can no longer change.
- **A custom Pattern deleted later** (forward note for spec 005): a finished Game still shows the win, the Pattern name, and the shape as they were when the Game was finished.
- **Save failure when finishing** (for example, the device storage is full): the user sees an error, the Game stays active and unchanged, and the user stays in Play. No half-finished Game appears in History or disappears from Home.
- **Process death after confirming:** the Game is either still active with nothing changed, or finished with everything kept (AC-6). Never in between.
- **Time zone change:** the Game date does not shift (spec 001). The finished date is shown in the device's current time zone.

## UX notes
- **Play:** "Finish game" lives in a secondary place (e.g. an overflow menu or the top bar), away from the keypad, Call, and Undo ([Principle 1](../../PRINCIPLES.md)). States: hidden with no Calls, the confirmation, the save error.
- **History:** a back action to Home, the list (AC-11) or the empty state (AC-12). A loading state, if any, must not flash for a fast load. A 40-character nickname is truncated with an ellipsis.
- **Finished game view:** header; wins; the active Patterns; Calls in order; Cards. It should read like Play with the input removed, and must look clearly read-only (no keypad, no Undo, no edit affordances). *(Since [spec 008](../008-game-card-adjustments/spec.md) AC-2, "Edit game" changes the nickname and date only.)* With 75 Calls, the Calls should be compact (e.g. wrapped chips or a grid), not one row each.
- **Accessibility** ([compose standards](../../standards/compose.md)): each Call is read as its letter, number, and position (e.g. "B 7, call 1 of 20"). Each Cell is read as in spec 003. Each win is read as one item ("Card 2, Single line, winning call B 7"). Marked Cells and winning Cells do not rely on color alone. Touch targets are at least 48dp.
- UI string keys use the glossary terms "game", "finish", "history", "call", "pattern", "bingo", and "card".
- No wireframes exist yet. Add them as `docs/references/ui/history-<screen>.png`.

## Open questions
Each has a proposed answer, already reflected in the acceptance criteria. Confirm or change.
- [x] **Q1. Confirmation:** confirm before finishing, showing the Call and win counts (AC-3). *Resolved as proposed: yes.*
- [x] **Q2. Reversible?** Can a finished Game be reopened? *Resolved as proposed: no. Finishing is final (AC-3, AC-7). A mistaken finish is rare once a confirmation exists, and "reopen" brings back every question about editing a past Game.*
- [x] **Q3. Finishing with no Calls:** *Resolved as proposed: not allowed (AC-2). A Game with no Calls has nothing worth keeping in History, and History stays free of empty Games. A Game created by mistake waits for Game delete (tech debt #6).* Alternative: allow it, as a stand-in for delete.
- [x] **Q4. Where "Finish game" lives:** *Resolved as proposed: Play only, as in the screen flow (AC-1).* Alternative: also from Game detail.
- [x] **Q5. Where the user lands after finishing:** *Resolved as proposed: History, with the Game at the top; back goes to Home (AC-4), as in the screen flow.* Alternative: the Finished game view of that Game.
- [x] **Q6. History order and row content:** *Resolved as proposed: ordered by when the Game was finished, most recent first, so the Game just finished is always on top; each row shows the nickname, the Game date, and the number of wins (AC-11).* Alternative: order by Game date, like Home (spec 001 AC-3). Should rows also show the number of Cards or Calls?
- [x] **Q7. Deleting a finished Game:** *Resolved as proposed: not in 004; it goes with Game delete in tech debt #6.* Alternative: add delete to the Finished game view now.
- [x] **Q8. The finished date:** *Resolved as proposed: store the moment the Game was finished, show it in the Finished game view (AC-14), and use it to order History (AC-11). The Game date is unchanged.*
- [x] **Q9. History entry point on Home:** *Resolved as proposed: always shown once 004 ships, even with no finished Games; History then shows its empty state (AC-8, AC-12).* Alternative: show it only when at least one Game is finished.
- [x] **Q10. Order of Calls and wins in the Finished game view:** *Resolved as proposed: oldest first ("in order", as the Game was played), numbered (AC-15, AC-16). Play stays newest first (spec 003 AC-21).*
- [x] **Q11. What else the Finished game view shows:** *Resolved: the active Patterns with won or not won (AC-18), and the winning Cells on each winning Card (AC-17). Drafts are shown too, unmarked, tagged "Incomplete" and "Not played" (AC-17), so the view lists every Card of the Game.*
