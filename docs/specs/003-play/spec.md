# Spec 003: Play

- **Status:** Done
- **Superseded in part:** by [spec 010](../010-play-board/spec.md). The board replaces the keypad and Undo: AC-10 to AC-14, AC-22 and AC-23 no longer apply to Play (spec 010 AC-11).
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Game detail, AC-18), [spec 002](../002-cards-manual/spec.md) (card list, Drafts, forward notes for 003), [screen flow](../../references/ui/screen-flow.md) (Play, Pattern picker, Bingo!), [bingo rules](../../references/bingo-rules-us-75.md) (calls, win patterns, rounds and active patterns, custom patterns), [glossary: Call, Daub / Mark, Pattern, Bingo, Draft, Standard card, Lucky-numbers card](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 3

## Problem
A player has a Game with their Cards typed in (spec 002), and the caller has started. Today the app only stores the Cards: the player still has to scan every paper Card for each number, and with six or more Cards in a noisy hall it is easy to miss a mark or a Bingo. The player needs to type each called number once and have the app mark it on every Card in the Game, tell them right away when a Card completes one of the Patterns being played, and let them fix a mistyped Call, all offline and fast enough to keep up with the caller.

## Goals
- Start playing a Game from Game detail, and come back to it later in the same state.
- Choose one or more active Patterns for the round from the built-in ones: Single line, Four corners, X, and Blackout.
- Enter a called number in one action and have it marked on every played Card at once.
- Reject numbers outside 1–75, and warn about a number that was already called.
- Undo the last Call, and keep undoing, to fix a mistyped number.
- Detect a Bingo per [card kind](../../references/bingo-rules-us-75.md#card-kinds) and announce which Card won with which Pattern, then keep playing for the Patterns not yet won.
- Keep Calls, active Patterns, and wins on the device, offline, with no account.

## Non-goals (out of scope)
- Finishing a Game, History, and the finished-game view: spec 004. In 003 a Game stays active. *(Shipped in spec 004: "Finish game" is in Play's top-bar menu.)*
- Creating, editing, or deleting custom Patterns, and the Settings and Patterns screens: spec 005. 003 lists only the built-in Patterns. Spec 005 adds custom Patterns to the Pattern picker and its "New pattern" entry point (005 AC-27, AC-28).
- Importing Cards: spec 006.
- More than one round per Game ([rounds and active patterns](../../references/bingo-rules-us-75.md#rounds-and-active-patterns-mvp)).
- Marking Cells by hand. A Cell is marked only because its number was called. A player who wants to follow along by tapping uses the paper Card.
- "One to go" or near-win hints, call statistics, and sound or vibration settings.
- Voice input or listening to the caller.
- Other bingo variants (90-ball, 80-ball).

## User stories
1. As a player at the table, I want to type each called number once and have every Card marked, so that I never miss a number on any Card.
2. As a player, I want to choose which Patterns are being played in this round, so that the app only tells me about Bingos that count.
3. As a player, I want the app to tell me at once when one of my Cards has a Bingo, which Card it is, and which Pattern it completed, so that I can shout before the caller moves on.
4. As a player who mistyped a number, I want to undo it, so that my Cards match the paper ones again.
5. As a player who hears a number twice, I want the app to tell me it was already called, rather than count it twice.
6. As a player who closes the app mid-game, I want to come back to the same Calls, marks, and wins.
7. As a player with no signal in the hall, I want all of this to work offline.

## Acceptance criteria
**Entry point from Game detail**
- **AC-1:** Given spec 003 is shipped and a Game has at least one valid Card (not a Draft), when Game detail is shown, then it shows a "Play" entry point. This replaces the "no Play" part of spec 001 AC-18 and spec 002 AC-1.
- **AC-2:** Given a Game has no Cards, or only Drafts, when Game detail is shown, then "Play" is shown disabled, with a reason the user can see (e.g. "Add a complete card to play").
- **AC-3:** Given a Game already has at least one Call, when Game detail is shown, then the entry point reads "Resume" (or equivalent) and shows how many numbers have been called.

**Active Patterns (Pattern picker)**
- **AC-4:** Given the user opens Play for a Game with no active Patterns yet, then the Pattern picker opens first. Play cannot accept a Call until at least one Pattern is active.
- **AC-5:** Given the Pattern picker is open, then it lists the built-in Patterns Single line, Four corners, X, and Blackout, each with its name and a small 5×5 preview of its shape. The user can select any number of them, and must select at least one to confirm.
- **AC-6:** Given Play is open, when the user opens the Pattern picker from Play, then it shows the current selection, and a Pattern already won shows as "Won" (AC-24).
- **AC-7:** Given the user confirms a selection, then Play shows the active Patterns by name, and each one is shown as won or still open.
- **AC-8:** Given the user removes an active Pattern that has not been won, then no win is announced for it from then on. Re-adding it later makes it active again.
- **AC-9:** Given the user removes a Pattern that was already won, then its recorded wins are kept (AC-27) and it stays "Won".

**Entering a Call**
- **AC-10:** Given Play is open and at least one Pattern is active, then a number entry with a numeric keypad is shown, ready for input without an extra tap.
- **AC-11:** Given the number entry, then it accepts digits only, at most two. Any other character is ignored.
- **AC-12:** Given the user has typed a number, when they confirm it (the keypad's done action or a "Call" button), then it is recorded as the next Call and the entry clears, ready for the next number. A leading zero is dropped ("07" is 7).
- **AC-13:** Given the user confirms 0, or a number above 75, then nothing is recorded, nothing is marked, and the user sees that a Call must be from 1 to 75. The typed digits stay so they can be corrected.
- **AC-14:** Given the user confirms a number that is already a Call in this Game, then nothing is recorded again and nothing is marked again, and the user sees that it was already called (e.g. "B-7 was already called"). The entry clears.
- **AC-15:** Given all 75 numbers have been called, then the number entry is disabled and the user sees that every number has been called. Undo still works.

**Marking**
- **AC-16:** Given a Call is recorded, then every valid Card in the Game that holds that number has that Cell marked, and the user sees it without leaving Play.
- **AC-17:** Given a Call is recorded, then Play shows it with its letter (e.g. "B-7"; 1–15 B, 16–30 I, 31–45 N, 46–60 G, 61–75 O) and how many Cards it marked, including "not on any card" when it marked none. A Call that marks no Card is still recorded.
- **AC-18:** Given a standard Card with a FREE center, then the center is shown marked from the start of play. On a lucky-numbers Card, FREE Cells are never shown marked. *Spec [014](../014-lucky-numbers/spec.md) AC-23: on a regular Card only the FREE center counts.*
- **AC-19:** Given a Game holds Drafts, when Play is shown, then Drafts are not listed and never marked, and Play shows how many incomplete Cards are not being checked (e.g. "2 incomplete cards are not being checked").
- **AC-20:** Given a Game with 36 valid Cards, when the user enters a Call, then the marks on every Card and any Bingo appear with no noticeable delay, and scrolling the Cards stays smooth.

**Recent Calls and undo**
- **AC-21:** Given a Game has Calls, then Play shows the latest Calls, newest first, with the latest one most prominent, and the total number of Calls. The user can see every Call of the Game in the order called.
- **AC-22:** Given a Game has at least one Call, when the user taps Undo, then the last Call is removed: its Cells are unmarked on every Card, any win that this Call produced is removed (and its Pattern is open again if it has no other win), and the user sees which Call was undone (e.g. "Undid B-7"). Undo takes one tap and asks for no confirmation.
- **AC-23:** Given the user undoes a Call, when they tap Undo again, then the Call before it is undone in the same way. Undo can go back to no Calls. Given no Calls, Undo is disabled.

**Bingo**
- **AC-24:** Given an active Pattern that is not yet won, when a Call makes one or more valid Cards complete that Pattern, then that Pattern is won by each of those Cards, with that Call as the winning Call, and it shows as "Won" in Play.
- **AC-25:** Given a standard Card, then a Pattern is complete when every Cell of any one of its shapes is marked, and the FREE center counts as marked. Given a lucky-numbers Card, then a Pattern is complete only when every Cell of one of its shapes holds a number and all of those numbers are called; a shape that contains a FREE Cell can never be completed on that Card. (Rules: [win patterns](../../references/bingo-rules-us-75.md#win-patterns-mvp).) *Replaced by [spec 014](../014-lucky-numbers/spec.md) AC-21 to AC-23: a Card wins only Patterns of its own kind, and a lucky Card only the lucky Pattern of exactly its shape.*
- **AC-26:** Given a Call produces one or more wins, then a Bingo! dialog appears at once. It lists every win from that Call: the Card (its label, or "Card N" as in spec 002 AC-5), the Pattern, and the Card itself with the Cells of the completed shape shown. One Call that completes several Patterns, on one Card or several, shows them all in one dialog.
- **AC-27:** Given the Bingo! dialog, when the user dismisses it ("Keep playing"), then they return to Play with the number entry ready, and the wins stay recorded with their Card, Pattern, and winning Call.
- **AC-28:** Given a Pattern is won, then later Calls that complete the same Pattern on another Card are not announced. If every active Pattern is won, Play says so, and Calls can still be entered.
- **AC-29:** Given a Card completes a Pattern that is not active, then nothing is announced. Given the user later makes that Pattern active while it is not yet won, then the win is announced at once when the selection is confirmed (as in AC-26), with the latest Call as its winning Call.

**Cards changed during play**
- **AC-30:** Given a Game has Calls, then Cards can still be added, edited, and deleted (spec 002). Marks are always derived from the Game's Calls and each Card's current Cells, so a Card never shows a mark for a number that was not called.
- **AC-31:** Given a Card was added or edited after Calls, and it now completes an active Pattern that is not yet won, when the user returns to Play, then the win is announced at once (as in AC-26), with the latest Call as its winning Call.
- **AC-32:** Given a Card that has wins is deleted, then its wins are removed, and a Pattern with no other win is open again. Given a Card that has wins is edited so that it no longer completes that Pattern, then that win is removed in the same way.

**Leaving and resuming**
- **AC-33:** Given the user leaves Play (back button, back gesture, or close), then they return to Game detail, and nothing is lost: no prompt is shown.
- **AC-34:** Given a Game has Calls, active Patterns, and wins, when the app is closed and relaunched and the user opens Play for that Game again, then the same Calls in the same order, the same marks on every Card, the same active Patterns, and the same wins are shown. The Pattern picker does not open first.

**Offline**
- **AC-35:** Given the device has no network connection and the user is not signed in, when the user plays a Game, then every action in this spec works as it does online.

## Edge cases & errors
- **Cards changed during play** (forward note from spec 002): allowed, see AC-30 to AC-32.
- **A Card with the same number in two Cells** cannot be valid (spec 002 AC-22), so one Call marks at most one Cell per Card.
- **A Call between 1 and 75 not on any Card** is common and normal. It is recorded and counts for "already called" (AC-14 and AC-17).
- **Several Cards win the same Pattern on one Call:** all are listed in one dialog (AC-26), and the Pattern is won by each of them.
- **Undo after a Bingo:** undoing the winning Call removes that win (AC-22), so a mistyped number that caused a false Bingo is fully reversed.
- **Save failure** (for example, the device storage is full) when recording a Call, undoing, or changing the active Patterns: the user sees an error, and Play shows the state from before the action. No partial Call or win is kept.
- **Process death in Play:** every recorded Call, Pattern change, and win is already stored (AC-34). Only digits typed but not confirmed may be lost.
- **Lucky-numbers Cards and Blackout:** a lucky-numbers Card can never win Blackout, Single line, Four corners, or X if its shape contains a FREE Cell (AC-25). This is expected, not an error.

## UX notes
- **Play:**
  - A header with the Game nickname, the active Patterns with won/open state, and a way to open the Pattern picker.
  - The latest Call large (e.g. "B-7"), the few before it, the total count, and a way to see every Call in order (AC-21).
  - The number entry and keypad stay on screen while the Cards scroll, so the user never scrolls to reach them.
  - The Cards of the Game as compact 5×5 grids, with their label or "Card N", in the same order as in Game detail. Marked Cells must differ from unmarked ones without relying on color alone (e.g. a filled dauber dot).
  - States: Pattern picker first (AC-4), playing, "Not on any card", out-of-range and already-called messages, all Patterns won, all 75 called, incomplete-Cards notice, save error.
- **Pattern picker:** the built-in Patterns with a name and a small shape preview, multi-select, at least one required, and a "Won" mark on won Patterns. "New pattern" came with spec 005 (AC-28).
- **Bingo! dialog:** must be impossible to miss in a noisy hall: large text, the Card's name, the Pattern, and the Card with the winning Cells shown. It must not take input from the number keypad by accident, so a fast typist does not dismiss it by mistake.
- **Speed at the table** ([Principle 1](../../PRINCIPLES.md)): a Call is the digits plus one confirm. No other tap is needed between Calls.
- **Accessibility** ([compose standards](../../standards/compose.md)): each Cell is read with its column, row, number or FREE, and "marked" or "not marked". The Bingo! dialog is announced. Touch targets are at least 48dp.
- UI string keys use the glossary terms "call", "mark", "pattern", "bingo", and "card".
- No wireframes exist yet. Add them as `docs/references/ui/play-<screen>.png`.

## Open questions
None. Q1–Q6 were resolved on 2026-12-13 with the proposed answers, and are reflected in the acceptance criteria:
- **Q1. Confirming a Call:** always one confirm tap after the digits (AC-12). No auto-call.
- **Q2. Default Patterns:** nothing is preselected the first time; the user picks (AC-4, AC-5).
- **Q3. A won Pattern:** later completions of it are not announced (AC-28).
- **Q4. Activating a Pattern that a Card already completes:** the win is announced at once (AC-29).
- **Q5. Changing Cards after the first Call:** allowed; marks are derived from the Calls (AC-30 to AC-32).
- **Q6. Every Call in order:** a simple list, newest first, reached from Play (AC-21).
