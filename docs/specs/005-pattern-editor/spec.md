# Spec 005: Pattern editor

- **Status:** Done
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Home, AC-5: the Settings entry point), [spec 002](../002-cards-manual/spec.md) (editor leave prompts AC-32 to AC-36, delete AC-42, duplicate warning AC-29), [spec 003](../003-play/spec.md) (Pattern picker AC-4 to AC-9, wins AC-24 to AC-32), [spec 004](../004-game-history/spec.md) (finished Games keep their Patterns as they were), [screen flow](../../references/ui/screen-flow.md) (Settings, Patterns, Pattern editor, "new pattern" from the Pattern picker), [bingo rules: custom patterns](../../references/bingo-rules-us-75.md#custom-patterns), [glossary: Pattern, Pattern editor, Bingo, Standard card, Lucky-numbers card](../../GLOSSARY.md), [tech debt #10](../../exec-plans/tech-debt-tracker.md) (shared Pattern name display), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 10

## Problem
Halls don't only play the four built-in Patterns (Single line, Four corners, X, Blackout). Callers announce house games like "Letter T", "Postage stamp", "Small diamond" or "Outside frame", and they change from week to week. Today the player can only pick from the four built-ins, so on a house-game round the app can't detect a Bingo: the player is back to scanning every paper Card by eye, in a noisy hall, against the caller's pace. The player needs to draw a Pattern on a 5×5 grid in a few seconds (often while the caller is already explaining it), name it, and play it in the current Game and any later one. All of this has to work offline, with no account.

## Goals
- Open Settings from Home. In 005, Settings links to Patterns.
- Show a Pattern library with the four built-in Patterns (read-only) and the user's custom Patterns.
- Create a custom Pattern by tapping Cells on a 5×5 grid and giving it a name. Edit and delete custom Patterns.
- Offer custom Patterns in the Pattern picker next to the built-ins, and create a new one from the picker without leaving Play's flow.
- Detect a Bingo on a custom Pattern exactly as on a built-in one ([custom patterns](../../references/bingo-rules-us-75.md#custom-patterns)).
- Keep custom Patterns on the device, offline, usable in any Game.

## Non-goals (out of scope)
- Custom Patterns with more than one shape (e.g. "any corner square of 4" as 4 shapes). A custom Pattern is one shape (Q1).
- Editing, hiding, reordering, or renaming the built-in Patterns.
- Sharing, importing, or exporting Patterns, and sync across devices (spec 007 and later).
- Patterns that depend on order or time (e.g. "the first 4 calls must be the corners"), or "moving" patterns.
- A preset gallery of common hall Patterns beyond the four built-ins.
- Other Settings: sign-in and logout (spec 007), theme, language, sounds.
- Undo of a Pattern delete.

## User stories
1. As a player, I want to draw the house Pattern the caller just announced, name it, and play it in tonight's Game, so the app tells me when a Card wins it.
2. As a player, I want my custom Patterns saved, so next week I can pick "Letter T" again without drawing it.
3. As a player, I want to fix a Pattern I drew wrong, or delete one the hall no longer plays, so my list stays short and correct.
4. As a player, I want to see the built-in Patterns and my own in one place, so I know what I can play.
5. As a player with no signal and no account, I want all of this to work offline.

## Acceptance criteria
**Settings and the Pattern library**
- **AC-1:** Given spec 005 is shipped, when Home is shown, then it shows a Settings entry point, with or without any Game. This replaces the Settings part of spec 001 AC-5.
- **AC-2:** Given Settings is open, then it shows a "Patterns" entry that opens the Pattern library. Back returns to Home.
- **AC-3:** Given the Pattern library is open, then it lists the four built-in Patterns first, in the order Single line, Four corners, X, Blackout. Each has its name, a small 5×5 preview, and a "Built-in" tag. Below them it lists every custom Pattern with its name and a 5×5 preview of its shape, ordered by name (alphabetical, ignoring case, in the device locale).
- **AC-4:** Given no custom Pattern exists, then below the built-ins the library shows an empty state explaining that the user can draw their own Pattern, and a "New pattern" action.
- **AC-5:** Given the library is open, then a "New pattern" action is always available and opens a blank Pattern editor.
- **AC-6:** Given a built-in Pattern in the library, then it offers no edit or delete action (Q10).
- **AC-7:** Given a custom Pattern in the library, when the user taps it, then the Pattern editor opens with its name and shape.

**Pattern editor: drawing and naming**
- **AC-8:** Given a blank Pattern editor, then it shows an empty 5×5 grid with B I N G O column headers, a name field, Save, and Cancel/back. No Cell is selected. The center Cell is drawn as FREE.
- **AC-9:** Given the editor is open, when the user taps a Cell, then it toggles between in the shape and not in it, at once, with no extra confirmation. The center (FREE) Cell can be toggled too (Q3).
- **AC-10:** Given the editor, then it shows how many Cells are in the shape and offers "Clear", which empties the grid in one tap.
- **AC-11:** Given the shape has no Cell other than the center, when the user tries to save, then nothing is saved and the user sees that a Pattern needs at least one Cell besides FREE.
- **AC-12:** Given the name is empty or only whitespace, when the user tries to save, then nothing is saved and the user sees that a name is required.
- **AC-13:** Given the name is longer than 30 characters after trimming leading and trailing whitespace, when the user tries to save, then nothing is saved and the user sees the 30-character limit. Exactly 30 characters is accepted. Characters are counted as the user sees them, the same way on both platforms (as in spec 001 AC-19) (Q4).
- **AC-14:** Given the trimmed name matches the name of another Pattern, built-in (as shown in the app's language) or custom, ignoring case, when the user tries to save, then nothing is saved and the user sees that the name is already used. Saving a Pattern under its own current name is allowed.
- **AC-15:** Given the shape has exactly the same Cells as one shape of another Pattern (for example, all four corners, or all 25 Cells), when the user saves, then they are told which Pattern it matches and can choose "Save anyway" or "Keep editing". Saving is not blocked (Q7).
- **AC-16:** Given the name and shape are valid, when the user taps Save, then the Pattern is saved with the trimmed name, the user returns to where they opened the editor from, and the Pattern appears in the library in its sorted place (AC-3).
- **AC-17:** Given the user taps Save twice quickly (double tap), then the Pattern is saved exactly once.

**Leaving the editor**
- **AC-18:** Given the editor has unsaved changes and the Pattern could be saved, when the user leaves (back button, back gesture, close, or Cancel), then they are asked to choose "Save", "Discard", or "Keep editing". "Save" behaves as tapping Save (AC-11 to AC-17).
- **AC-19:** Given the editor has unsaved changes and the Pattern cannot be saved (AC-11 to AC-14), when the user leaves, then they are asked to choose "Discard" or "Keep editing". There are no Draft Patterns (Q9).
- **AC-20:** Given the prompt in AC-18 or AC-19, when the user chooses "Discard", then nothing is saved or changed. When the user chooses "Keep editing", they stay in the editor with the shape and name unchanged.
- **AC-21:** Given the editor has no unsaved changes, when the user leaves, then no prompt is shown and nothing is saved or changed.

**Edit and delete**
- **AC-22:** Given an existing custom Pattern is open in the editor, when the user changes its name or shape and saves, then the library, the Pattern picker, and every active Game show the new name and shape. Finished Games still show it as it was when they were finished (spec 004).
- **AC-23:** Given an existing custom Pattern whose shape changed is active in a Game that has Calls, when the user next opens Play for that Game, then its wins are re-checked against the new shape, like a Card edit after Calls (spec 003 AC-31, AC-32). A win that no longer holds is removed, and the Pattern is open again if it has no other win. A Card that now completes the open Pattern is announced at once, with the latest Call as its winning Call (Q5).
- **AC-24:** Given an existing custom Pattern is open in the editor, when the user taps Delete, then they are asked to confirm. If the Pattern is active in any unfinished Game, the prompt says in how many. On confirm, the Pattern is removed from the library and the picker, and the user returns to the library. On cancel, nothing changes. Delete is not offered for a new, unsaved Pattern.
- **AC-25:** Given a deleted custom Pattern was active in an unfinished Game, then it is no longer active there, and no win is announced for it from then on. Wins it already had in that Game are kept and still show its name and winning Cells (Q6). Given that Game then has no active Pattern left, the next time Play opens, the Pattern picker opens first (spec 003 AC-4).
- **AC-26:** Given a finished Game had a win on a custom Pattern that was later edited or deleted, then the Finished game view still shows the Pattern's name, its shape, and the win as they were when the Game was finished (spec 004).

**Playing custom Patterns**
- **AC-27:** Given one or more custom Patterns exist, when the Pattern picker is open, then it lists the built-ins first (spec 003 AC-5), then the custom Patterns in the order of AC-3, each with its name and a 5×5 preview. They can be selected exactly like built-ins.
- **AC-28:** Given the Pattern picker is open, then it shows a "New pattern" action. It opens a blank Pattern editor. After a save, the user returns to the picker with the new Pattern added and already selected, and the picker's other selections unchanged. After a cancel or discard, the user returns to the picker with its selection unchanged (Q8).
- **AC-29:** Given a custom Pattern is active, then a Card wins it under exactly the rules of the built-ins (spec 003 AC-24 to AC-29). On a standard Card the FREE center counts as marked, whether or not it is part of the shape. On a lucky-numbers Card, a shape that includes a FREE Cell can never be completed on that Card. *For lucky numbers Cards, replaced by [spec 014](../014-lucky-numbers/spec.md) AC-21, AC-22: they never win regular Patterns.*
- **AC-30:** Given a custom Pattern is shown anywhere in the app (the library, the picker, Play's active Patterns, the Bingo! dialog, the Finished game view), then it is shown by its name and, where the screen shows shapes, by its shape, the same way on Android and iOS.

**Persistence, offline, and performance**
- **AC-31:** Given custom Patterns were saved, when the app is closed and relaunched, then the library and the picker show the same Patterns with the same names and shapes, and active Games still have them active.
- **AC-32:** Given the device has no network connection and the user is not signed in, when the user creates, edits, deletes, or plays custom Patterns, then every action in this spec works as it does online.
- **AC-33:** Given 50 custom Patterns, when the user opens the library or the Pattern picker and scrolls, then it appears with no noticeable delay and scrolls smoothly. In the editor, a Cell tap shows at once.

## Edge cases & errors
- **The center Cell:** it is FREE on a standard Card and always counts as marked there, so a shape of only the center is meaningless (AC-11). A shape that includes the center behaves differently on a lucky-numbers Card, where the center may hold a number (AC-29).
- **A full grid** has the same shape as Blackout (AC-15). **A shape with the same Cells as one of Single line's 12 lines** matches Single line (AC-15).
- **Renaming to a name that differs only in case** from its own current name (e.g. "letter t" → "Letter T") is allowed (AC-14).
- **Leading/trailing whitespace** in the name is trimmed. Inner spaces are kept as typed.
- **The built-in names** are compared as shown in the app's current language (AC-14). A custom Pattern named in another language may later match a built-in name if the language changes. Both stay usable, and the library tells them apart by the "Built-in" tag.
- **Editing a Pattern while a Game is in Play:** the Pattern editor is reached from Settings or from the picker. The change takes effect in that Game the next time Play shows (AC-23).
- **A deleted Pattern that was the only one active** (AC-25): Play can't accept a Call until a Pattern is chosen again.
- **Save or delete failure** (for example, the device storage is full): the user sees an error and stays in the editor with the shape and name kept. The library, the picker, and every Game are unchanged. No partial Pattern appears.
- **Process death in the editor:** unsaved input does not need to be restored (as in spec 002).
- **A Game started before 005 shipped** keeps its active built-in Patterns and wins unchanged.

## UX notes
- **Home:** a Settings entry point in the top bar next to History (AC-1).
- **Settings:** a short list. In 005 it has only "Patterns" (and may show the app version). Spec 007 adds sign-in here.
- **Pattern library:** a "Built-in" section, then "My patterns" (or the empty state of AC-4), and a "New pattern" action. States: content, empty custom list, a load error.
- **Pattern editor:** the grid is the main control and must be fast: big Cells (at least 48dp), one tap per Cell, no long-press or drag needed ([Principle 1](../../PRINCIPLES.md)). Selected Cells must not rely on color alone (e.g. filled plus a check or dot). The center shows "FREE". Header: name field, Cell count, Clear. Actions: Save, Cancel/back, Delete (existing Patterns only). States: blank, editing, the inline errors (AC-11 to AC-14), the same-shape notice (AC-15), the leave prompts (AC-18, AC-19), the delete confirmation (AC-24), and a save/delete error. Unlike the Card editor, the name keyboard should not open first: the user draws, then names.
- **Pattern picker:** adds the custom section and "New pattern" (AC-27, AC-28). The picker stays a sheet over Play. The editor opens on top of it (a full-screen cover or pushed screen, as fits each platform) and returns to it.
- **Accessibility** ([compose standards](../../standards/compose.md)): each editor Cell is read as its column letter, row, and state (e.g. "B, row 1, in pattern"). FREE is read as "Free space". Each preview is read as the Pattern name and its Cell count.
- **Shared names:** every screen that shows a Pattern name (Play, Bingo!, History, Finished game) must show custom names. That's the trigger for [tech debt #10](../../exec-plans/tech-debt-tracker.md) (moving the Pattern name and date helpers into the design system on both platforms). The plan covers it.
- UI string keys use the glossary terms "pattern", "settings", "card", and "bingo".
- No wireframes exist yet. Add them as `docs/references/ui/patterns-<screen>.png`.

## Open questions
Each had a proposed answer, already reflected in the acceptance criteria. All were resolved as proposed on 2026-12-14.
- [x] **Q1. One shape per custom Pattern?** *Resolved as proposed: yes.* The [bingo rules](../../references/bingo-rules-us-75.md#custom-patterns) say the editor makes one shape, and nearly every house game is one fixed picture. Alternative: let a Pattern hold several shapes ("any of these").
- [x] **Q2. Where the editor is reached from:** *Resolved as proposed: the Pattern library (from Settings) and "New pattern" in the Pattern picker (AC-5, AC-28), as in the screen flow.* Editing an existing Pattern happens only from the library.
- [x] **Q3. The center Cell in the editor:** *Resolved as proposed: it can be toggled like any other Cell (AC-9), but a shape needs at least one Cell besides it (AC-11).* On standard Cards it changes nothing. On lucky-numbers Cards it means the center number must be called. Alternative: the center is always in the shape and can't be toggled. That would make shapes with the center impossible to win on lucky-numbers Cards whose center is FREE.
- [x] **Q4. Name rules:** *Resolved as proposed: required, at most 30 characters after trimming, unique ignoring case across built-in and custom Patterns (AC-12 to AC-14).* 30 keeps names readable in the Bingo! dialog and the picker. Alternative: 40, like Game nicknames.
- [x] **Q5. Editing a Pattern that's in use:** *Resolved as proposed: allowed. Active Games use the new shape, and their wins are re-checked the next time Play opens (AC-23). Finished Games keep the old one (AC-26).* Alternative: lock the shape (allow only renaming) while the Pattern is active in any unfinished Game.
- [x] **Q6. Deleting a Pattern that's in use:** *Resolved as proposed: allowed, with a confirmation that says in how many unfinished Games it is active (AC-24). Wins it already had are kept (AC-25), like removing a won Pattern in spec 003 AC-9.* Alternative: block delete while it's active in any unfinished Game.
- [x] **Q7. A shape identical to another Pattern's:** *Resolved as proposed: warn and allow "Save anyway" (AC-15), like the duplicate-Card warning in spec 002 AC-29.* Alternative: block it, or say nothing.
- [x] **Q8. "New pattern" from the picker:** *Resolved as proposed: yes. The new Pattern comes back selected (AC-28), because the player is drawing it to play it now.* Alternative: return it unselected.
- [x] **Q9. Draft Patterns:** *Resolved as proposed: none. A Pattern is either valid and saved, or discarded (AC-19).* A drawing takes seconds, so redrawing it costs less than a Draft state in every list.
- [x] **Q10. Built-in Patterns in the library:** *Resolved as proposed: shown with a preview and a "Built-in" tag, not editable, not deletable, and not tappable (AC-3, AC-6).* Alternatives: tapping one shows all its shapes read-only (e.g. Single line's 12 lines), or offers "Duplicate as custom".
- [x] **Q11. Order of custom Patterns:** *Resolved as proposed: alphabetical (AC-3), so a Pattern is easy to find in the picker during a Game.* Alternative: newest first, or most recently used first.
