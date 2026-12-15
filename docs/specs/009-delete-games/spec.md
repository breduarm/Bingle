# Spec 009: Delete Games

- **Status:** In progress
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Home, Game detail), [spec 002](../002-cards-manual/spec.md) (Card delete AC-42), [spec 003](../003-play/spec.md) (Play, Calls, wins), [spec 004](../004-game-history/spec.md) (History, the Finished game view, Q3 and Q7), [spec 005](../005-pattern-editor/spec.md) (Settings, custom Patterns, Pattern delete AC-24), [spec 008](../008-game-card-adjustments/spec.md) (Edit game, Create game at launch AC-7), spec 006 (import, not written yet; it may store card images), [tech debt #6](../../exec-plans/tech-debt-tracker.md) (no Game delete), [screen flow](../../references/ui/screen-flow.md), [glossary: Game, Card, Call, Pattern, Draft](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 2
- **Source:** client feedback on the build of specs 001–005, 2026-12-14

## Problem
A player can't get rid of a Game. A Game created by mistake, a test Game, or an old one they no longer care about stays on Home or in History forever. A Game with no Cards can't be played or finished, so it can never even leave Home (spec 004, tech debt #6). The client also wants a way to wipe the app clean, for example before handing the phone to someone else or after trying the app out.

## Goals
- Delete any single Game, active or finished, including one that is in Play (has Calls, wins, or active Patterns).
- Delete a Game straight from the Home and History lists, by swiping its row.
- Delete every Game at once ("Delete all games"), behind a clear warning.

## Non-goals (out of scope)
- Undo of a delete, as for Cards (spec 002) and Patterns (spec 005).
- Deleting several chosen Games at once (multi-select).
- Deleting custom Patterns. "Delete all games" never deletes a Pattern; Patterns keep their own delete (spec 005 AC-24).
- A delete action on the Play screen.
- Deleting an account or anything stored off the device (spec 007).
- Archiving or hiding a Game without deleting it.

## User stories
1. As a player, I want to delete a Game I created by mistake, even an empty one, so that Home only shows Games I'm actually playing.
2. As a player, I want to delete a Game I've already started calling, so that a false start doesn't clutter Home or History.
3. As a player, I want to delete an old finished Game straight from History, so that History stays short.
4. As a player, I want to delete all my Games in one step, with a warning first, so that I can start fresh.

## Acceptance criteria
**Where "Delete game" is offered**
- **AC-1:** Given Game detail is open for an active Game, then its menu offers "Delete game". This holds whether or not the Game has Cards, Drafts, Calls, wins, or active Patterns.
- **AC-2:** Given the Finished game view is open, then its menu offers "Delete game" too.
- **AC-3:** Given Home or History lists a Game, when the user swipes its row toward the start (right to left in a left-to-right layout), then a "Delete" button is revealed at the row's end. The swipe alone never deletes, however far or fast it goes.
- **AC-4:** Given a row's "Delete" button is revealed, when the user swipes the row back, taps the row's content, scrolls the list, or swipes another row, then the button is hidden again and nothing is deleted. At most one row shows its button at a time. Tapping the row's content does not open the Game while the button is showing.

**Confirm and delete one Game**
- **AC-5:** Given the user taps "Delete game" (AC-1, AC-2) for a Game that has any Card, Draft or Call, or is finished, then they are asked to confirm. The prompt names the Game (nickname and date) and says that its Cards, Calls and wins will be deleted and that this can't be undone. When the Game has any Card, Draft or Call, the prompt says how many Cards (Drafts included) and how many Calls (e.g. "4 cards and 23 calls will be deleted").
- **AC-5a:** Given the user taps "Delete game" for an empty Game (active, with no Card, Draft or Call), then it is deleted at once, with no prompt, as in AC-7.
- **AC-5b:** Given the user taps a row's "Delete" button (AC-3), then the Game is deleted at once, with no prompt, whatever it holds (Cards, Calls, wins, or finished), as in AC-7 and AC-8. Revealing the button is the confirmation.
- **AC-6:** Given the delete prompt is open, when the user cancels (Cancel, back, a tap outside, or a swipe down), then nothing changes and they stay where they were.
- **AC-7:** Given the user confirms deleting an active Game, then the Game, all its Cards and Drafts, its Calls, its active Patterns, and its wins are deleted together. From Game detail, the user lands on Home; from Home, they stay on Home. Home no longer lists the Game.
- **AC-8:** Given the user confirms deleting a finished Game, then the Game and everything it kept (Cards, Calls, wins, and the Patterns as they were when it was finished) are deleted together. From the Finished game view, the user lands on History; from History, they stay on History. History no longer lists the Game.
- **AC-9:** Given a deleted Game leaves Home with no active Games, then Home shows its empty state. Create game does not open by itself; that happens only at launch (spec 008 AC-7). The same goes for History's empty state when its last Game is deleted.
- **AC-10:** Given a Game is deleted, then no screen can open it again (Game detail, Play, the Pattern picker, the Card editor, the Finished game view), and nothing else changes: other Games, their Cards, Calls and wins, and every Pattern (built-in and custom) stay as they were.

**Delete all games**
- **AC-11:** Given there are two or more Games in total, counting active and finished ones, then Settings shows "Delete all games". Given there are zero or one, then Settings does not show it at all (not disabled: hidden). A single Game is deleted with "Delete game".
- **AC-12:** Given Settings is open and Games are added or deleted elsewhere, when the user returns to Settings, then "Delete all games" shows or hides by the current count (AC-11).
- **AC-13:** Given the user taps "Delete all games", then they see a warning that says how many active and how many finished Games will be deleted, with all their Cards, Calls and wins, that Patterns are kept, and that this can't be undone. The destructive action is labeled "Delete all" and is not the default button.
- **AC-14:** Given the warning is open, when the user cancels (Cancel, back, a tap outside, or a swipe down), then nothing changes.
- **AC-15:** Given the user confirms "Delete all", then every Game, active and finished, is deleted with everything in it, as in AC-7 and AC-8. Built-in and custom Patterns stay. The user stays in Settings, sees a short confirmation (e.g. "All games deleted"), and "Delete all games" is no longer shown (AC-11). Back from Settings shows Home's empty state; Create game does not open by itself (AC-9).

**Both**
- **AC-16:** Given the user confirms a delete twice quickly, then the delete happens once and the user lands once.
- **AC-17:** Given a delete fails (for example, the device storage fails), then the user sees an error, stays where they were, and nothing is deleted: never part of a Game, and never only some of the Games.
- **AC-18:** Given a deleted Game was the last Game of the app, when the app is next launched, then Create game opens over Home (spec 008 AC-7).
- **AC-19:** Given the device has no network connection and the user is not signed in, then everything in this spec works as it does online.

## Edge cases & errors
- **A Game with no Cards** (the case in spec 004 that could never leave Home): deletable like any other (AC-1, AC-3). This closes tech debt #6.
- **A Game whose Cards were all deleted but that still has Calls:** not empty, so "Delete game" asks to confirm (AC-5).
- **A swipe delete of a Game with Cards and Calls** has no prompt and no undo (AC-5b). The two-step swipe-then-tap is the guard the client chose.
- **A Game in the middle of Play:** Play itself has no delete. The player goes back to Game detail or Home and deletes from there.
- **A custom Pattern active only in the deleted Game:** it stays in the library (AC-10).
- **Wins on a custom Pattern** that only existed in a deleted Game: gone with the Game. The Pattern itself stays.
- **"Delete all games" with only finished Games, or only active ones:** the warning counts only what is there, e.g. "5 finished games" rather than "0 active and 5 finished".
- **Exactly one Game:** "Delete all games" is hidden (AC-11). The player deletes that Game from its screen or by swiping its row.
- **Right-to-left languages:** the swipe direction and the button's side follow the layout direction (AC-3).
- **Accessibility:** a screen-reader user can't easily swipe, so each row also exposes "Delete" as an accessibility action (TalkBack custom action, VoiceOver action), which deletes as the button does (AC-5b).
- **Card images (forward note for spec 006):** if import stores a photo or PDF with a Card, deleting the Card's Game must delete those files too. 006 must cover this ([security & privacy](../../standards/security-privacy.md)).

## UX notes
- **Game detail and Finished game:** "Delete game" goes in the top bar's overflow menu (⋮ on Android, a "…" menu on iOS) next to "Edit game" (spec 008), not as a visible button, so it can't be tapped by accident. Red text on Android; a destructive menu item on iOS.
- **Home and History rows:** swipe to reveal a red "Delete" button at the row's end (a trash icon and the word "Delete"). On iOS, a swipe action without full-swipe delete; on Android, a row that slides to uncover the button and stays open. The button is at least 48dp/44pt wide ([Principle 1](../../PRINCIPLES.md)).
- **Delete prompt** (only for a Game from its own screen with Cards, Drafts or Calls, or finished; AC-5): Android, an alert dialog with "Cancel" and "Delete". iOS, an alert with a destructive "Delete" button and "Cancel". Same pattern as Card delete (spec 002 AC-42) and Pattern delete (spec 005 AC-24).
- **Settings:** a "Data" section at the bottom with "Delete all games" in red, under Patterns. The whole section is hidden when the button is (AC-11). The warning is a dialog like the one for a single Game, with the counts from AC-13.
- **After "Delete all":** a snackbar on Android, a short banner on iOS.
- States: a revealed row button, the prompt, the warning, a delete error, Settings with and without the "Data" section, and the empty Home and History states that already exist.
- Strings use the glossary terms "game", "card", "call", "pattern".

## Open questions
- [x] **Q1. Where do "Delete game" and "Delete all games" go?** *Resolved by the client as proposed:* "Delete game" in the overflow menu of Game detail and the Finished game view (AC-1, AC-2); "Delete all games" in Settings (AC-11). Not on Play.
- [x] **Q2. Does "everything" include custom Patterns?** *Resolved by the client: no.* The action is "Delete all games", with no checkbox, and no Pattern is deleted (AC-13, AC-15). It is shown only when there are two or more Games, and hidden, not disabled, otherwise (AC-11).
- [x] **Q3. Confirm or undo?** *Resolved by the client: no undo. Confirm only where there's something to lose:* "Delete game" from a Game's screen asks to confirm when the Game has Cards, Drafts or Calls, or is finished (AC-5), and deletes an empty Game at once (AC-5a). The swipe's "Delete" button never asks (AC-5b). "Delete all games" always warns (AC-13).
- [x] **Q4. Delete from the lists?** *Resolved by the client: yes*, by swipe on Home and History rows. The swipe reveals a "Delete" button at the row's end and never deletes by itself (AC-3, AC-4). Tapping the button deletes at once, with no prompt (AC-5b).
- [x] **Q5. A stronger guard for "Delete all games"?** *Resolved by the client as proposed:* a warning dialog with counts and a non-default "Delete all" button (AC-13), no typing.
