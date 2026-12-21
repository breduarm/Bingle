# Spec 002: Cards (manual entry)

- **Status:** Done
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Game detail, AC-18, AC-19), [screen flow](../../references/ui/screen-flow.md) (Add card, Card editor), [bingo rules](../../references/bingo-rules-us-75.md) (card layout, card kinds, validation rules), [glossary: Card, Cell, FREE space, Standard card, Lucky-numbers card, Draft, Card editor](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 3, [bingo-cards](../../references/bingo-cards/README.md)

## Problem
A player has created tonight's Game (spec 001), but it holds no Cards, so there is nothing to play. Until import ships (spec 006), the only way to get a paper card into the app is to type it. That means up to 25 Cells per Card, typed at the table before the first Call, often for several Cards, and sometimes interrupted. Not every card is a standard one: some halls use lucky-numbers cards that have only a few numbers and several FREE cells. A typo means the app marks the wrong Cells, and the digital card then disagrees with the paper one ([Principle 3](../../PRINCIPLES.md)). The player needs a fast 5×5 Card editor that catches mistakes as they type, keeps an unfinished Card for later, and lets them fix or remove a Card afterwards.

## Goals
- Add a Card to a Game by typing it into a Card editor. A new Card starts with the center FREE and every other Cell empty.
- Make entry fast at the table: a numeric keypad, column-by-column order, and auto-advance.
- Let the user make any Cell FREE, the center included, and turn it back into a number Cell, so both [card kinds](../../references/bingo-rules-us-75.md#card-kinds) can be entered.
- Validate the Card live against the [US 75-ball rules](../../references/bingo-rules-us-75.md#validation-rules): column ranges, no duplicates, no empty Cells, and at least one number. *(Since [spec 008](../008-game-card-adjustments/spec.md), empty Cells are saved as FREE instead of blocking Save.)*
- Keep an unfinished Card as a Draft and finish it later.
- List a Game's Cards and Drafts in Game detail, each with an optional label. Edit and delete them.
- Keep Cards on the device, offline, with no account.
- Specify the Card editor so a later caller (the spec 006 import review) can open it pre-filled, including FREE, empty, and invalid Cells.

## Non-goals (out of scope)
- Playing, Calls, marking, and Bingo: spec 003. The "Play" entry point in Game detail stays hidden until 003 ships. See the forward notes under Edge cases.
- Patterns and the pattern editor: specs 003 and 005.
- Photo/PDF import and OCR: spec 006. That spec adds the "Enter manually" / "Import" chooser to Add card. 002 does not define how 006 fills the editor, only that the editor accepts pre-filled Cells (AC-14).
- Finishing a Game and the read-only finished-game view: spec 004.
- Sign-in and sync: spec 007.
- Editing or deleting a Game (tech debt #6). *(Editing: [spec 008](../008-game-card-adjustments/spec.md).)*
- Choosing a card kind. The kind is derived from the layout, never chosen.
- Sorting or "fixing" a Card's numbers. The editor never reorders or changes what the user typed ([validation rules 4 and 5](../../references/bingo-rules-us-75.md#validation-rules)). The one exception is AC-20: the leading zero in "07" is dropped.
- Undo of a delete.

## User stories
1. As a player at the table, I want to type a paper card quickly so that it is ready before the first Call.
2. As a player with a lucky-numbers card, I want to mark which Cells are FREE so that the app holds the card exactly as printed.
3. As a player, I want the app to point out a number that cannot be in that column, or a number I typed twice, so that my digital card matches the paper one.
4. As a player who is interrupted mid-entry, I want to save the unfinished card as a draft and come back to it.
5. As a player with several cards, I want to label them and see which ones are incomplete, so that I can match each one to its paper card.
6. As a player, I want to fix a card I mistyped, or remove one I entered by mistake.
7. As a player with no signal in the hall, I want all of this to work offline.

## Acceptance criteria
**Game detail: card list and entry point**
- **AC-1:** Given spec 002 is shipped, when Game detail opens for any Game, then it shows an "Add card" entry point. This replaces the "no Add card" part of spec 001 AC-18. The "no Play" part stays until 003 ships.
- **AC-2:** Given a Game with no Cards, when Game detail is shown, then the Cards empty state explains that there are no Cards yet and offers "Add card".
- **AC-3:** Given only manual entry is shipped (spec 006 is not), when the user taps "Add card", then a blank Card editor opens directly. No chooser and no "Import" option are shown. *Changed by [spec 006](../006-card-import/spec.md) AC-1: "Add card" opens a menu with "Enter manually", "Camera", "Photos" and "PDF file".*
- **AC-4:** Given a Game with one or more Cards (Drafts included), when Game detail is shown, then each Card of that Game, and of no other Game, is listed as one item. Items are in the order the Cards were first saved, oldest first. Editing a Card, or completing a Draft, does not change its place.
- **AC-5:** Given a listed Card has a label, then its item shows the label. Given it has no label, then the item shows "Card N", where N is its position in the list (1 for the first).
- **AC-6:** Given a Game holds a Draft, when Game detail is shown, then that item shows an "Incomplete" badge. A valid Card shows no such badge.
- **AC-7:** Given a listed Card is a lucky-numbers Card, then its item shows a "Lucky numbers" tag. A standard Card and a Draft show no kind tag. *Replaced by [spec 014](../014-lucky-numbers/spec.md) AC-9: the tag follows the kind the Card was added with, not its layout.*
- **AC-8:** Given a Game with 36 Cards, when the user opens Game detail, scrolls the whole list, and opens any Card, then all 36 are listed and the screen stays responsive, with no noticeable delay or stutter. No maximum number of Cards per Game is enforced.

**Card editor: layout, Cell states, label**
- **AC-9:** Given the Card editor opens blank, then it shows a 5×5 grid under the column headers B I N G O. The center Cell (N column, row 3) is FREE, the other 24 Cells are empty, and the label is empty.
- **AC-10:** Given any Cell, the center included, when the user chooses "Make FREE" on it, then the Cell shows FREE and holds no number. If it held a number, that number is removed.
- **AC-11:** Given a FREE Cell, the center included, when the user chooses "Make number" on it, then the Cell becomes empty and has focus, ready for a number.
- **AC-12:** Given a Cell is left blank, then it stays empty and is never treated as FREE, both in the editor and after the Card is saved and reopened. *Replaced by [spec 008](../008-game-card-adjustments/spec.md) AC-11: empty Cells are saved as FREE.*
- **AC-13:** Given the user types numbers in any order within a column (e.g. B: 14, 3, 11, 1, 7), when the Card is saved and reopened, then every number is in the exact Cell where it was typed. The editor never sorts a column.
- **AC-14:** Given the Card editor is opened pre-filled (from an existing Card or Draft in 002, or from a future caller such as 006), then each Cell appears exactly as given (number, FREE, or empty), and any Cell that breaks a rule is flagged as in AC-21 and AC-22. Nothing is silently corrected or dropped.
- **AC-15:** Given the user enters a label, when the Card is saved (as a Card or a Draft), then the label is stored trimmed of leading and trailing whitespace. A label that is empty or only whitespace means no label. A label over 20 characters after trimming cannot be entered or saved, and the user sees that the limit is 20. Characters are counted as in spec 001 AC-19. Labels need not be unique within a Game.

**Card editor: fast entry**
- **AC-16:** Given the Card editor opens (blank or pre-filled), then focus is on the first non-FREE Cell in entry order and a numeric keypad is shown. Entry order is column by column: B rows 1 to 5, then I, N, G, and O.
- **AC-17:** Given a number Cell has focus, then it accepts digits only, at most two. Any other character is ignored.
- **AC-18:** Given a number Cell has focus, when it can't take another digit (two digits are typed, or no number in its column's range begins with the digits typed so far), then focus moves to the next Cell in entry order that is not FREE. For example, in B, "4" moves on at once, while "1" waits, because 10–15 are possible. If there is no next Cell, no Cell keeps focus. The user can also move on with the keypad's next action, or by tapping any Cell.
- **AC-19:** Given a Cell has focus, when the user chooses "Make FREE", then focus moves to the next Cell in entry order that is not FREE.
- **AC-20:** Given the user types a leading zero followed by a digit (e.g. "07" in B), then the Cell is accepted as that number and is shown and stored as 7 once it is complete. "0" and "00" are the number 0, which is out of range in every column and is flagged (AC-21).

**Card editor: live validation and Save**
- **AC-21:** Given a Cell holds a number outside its column's range (B 1–15, I 16–30, N 31–45, G 46–60, O 61–75), when the Cell is complete (AC-18) or loses focus, then it is flagged, and the user sees the range the column allows without tapping Save. While a Cell can still take another digit and has focus, it is not judged (e.g. "1" in I before the "6"). FREE and empty Cells are never flagged for range.
- **AC-22:** Given the same number is in two or more Cells of the Card, when the last of them is complete or loses focus (same timing as AC-21), then every one of those Cells is flagged as a duplicate. When one of them changes so that the number is unique, the flag clears on all of them.
- **AC-23:** Given the user changes a flagged Cell to a valid value, or makes it FREE, then its flag clears at once.
- **AC-24:** Given no Cell is empty or flagged, and the Card has either 24 numbers with the center FREE or 25 numbers, when the user taps Save, then the Card is saved as a standard Card. *Replaced by [spec 008](../008-game-card-adjustments/spec.md) AC-12: empty Cells are saved as FREE.*
- **AC-25:** Given no Cell is empty or flagged, the Card has at least one number, and its layout is anything else (e.g. a number in the center and three FREE Cells elsewhere, or one number and 24 FREE Cells), when the user taps Save, then the Card is saved as a lucky-numbers Card. The user is never asked to pick the kind. *Replaced by [spec 008](../008-game-card-adjustments/spec.md) AC-13: empty Cells are saved as FREE.*
- **AC-26:** Given the Card editor is open, when the layout makes the Card a lucky-numbers Card, then the editor shows a "Lucky numbers" tag. It updates live as Cells change: it appears or disappears as soon as the layout changes kind, and no tag is shown for a standard layout. *Replaced by [spec 014](../014-lucky-numbers/spec.md) AC-8: the layout never makes a Card lucky, so the regular editor shows no such tag.*
- **AC-27:** Given every Cell is FREE (zero numbers), when the user taps Save, then no Card is saved, and the user sees that a Card needs at least one number.
- **AC-28:** Given any Cell is empty or flagged, when the user taps Save, then nothing is saved (not even as a Draft), the user stays in the editor with their input kept, and the empty and flagged Cells are pointed out. *Replaced by [spec 008](../008-game-card-adjustments/spec.md) AC-15: empty Cells are saved as FREE.*
- **AC-29:** Given a valid Card whose 25 Cells (each a number or FREE) are identical to those of another Card already in the same Game, when the user taps Save, then they are warned that the Game already has this Card and can choose "Save anyway" or "Keep editing". "Save anyway" saves it as in AC-30. "Keep editing" saves nothing and keeps the input. The same numbers in different Cells do not trigger the warning.
- **AC-30:** Given a valid Card is saved, then the user returns to Game detail, and the Card appears in the list without an "Incomplete" badge.
- **AC-31:** Given the user taps Save twice quickly (double tap), then exactly one Card is saved.

**Leaving the editor and Drafts**
- **AC-32:** Given the editor has unsaved changes and the Card is not valid (any Cell empty or flagged, or zero numbers), when the user leaves (back button, back gesture, close, or Cancel), then they are asked to choose "Save as draft", "Discard", or "Keep editing". *Replaced by [spec 008](../008-game-card-adjustments/spec.md) AC-16: empty Cells are saved as FREE.*
- **AC-33:** Given the prompt in AC-32, when the user chooses "Save as draft", then the Card is saved as a Draft in the Game, and the user returns to Game detail, where it shows the "Incomplete" badge.
- **AC-34:** Given the editor has unsaved changes and the Card is valid, when the user leaves without tapping Save, then they are asked to choose "Save", "Discard", or "Keep editing". "Save" behaves as tapping Save (AC-24 to AC-30).
- **AC-35:** Given the prompt in AC-32 or AC-34, when the user chooses "Discard", then nothing is saved: a new Card does not appear, and an existing Card or Draft keeps its previous Cells and label. When the user chooses "Keep editing", they stay in the editor with every Cell, flag, and the label unchanged.
- **AC-36:** Given the editor has no unsaved changes (e.g. a blank Card with nothing typed, or a Card or Draft opened and not changed), when the user leaves, then no prompt is shown and nothing is saved or changed.
- **AC-37:** Given a Draft is listed, when the user opens it, then every Cell and the label are restored exactly as saved (numbers, FREE, and empty), and the same Cells are flagged as when it was saved.
- **AC-38:** Given an open Draft, when the user completes it and Save passes validation, then that same item becomes a normal Card. No new item is added, its place in the list is kept, and the "Incomplete" badge is gone.

**Edit and delete**
- **AC-39:** Given a Card or Draft is listed in Game detail, when the user taps it, then the Card editor opens pre-filled with its Cells and label (AC-14).
- **AC-40:** Given the user changes an existing Card and it is still valid, when they tap Save, then that same Card is updated (no new Card is added), and Game detail shows the change. Its kind, and therefore its tag, is derived again from the new layout.
- **AC-41:** Given the user changes an existing valid Card so that it is not valid, and chooses "Save as draft" when leaving, then that Card becomes a Draft with the "Incomplete" badge, in the same place in the list.
- **AC-42:** Given an existing Card or Draft is open in the editor, when the user taps Delete, then they are asked to confirm. On confirm, the Card is removed from the Game and the user returns to Game detail without it, with no undo. On cancel, nothing changes and the user stays in the editor. Delete is not offered for a new, unsaved Card, nor from the list in Game detail.

**Persistence and offline**
- **AC-43:** Given Cards and Drafts were saved to a Game, when the app is closed and relaunched and the Game is opened, then the same Cards and Drafts are listed in the same order. Each has the same label and the same Cells (numbers, FREE, and empty) in the same places, and Drafts still carry the badge.
- **AC-44:** Given the device has no network connection and the user is not signed in, when the user adds, lists, edits, saves as Draft, or deletes Cards, then every action in this spec works as it does online.

## Edge cases & errors
- **Cross-column duplicates** cannot happen with in-range numbers, because the column ranges do not overlap. A duplicate is therefore always within one column, unless one copy is also out of range. In that case the Cell carries both flags.
- **The center as a number:** all 25 Cells numbered makes a standard Card (AC-24). A numbered center with any other FREE Cell makes a lucky-numbers Card (AC-25).
- **Labels:**
  - A label lets the player match a Card to a printed serial or to the paper card's position on a Sheet.
  - "Card N" follows list position, so it can change after a delete. A player who needs a stable name uses a label.
  - A long label must not break the list layout; truncate it with an ellipsis.
- **Multi-card Sheets:** each Card on a Sheet is entered as its own Card. 002 has no notion of a Sheet.
- **Save or delete failure** (for example, the device storage is full): the user sees an error, stays in the editor with their input kept, and the Game's Cards are unchanged. No partial Card appears.
- **Process death in the editor:** this spec does not require unsaved input to be restored (as in spec 001). A Draft is only what the user explicitly saved.
- **Forward notes for spec 003** (from the [bingo rules](../../references/bingo-rules-us-75.md#win-patterns-mvp)):
  - Win detection is per kind. On a standard Card the FREE center counts as marked. On a lucky-numbers Card FREE Cells never count, and a shape wins only when all its Cells hold numbers and all of those numbers have been called.
  - Drafts are never played. Play tells the user how many Cards are incomplete and not being checked.
  - Spec 003 decides whether Cards can be added, edited, or deleted after a Game has Calls, and whether marks are recomputed after an edit.

## UX notes
- **Game detail:** a header (nickname and date), then the Cards empty state with "Add card" (AC-2), or the card list plus "Add card". Each item shows the label or "Card N", plus an "Incomplete" badge or a "Lucky numbers" tag where it applies. No "Play" until 003.
- **Add card:** opens the blank editor directly until 006 adds the import chooser from the [screen flow](../../references/ui/screen-flow.md) (AC-3).
- **Card editor:**
  - The title shows whether this is a new Card or an edit.
  - It has an optional label field, the 5×5 grid with B I N G O headers, a per-Cell "Make FREE" / "Make number" action, the live "Lucky numbers" tag, Save, Cancel/back, and Delete (existing Cards and Drafts only).
  - States: blank (center FREE), pre-filled, flagged Cells with an inline reason (out of range with the allowed range, duplicate, or "needs at least one number"), the leave prompts (AC-32, AC-34), the duplicate-Card warning (AC-29), the delete confirmation (AC-42), and a save/delete error.
  - The whole Card shows above the keypad, with nothing under it: the grid shrinks to the height left, but never below 48dp per Cell. Only where even that can't fit (a very small phone, or very large text) does the content scroll, and then the focused Cell is kept in view. *(Added 2026-12-14 from client feedback: the iOS keypad covered the last rows.)*
- **Speed at the table** ([Principle 1](../../PRINCIPLES.md)): a standard card needs no FREE action and no tap between Cells for most numbers (AC-16, AC-18). The label is optional and does not take the first focus.
- **Flags must not rely on color alone**, because halls are dim and some players are colour-blind. Use an icon or text too. FREE must be visibly different from empty without relying on color.
- **Accessibility** ([compose standards](../../standards/compose.md)):
  - Every Cell has a label with its column letter, row, and state (number, "empty", or "FREE"), plus its error if flagged, e.g. "B, row 2, 22, out of range 1 to 15".
  - "Make FREE" and "Make number" are reachable without relying on a long press alone, for example as accessibility actions.
  - Touch targets are at least 48dp, and a 5×5 grid on a small phone must still meet that.
- UI string keys use the glossary terms "card", "cell", "free", "draft", and "label", never "ticket" or "board".
- No wireframes exist yet. Add them as `docs/references/ui/cards-<screen>.png`.

## Open questions
None. Q1–Q13 were resolved on 2026-12-12 and are reflected in the acceptance criteria. Q12 (editing after play starts) is deferred to spec 003 as a forward note.
