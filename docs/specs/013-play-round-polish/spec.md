# Spec 013: Play round polish

- **Status:** In progress
- **Owner:** <human>
- **Related:** specs [002](../002-cards-manual/spec.md) (Card editor, Edit and Delete card), [003](../003-play/spec.md) (Pattern picker AC-5 to AC-9, wins AC-24 to AC-32), [005](../005-pattern-editor/spec.md) (custom Patterns, "New pattern" AC-27, AC-28), [010](../010-play-board/spec.md) (Play board, Cards row), [011](../011-i18n-spanish/spec.md) (Spanish), [012](../012-game-setup-flow/spec.md) (Game detail "Change", setup step 3), [glossary](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 5
- **Source:** client feedback, decisions taken by the owner on 2026-12-16 (see Open questions)

## Problem
Three things slow the player down or go unnoticed during a round. First, changing the active Patterns mid-round needs an extra confirm step: the player ticks the Patterns and then has to find and tap a button, and if they close the sheet without it, the change is lost. Second, a Card in the Cards row of Play is small and does nothing when tapped. To fix a mistyped Card or remove one, the player must leave Play, find it in Game detail and open the editor. Third, when a Card wins, the completed shape is shown no differently from other marked Cells at a glance, so in a loud hall the player can miss which Card won and where. The client wants Pattern changes to save on their own, a Card detail screen that opens from the Cards row with Edit and Delete, and a win that stands out with a gold, sparkling neon highlight.

## Goals
- Save a change of active Patterns as soon as a Pattern is ticked or unticked, with no confirm button.
- Open a Card detail screen by tapping a Card in Play's Cards row, with "Edit" and "Delete".
- Highlight the Cells of a won shape with an animated gold neon glow, in the Bingo! dialog, the Cards row and Card detail.

## Non-goals (out of scope)
- Step 3 of the setup flow (spec 012 AC-10 to AC-12). It keeps its "Done" button.
- Changing the rules of wins: what a Pattern is, when it is won, how wins are added and removed (specs 003 and 010).
- Marking Cells by hand (spec 003, spec 010).
- Opening Card detail from Game detail, setup step 2 or a finished Game. Tapping a Card there keeps opening the Card editor (spec 002 AC-39), or nothing in a finished Game.
- Swiping from one Card to the next in Card detail.
- The finished-game view (spec 004) keeps today's look for won Cells.
- Sounds and vibration on a win.

## User stories
1. As a player mid-round, I want ticking a Pattern to take effect at once, so that I don't lose a change by closing the sheet.
2. As a player, I want to tap a Card in the row to see it full size, so that I can check its numbers against my paper Card.
3. As a player who mistyped a Card, I want to edit or delete it from that screen, without leaving the round.
4. As a player in a loud hall, I want a winning Card to light up in gold, so that I see at once which Card won and with which Cells.

## Acceptance criteria

**Patterns sheet saves on each tap**
- **AC-1:** Given the Pattern picker is opened from Play (spec 003 AC-6) or from Game detail's "Change" (spec 012 AC-20), then it shows the current selection and "Won" marks as today, and it has no confirm button. It can be closed with a close action, the back button or gesture, or by swiping the sheet down.
- **AC-2:** Given the picker of AC-1 is open, when the user ticks or unticks a Pattern, then the change is saved at once as the Game's active Patterns, and Play and Game detail show it (spec 003 AC-7). Closing the sheet afterwards saves nothing more and discards nothing.
- **AC-3:** Given exactly one Pattern is selected, when the user tries to untick it, then it stays selected and the sheet says that at least one Pattern is needed (spec 003 AC-5).
- **AC-4:** Given the user ticks a Pattern that is not yet won and that a valid Card already completes, then the win is announced at once in the Bingo! dialog, with the latest Call as its winning Call (spec 003 AC-29). After "Keep playing", the sheet is still open with the same selection.
- **AC-5:** Given the user unticks a Pattern, then spec 003 AC-8 and AC-9 apply as they do today: an open Pattern announces no more wins, and a won Pattern keeps its wins and stays "Won". Ticking it again makes it active again.
- **AC-6:** Given the user saves a new Pattern from the picker's "New pattern" (spec 005 AC-28), then it returns to the picker already selected, and that selection is saved at once as in AC-2.
- **AC-7:** Given the user ticks and unticks quickly several times, then the saved selection is always the one shown on screen once the taps stop, and each win is announced once.
- **AC-8:** Given setup step 3 is open (spec 012 AC-10 to AC-12), then it works as today, with "Done".

**Card detail**
- **AC-9:** Given Play is open, when the user taps a Card in the Cards row, then Card detail opens for that Card.
- **AC-10:** Given Card detail is open, then it shows the Card's name (its label, or "Card N" as in spec 002 AC-5), the Card at full width with its numbers, FREE Cells and marks from the Game's Calls, the won shapes highlighted as in AC-17, and the list of its wins, each with the Pattern and the winning Call (for example "Single line · B-7"). A Card with no win shows no list.
- **AC-11:** Given Card detail is open, then it offers "Edit" and "Delete". Back (the back button or gesture, the navigation bar's back on iOS) returns to Play with nothing changed.
- **AC-12:** Given Card detail is open, when the user taps "Edit", then the Card editor opens pre-filled with the Card (spec 002 AC-39). After a save, the user returns to Card detail showing the updated Card, its marks and its wins. After a discard, the user returns to Card detail with nothing changed (spec 002 AC-34).
- **AC-13:** Given an edit from AC-12 makes the Card complete an active Pattern that is not yet won, then the win is announced at once in the Bingo! dialog when the user returns to Card detail, with the latest Call as its winning Call (spec 003 AC-31). Given the edit makes a won shape incomplete, then that win is removed (spec 003 AC-32), and Card detail and Play show it.
- **AC-14:** Given Card detail is open, when the user taps "Delete", then they are asked to confirm. On confirm, the Card is removed from the Game and its wins are removed (spec 003 AC-32), and the user returns to Play without the Card, with no undo. On cancel, nothing changes and the user stays in Card detail.
- **AC-15:** Given the Card editor is opened from Card detail and the user deletes the Card there (spec 002 AC-42), then the user returns to Play, not to Card detail.
- **AC-16:** Given the Game's Calls or wins change while Card detail is open (for example after AC-13), then Card detail shows the current marks and wins.

**Gold highlight of a win**
- **AC-17:** Given a Card has one or more wins that still hold, then every Cell of each won shape is shown with a gold neon glow and a gentle sparkle animation. This applies in the Bingo! dialog (spec 003 AC-26), the Cards row of Play (spec 010) and Card detail (AC-10). Cells that are marked but not part of a won shape keep today's look.
- **AC-18:** Given a Card wins two Patterns that share Cells, then those Cells glow once, the same as the others.
- **AC-19:** Given a win is removed (a Call removed, a Card edited, a Pattern's win undone by the rules of specs 003 and 010), then its Cells stop glowing at once, unless they belong to another win of the same Card.
- **AC-20:** Given the device's Reduce Motion setting is on (Android "Remove animations", iOS "Reduce Motion"), then the won Cells show a still gold glow with no sparkle.
- **AC-21:** Given a won Cell, then its number stays readable (contrast of at least 4.5:1, in light and dark mode) and the Cell is told apart from a plain marked Cell by more than colour (for example a thicker border or a star). TalkBack and VoiceOver read it as won (for example "B 7, called, won").
- **AC-22:** Given a Game with 36 valid Cards, several of them with wins, then the board, the Cards row and the glow stay smooth while scrolling and calling numbers (spec 010 AC-18).

**Language and offline**
- **AC-23:** Given the device language is Spanish, then every new text of this spec (the close action, "at least one Pattern is needed", Card detail's title, the wins list, "Edit", "Delete" and the delete prompt) is in Spanish, using the term table of spec 011 (Card = "cartón").
- **AC-24:** Given the device is offline and the user is not signed in, then everything in this spec works as online.

## Edge cases & errors
- **Save failure on a tap** (for example storage full): the tick goes back to what it was, the user sees an error, and the sheet stays open.
- **The app is killed with the sheet open:** every tap before it is already saved (AC-2).
- **A custom Pattern deleted elsewhere** while its tick is shown: it can't happen during Play, because the Pattern editor is opened from Settings on Home or from the picker's "New pattern" only (spec 005).
- **Deleting the only Card from Card detail:** the user returns to Play with an empty Cards row. Play stays open with its Calls; "Start playing" on Game detail is disabled with its reason (spec 012 AC-19).
- **Deleting a Card that holds the only win of a Pattern:** the Pattern is open again (spec 003 AC-32). Another Card that already completes it is announced at once, as when a Call is removed (spec 010 AC-7).
- **Editing a Card into a Draft** (a flagged Cell): Drafts are not played, so the Card leaves the Cards row and its wins are removed. Card detail closes and the user returns to Play.
- **Double tap on a Card in the row:** one Card detail opens.
- **Double tap on "Delete" confirm:** the Card is deleted once.
- **Landscape:** Card detail shows the Card and its wins side by side; nothing is lost on rotation.
- **Bingo! dialog with several wins:** each Card in it shows its own glowing Cells (AC-17).

## UX notes
- **Patterns sheet:** the "Confirm" button is removed. A close action (an X or "Close") sits in the sheet's top bar. The "at least one" message shows under the list when it applies (AC-3).
- **Card detail** is a full screen pushed from Play: title (Card name), the large Card, the wins list, then "Edit" and "Delete" (Delete in the destructive style). Android: top app bar with back, actions in the bar or at the bottom. iOS: navigation bar with back.
- **Cards row:** each Card is a button. TalkBack and VoiceOver read it as "Card 3, open" (or its label), with "won" when it has a win.
- **Gold glow:** a warm gold (for example around #FFC83D) as a soft outer glow on won Cells with a slow shimmer or a few small sparkles. It must stay calm enough that 36 Cards on screen don't flicker, and it must work on both the light and dark theme.
- States to design: the sheet with one Pattern left (AC-3), the sheet's save error, Card detail with and without wins, the delete prompt, the glow with and without Reduce Motion.
- Longer Spanish labels must fit on small phones (spec 011).
- The [screen flow](../../references/ui/screen-flow.md) is updated in the implementation PR: Play → Card detail → Card editor.

## Open questions
- [x] **Q1. When a Pattern change is saved:** *Resolved by the owner (2026-12-16): on each tap (AC-2).*
- [x] **Q2. Which sheets lose the confirm button:** *Resolved by the owner: the picker from Play and from Game detail (AC-1). Setup step 3 keeps "Done" (AC-8).*
- [x] **Q3. What Card detail shows:** *Resolved by the owner: the large Card with its marks and won Cells, its wins, "Edit" and "Delete"; no swiping between Cards (AC-10, AC-11).*
- [x] **Q4. How the glow behaves:** *Resolved by the owner: animated and stays on while the win holds, in the Bingo! dialog, the Cards row and Card detail; still with Reduce Motion (AC-17, AC-20).*
- [x] **Q5. Card detail outside Play:** *Resolved by the owner (2026-12-16): Play only.* Tapping a Card in Game detail keeps opening the Card editor (Non-goals).
- [x] **Q6. Finished games:** *Resolved by the owner (2026-12-16): no gold glow for now.* The finished-game view keeps today's look (Non-goals).
- [x] **Q7. Wording:** *Resolved by the owner (2026-12-16): "Close", "At least one pattern is needed", "Edit card", "Delete card".* The Spanish is written by Claude and reviewed by the client, as in spec 011.
