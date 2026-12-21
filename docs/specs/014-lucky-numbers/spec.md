# Spec 014: Lucky numbers mini game

- **Status:** Done
- **Owner:** <human>
- **Related:** specs [002](../002-cards-manual/spec.md) (Card editor, Card kinds, duplicate warning AC-29), [003](../003-play/spec.md) (marking, Pattern picker AC-5 to AC-9, wins AC-24 to AC-32), [004](../004-game-history/spec.md) (Finished game view), [005](../005-pattern-editor/spec.md) (Pattern library), [008](../008-game-card-adjustments/spec.md) (empty Cells saved as FREE, AC-11 to AC-14), [011](../011-i18n-spanish/spec.md) (Spanish), [012](../012-game-setup-flow/spec.md) (setup steps, resume AC-15), [013](../013-play-round-polish/spec.md) (Patterns sheet, Card detail, gold glow), [bingo rules: card kinds, win patterns](../../references/bingo-rules-us-75.md#card-kinds), [glossary](../../GLOSSARY.md), [screen flow](../../references/ui/screen-flow.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 2
- **Source:** client feedback, 2026-12-17. Decisions taken by the owner on 2026-12-17 (see Open questions).

## Problem
In the hall, lucky numbers are not just an odd card layout: they are a **mini game inside the Bingo game**. A lucky numbers card holds a few numbers, and its numbers form its own shape. That shape is a prize of its own, which only lucky numbers cards can win: a regular card that happens to complete the same shape does not win it. Today the app treats a lucky numbers card as a regular Card with FREE Cells. It plays the same Patterns as every other Card, and a regular Card can take a prize that belongs to the lucky numbers game. The kind is also guessed from the layout, so a regular card with a forgotten number silently turns into a lucky one. The client wants lucky numbers cards added in their own setup step, each one bringing its own Pattern, and those Patterns shown apart, under "Lucky numbers", wherever Patterns are shown.

## Goals
- Add lucky numbers Cards in their own setup step, after the Cards step and before the Patterns step.
- Give each lucky numbers Card a **lucky Pattern**: the shape of its numbered Cells. Lucky Cards with the same shape share one lucky Pattern.
- Let only lucky Cards win lucky Patterns, and only regular Cards win regular Patterns.
- Show lucky Patterns in their own "Lucky numbers" section wherever Patterns are listed, already selected after the lucky step.
- Make a Card's kind come from where it was added, not from its layout.
- Type a lucky Card faster by choosing a saved lucky Pattern first, so typing jumps only through that Pattern's Cells.

## Non-goals (out of scope)
- Card import (spec 006). It will add to both the Cards and the Lucky numbers steps when it ships.
- More than one round per Game.
- Changing how a regular Card is marked or wins (spec 003), the Play board (spec 010) or the gold glow (spec 013).
- Lucky Patterns in Games that are already finished. Apart from the removal of old lucky numbers Cards (AC-34), their Cards and wins stay as they were recorded.

## User stories
1. As a player with lucky numbers cards, I want to add them in their own step, so that the app knows they play the lucky numbers game.
2. As a player, I want each lucky card to bring its own Pattern, so that I don't have to draw its shape by hand.
3. As a player, I want a lucky Pattern to be won only by a lucky card, so that the app never shows a Bingo that the hall would not pay.
4. As a player, I want lucky Patterns shown apart from regular ones, so that I can tell at a glance which game each Pattern belongs to.
5. As a player who plays the same lucky shapes every week, I want them kept in my Pattern library.
6. As a player typing a lucky card, I want to pick its shape first, so that I type only its numbers with no taps between Cells.

## Acceptance criteria

**Setup flow: four steps**
- **AC-1:** Given a new Game is being set up, then the flow has four steps: **1 Game**, **2 Cards**, **3 Lucky numbers**, **4 Patterns**. The step indicator of spec 012 AC-5 shows "Step N of 4" and the step's name, and is read by TalkBack and VoiceOver (for example "Step 3 of 4, Lucky numbers"). Spec 012's steps keep their behavior; only their numbers change.
- **AC-2:** Given step 2 (Cards), when the user taps "Next" or "Skip for now", then step 3 (Lucky numbers) opens, not the Patterns step.
- **AC-3:** Given step 3 is open, then it lists the Game's lucky Cards and lucky Drafts, each by its name (AC-9) with its 5×5 shape preview, with an empty state, and offers "Add lucky card", which opens the Card editor for a lucky Card (AC-6). After a save, discard or delete in the editor, the user returns to step 3 with the list updated.
- **AC-4:** Given step 3 is open, then "Next" opens step 4 whether the Game has zero, some, or only Draft lucky Cards. With no lucky Card, the step offers "Skip for now", which does the same (spec 012 AC-8).
- **AC-5:** Given step 3, when the user goes back, then step 2 opens with its list. Given step 4, when the user goes back, then step 3 opens, and no active Patterns are saved (spec 012 AC-12).

**Lucky Cards**
- **AC-6:** Given the Card editor is opened for a lucky Card, then its title says so ("New lucky card" or "Edit lucky card"), and every Cell, the center included, starts empty. The column ranges, duplicate flags, empty-Cells-as-FREE and Draft rules are those of specs 002 and 008. A lucky Card needs at least one number; any layout with at least one number is valid, a full one included.
- **AC-7:** Given the Card editor for a lucky Card, then it shows the shape its numbered Cells make, updated live as Cells change, and the name of the lucky Pattern of that shape if the library has one, or that a new lucky Pattern will be made.
- **AC-7a:** Given the Card editor for a lucky Card, then it offers a choice of lucky Pattern, listing the built-in lucky Patterns (AC-29a) first, then the custom lucky Patterns of the library (AC-30), each by name and 5×5 preview. Regular Patterns are never offered. No Pattern is chosen when the editor opens.
- **AC-7b:** Given the user chooses a lucky Pattern, then the grid shows which Cells belong to it, focus moves to its first Cell in entry order, and entry order (spec 002 AC-16, AC-18, AC-19) runs only through that Pattern's Cells, column by column: B rows 1 to 5, then I, N, G and O. After its last Cell, no Cell keeps focus. Cells outside the Pattern stay empty, so they are saved as FREE (spec 008 AC-11).
- **AC-7c:** Given a lucky Pattern is chosen, when the user taps a Cell outside it, then the Pattern is unchosen, focus moves to the tapped Cell, entry order runs again through every Cell (spec 002 AC-16), and every number already typed is kept. The user can choose a Pattern again at any time; that keeps the numbers typed too.
- **AC-7d:** Given a lucky Card is saved, then its lucky Pattern is the library's lucky Pattern with exactly the shape of its numbered Cells, whether or not one was chosen. If the library has none (for example the chosen Pattern was unchosen in AC-7c, or a Cell of it was left empty), then a new lucky Pattern is made with that shape (AC-11, AC-12).
- **AC-8:** Given a Card is saved from the Cards step, from Game detail's Cards section, or from any other place for regular Cards, then it is a **regular Card**, whatever its layout. Given a Card is saved from the Lucky numbers step or Game detail's Lucky numbers section, then it is a **lucky Card**. The user is never asked to pick the kind, and the kind never changes after the Card is saved. *Changed by [spec 006](../006-card-import/spec.md) AC-20: an imported Card is lucky only if its numbers are exactly a lucky Pattern's shape, whichever menu started the import; this AC still applies to manual entry.*
- **AC-9:** Given lucky Cards are listed anywhere, then each is named by its label, or "Lucky card N" by its position among the Game's lucky Cards, and carries a "Lucky numbers" tag. Regular Cards keep "Card N" (spec 002 AC-5) counted among regular Cards only, and no kind tag.
- **AC-10:** Given a lucky Card whose Cells (each a number or FREE) are identical to another lucky Card of the same Game, when the user saves it, then the duplicate warning of spec 002 AC-29 applies. A lucky Card and a regular Card are never compared with each other.

**Lucky Patterns**
- **AC-11:** Given a valid lucky Card is saved, then the Game has a lucky Pattern whose shape is exactly that Card's numbered Cells. If the Game or the library already has a lucky Pattern with that shape, the Card uses it, and no second one is made. No two lucky Patterns share a shape.
- **AC-12:** Given a new lucky Pattern is made from a lucky Card (AC-7d), then it takes the name of the regular Pattern with the same shape, built-in or custom, if there is one (for example "X"). Otherwise, when the user taps Save, they are asked to name it, with the name rules of spec 005 AC-12 to AC-14 applied among lucky Patterns only; the Card and the Pattern are saved together once the name is accepted, and cancelling the name saves nothing and keeps the editor's input. A lucky Pattern is always shown inside a "Lucky numbers" section or with a "Lucky numbers" tag, so "X" and the lucky "X" are never confused.
- **AC-13:** Given a lucky Card is edited so its numbered Cells change, then it moves to the lucky Pattern of its new shape (AC-11). Given a lucky Card is deleted or edited away from a shape, and no other valid lucky Card of the Game has that shape, then that lucky Pattern leaves the Game, unless it is already won, in which case it stays with its wins (as spec 003 AC-9). It stays in the library.
- **AC-14:** Given a lucky Draft, then it brings no lucky Pattern until it is a valid Card.

**Patterns step and picker**
- **AC-15:** Given step 4 or the Patterns sheet (from Game detail or Play, spec 013) is open, then it lists the regular Patterns as today (built-in, then custom), and below them a **"Lucky numbers"** section with the Game's lucky Patterns, each with its name and 5×5 preview. The section is hidden when the Game has no lucky Pattern.
- **AC-16:** Given step 4 opens for the first time, then every lucky Pattern of the Game is already selected, and the regular Patterns are not (spec 012 AC-10). Given a lucky Pattern is added to the Game later (a new lucky Card or shape, from any screen), then it is selected at once.
- **AC-17:** Given a lucky Pattern is selected, then the user can untick it, and tick it again, like any other Pattern (spec 003 AC-8, AC-9; spec 013 AC-2 to AC-5). At least one Pattern, regular or lucky, stays selected (spec 003 AC-5, spec 013 AC-3).
- **AC-18:** Given step 4 has at least one Pattern selected, regular or lucky, when the user taps "Done", then the selection is saved and Game detail opens (spec 012 AC-11).
- **AC-19:** Given "New pattern" in the picker (spec 005 AC-28), then it makes a regular Pattern, as today.

**Winning**
- **AC-20:** Given a Call, then it marks lucky Cards as it marks regular Cards. FREE Cells of a lucky Card are never marked (spec 003 AC-18), and the count of Cards a Call marked includes lucky Cards (spec 003 AC-17).
- **AC-21:** Given an active lucky Pattern that is not yet won, when a Call makes every number of a lucky Card with exactly that shape called, then that lucky Pattern is won by each such Card, with that Call as the winning Call. Only lucky Cards of that exact shape can win it: a regular Card never wins it, and a lucky Card of another shape never wins it, even one whose numbers contain the shape.
- **AC-22:** Given a regular Pattern, then only regular Cards can win it. A lucky Card never wins a regular Pattern, even when it completes its shape.
- **AC-23:** Given a regular Card, then a regular Pattern is complete when every Cell of one of its shapes is marked, and the FREE center counts as marked. Any other FREE Cell of a regular Card is never marked, so a shape that includes it can never be completed on that Card. Everything else about regular wins is spec 003 AC-24 to AC-32.
- **AC-24:** Given lucky wins, then they are announced, recorded, undone and highlighted like regular wins: in the Bingo! dialog (spec 003 AC-26 to AC-29), with the gold glow (spec 013 AC-17 to AC-22), in Card detail (spec 013 AC-10). Where a win names its Pattern, a lucky Pattern carries the "Lucky numbers" tag. One win per Pattern, as spec 003 AC-28: once a lucky Pattern is won, the next lucky Card that completes it is not announced.

**Game detail, Play and History**
- **AC-25:** Given Game detail is open, then it shows, in this order: the header, the Patterns section (regular Patterns, then a "Lucky numbers" group with the selected lucky Patterns) with "Change", the Cards section with "Add card", a **Lucky numbers** section with the lucky Cards and "Add lucky card", and "Start playing" / "Resume" (spec 012 AC-18, AC-19). The Lucky numbers Cards section shows its empty state with "Add lucky card" when there is none.
- **AC-26:** Given Game detail, then "Start playing" is enabled when the Game has at least one valid Card of either kind (spec 012 AC-19).
- **AC-27:** Given Play is open, then the Cards row shows the regular Cards first, then the lucky Cards with their "Lucky numbers" tag. Tapping a lucky Card opens Card detail (spec 013 AC-9 to AC-16), whose "Edit" opens the lucky Card editor (AC-6).
- **AC-28:** Given a finished Game (spec 004), then the Finished game view shows its lucky Cards and its lucky wins, each with the "Lucky numbers" tag.

**Pattern library**
- **AC-29a:** Given the app is installed, then it has five **built-in lucky Patterns**, "1", "4", "7", "=" and "+", with the shapes in the table below. They are the only built-in lucky Patterns. Like the regular built-ins, they can't be renamed, edited or deleted, and they are the same in every language.

  Shapes (■ in the shape; columns B I N G O, rows 1 to 5; confirmed by the owner, Q13):

  | "1" | "4" | "7" | "=" | "+" |
  |---|---|---|---|---|
  | `□□■□□`<br>`□■■□□`<br>`■□F□□`<br>`□□■□□`<br>`■■■■■` | `■□□□■`<br>`■□□□■`<br>`■■F■■`<br>`□□□□■`<br>`□□□□■` | `■■■□□`<br>`□□■□□`<br>`■■F■■`<br>`□□■□□`<br>`□□■□□` | `□□□□□`<br>`■■■■■`<br>`□□F□□`<br>`■■■■■`<br>`□□□□□` | `□□■□□`<br>`□□■□□`<br>`■■F■■`<br>`□□■□□`<br>`□□■□□` |

  The center (F) is FREE on every built-in lucky Pattern's card, so it is never part of their shapes.
  - "1": B3, I2, N1, N2, N4, N5 and all of row 5.
  - "4": B1, B2, row 3 but the center, and all of column O.
  - "7": B1, I1, B3, I3, column N but the center, G3 and O3.
  - "=": all of rows 2 and 4.
  - "+": column N and row 3, both but the center.
- **AC-29:** Given a lucky Pattern is made from a lucky Card (AC-7d), then it is saved to the Pattern library at once, so later lucky Cards, in this Game or any other, can choose it (AC-7a) and use it (AC-11).
- **AC-30:** Given the Pattern library is open (Settings → Patterns), then it shows built-in, then custom, then a "Lucky numbers" section with the built-in lucky Patterns (AC-29a, tagged "Built-in"), then the custom lucky Patterns, and a "New lucky pattern" action.
- **AC-30a:** Given the user taps "New lucky pattern", then the Pattern editor of spec 005 opens for a lucky Pattern: tap Cells to make the shape and enter a name. The center is a Cell like any other, and the shape needs at least one Cell. The name rules of spec 005 AC-12 to AC-14 apply among lucky Patterns only (so a lucky "X" may sit beside the built-in "X"). A shape that another lucky Pattern, built-in or custom, already has cannot be saved, and the user is told which one has it.
- **AC-30b:** Given a custom lucky Pattern is opened from the library, then its name can be changed (same rules as AC-30a) and it can be deleted (AC-31). Its shape cannot be changed. A new name shows everywhere the Pattern is shown, except finished Games (spec 005 AC-26).
- **AC-31:** Given a custom lucky Pattern is deleted from the library, then spec 005 AC-24 and AC-25 apply: the confirmation says in how many unfinished Games it is active, it leaves those Games, and wins it already had are kept. If a lucky Card of that shape is saved again later, a new lucky Pattern is made (AC-11).
- **AC-32:** Given the Patterns step or sheet of a Game, then its Lucky numbers section shows only the lucky Patterns of that Game's lucky Cards, not every lucky Pattern in the library, because no other one can be won.

**Leaving and resuming setup**
- **AC-33:** Given a Game with no active Pattern is opened from Home, then setup reopens at step 2 if the Game has no Card or Draft of either kind, at step 3 if it has regular ones only, and at step 4 if it has at least one lucky Card or Draft. This replaces spec 012 AC-15.

**Existing data**
- **AC-34:** Given Cards saved before this spec, then every Card whose layout made it lucky numbers by the old rule (spec 008 AC-13) is removed, in every Game, with its wins. Every other Card and Draft becomes a regular Card or Draft. Nothing else changes. Players add their lucky Cards again in the new Lucky numbers section (Q3).

**Language and offline**
- **AC-35:** Given the device language is Spanish, then every new text of this spec ("Lucky numbers", "Add lucky card", "Lucky card N", "New lucky card", "Edit lucky card", "New lucky pattern", the Pattern choice and name prompt, "Step N of 4") is in Spanish, with the term table of spec 011 ("Números de la suerte", Card = "cartón").
- **AC-36:** Given the device is offline and the user is not signed in, then everything in this spec works as online.

## Edge cases & errors
- **A Game with only lucky Cards** can be played; only lucky Patterns can be won. If the player selects only regular Patterns, Play says no valid Card can win them (as with no valid Card in spec 003 AC-2), and the round can still be played.
- **A Game with only regular Cards** has no Lucky numbers section in the picker (AC-15). Its Game detail still shows the Lucky numbers Cards section, empty, so lucky Cards can be added later.
- **A lucky Card of one number** brings a one-Cell lucky Pattern. It is won the moment that number is called.
- **A full lucky Card** (25 numbers, or 24 with the center FREE) brings a lucky Pattern shaped like Blackout. It is named "Blackout" (AC-12), shown under Lucky numbers, and won only by lucky Cards.
- **Two lucky Cards of the same shape** share one lucky Pattern (AC-11). If both complete it with the same Call, both win (spec 003 AC-24). If one completes it first, the second is not announced (AC-24).
- **A lucky Card edited while its Pattern is won** (spec 013 AC-13): the win is removed if the shape no longer holds on that Card, and the lucky Pattern stays in the Game only if it is still won or another lucky Card has it (AC-13).
- **Unticked lucky Pattern and a new lucky Card of that shape:** the Pattern stays as the user left it; AC-16 selects only Patterns new to the Game.
- **A regular Card typed with a forgotten number** now stays regular (AC-8). The empty-Cell count of spec 008 AC-14 stays the safeguard, and the Cards editor no longer shows the "Lucky numbers" tag.
- **Automatic name already taken:** if a lucky Pattern with another shape was renamed to, say, "X", a new lucky "X" shape can't take the name, so the user is asked for one (AC-12).
- **A chosen Pattern with a Cell left empty:** the Card's shape is smaller than the chosen Pattern, so on Save it uses or makes the lucky Pattern of its actual shape (AC-7d). The live shape preview (AC-7) shows this before Save.
- **A lucky Pattern deleted from the library while its Card is open in the editor:** on Save, the Card makes a new lucky Pattern of its shape (AC-7d).
- **Old lucky Cards removed (AC-34):** a Game whose only Cards were lucky has no Card left after the update; Game detail shows its empty state and "Start playing" is disabled (spec 012 AC-19). A finished Game loses those Cards and their wins in its Finished game view.
- **Save failure** on a lucky Card or a step: the user sees an error and stays where they were, with their input (spec 012).

## UX notes
- **Steps:** 1 Game, 2 Cards, 3 Lucky numbers, 4 Patterns. Step 3 looks like step 2, with its own empty state that explains lucky numbers in one line (for example "Lucky numbers cards play their own shape. Skip if you have none.").
- **Patterns step and sheet:** one list with two sections, the regular Patterns, then "Lucky numbers". The section header is visible text, not only a color.
- **Lucky Card editor:** the same editor with a lucky title, all Cells empty at start, a "Pattern" choice above the grid (AC-7a), the chosen Pattern's Cells told apart on the grid by more than color, and a small live preview of the shape with its Pattern name or "New pattern" (AC-7). With a Pattern chosen, typing a lucky Card needs no tap between Cells ([Principle 1](../../PRINCIPLES.md)).
- **Game detail:** Patterns, Cards, Lucky numbers, then the bottom bar (AC-25).
- **Library:** a third section, "Lucky numbers", with "New lucky pattern"; built-in lucky Patterns open read-only, and tapping a custom one opens it to rename or delete, with the shape shown read-only.
- States to design: step 3 empty and filled, the lucky Card editor with and without a chosen Pattern, the name prompt, the picker with and without the Lucky numbers section, Game detail with no lucky Cards, the Bingo! dialog with a lucky win.
- Longer Spanish labels ("Agregar cartón de la suerte") must fit on small phones (spec 011).
- The [screen flow](../../references/ui/screen-flow.md), the [bingo rules](../../references/bingo-rules-us-75.md#card-kinds) and the [glossary](../../GLOSSARY.md) (Lucky-numbers card, FREE space, Pattern) are updated in the implementation PR.

## Open questions
- [x] **Q1. Can a lucky Card win regular Patterns?** *Resolved by the owner (2026-12-17): no. Lucky Cards play only lucky Patterns, regular Cards only regular ones (AC-21, AC-22).*
- [x] **Q2. What makes a Card lucky?** *Resolved by the owner (2026-12-17): the step or section it is added in, not its layout (AC-8).*
- [x] **Q3. Cards saved before this spec:** *Resolved by the owner (2026-12-17): every Card that the old rule made lucky numbers is removed (AC-34).* This is a stored-data change, which the plan will raise for approval.
- [x] **Q4. FREE Cells on a regular Card other than the center:** *Resolved by the owner (2026-12-17): they never count (AC-23).*
- [x] **Q5. Name of a lucky Pattern:** *Resolved by the owner (2026-12-17): the name of the regular Pattern with the same shape; otherwise the player names it when saving the lucky Card (AC-12).*
- [x] **Q6. Lucky Patterns in the library:** *Resolved by the owner (2026-12-17): they can be created, renamed and deleted, but their shape can't be edited (AC-30 to AC-31).*
- [x] **Q7. Can a lucky Pattern be unticked?** *Resolved by the owner (2026-12-17): yes. Selected by default, can be unticked and ticked again (AC-16, AC-17).*
- [x] **Q8. Saved to the Pattern library?** *Resolved by the owner (2026-12-17): yes (AC-29 to AC-31).* The picker of a Game shows only its own lucky Patterns (AC-32).
- [x] **Q9. Resuming setup:** *Resolved by the owner (2026-12-17) as proposed: step 2 with no Cards, step 3 with regular Cards only, step 4 once there is a lucky Card (AC-33).* A player who skipped step 3 and left on step 4 reopens on step 3, one "Skip for now" away.
- [x] **Q10. Build order:** *Resolved by the owner (2026-12-17): before spec 006, so import joins both card steps.*
- [x] **Q11. Choosing a lucky Pattern in the editor:** *Owner request (2026-12-17): the lucky Card editor can start from a lucky Pattern, typing then follows its Cells in column order, and tapping a Cell outside it unchooses it; on Save the Card's shape makes a new lucky Pattern if none has it (AC-7a to AC-7d).*
- [x] **Q12. Which Patterns the editor offers:** *Resolved by the owner (2026-12-17): never the regular ones. Lucky Patterns have their own built-ins, "1", "4", "7", "=" and "+", and only those (AC-29a); the editor offers them, then the custom lucky Patterns (AC-7a).*
- [x] **Q13. Shapes of the built-in lucky Patterns:** *Resolved by the owner (2026-12-17): the shapes listed under AC-29a.* The center is FREE on all five, so it is in none of their shapes.
