# Spec 008: Game and Card adjustments

- **Status:** Done
- **Owner:** <human>
- **Related:** [spec 001](../001-games/spec.md) (Home AC-1, Create game, Game detail), [spec 002](../002-cards-manual/spec.md) (Card editor AC-12, AC-24 to AC-28, AC-32; Drafts), [spec 004](../004-game-history/spec.md) (History, the Finished game view), spec 006 (import, not written yet; it reuses the Card editor), [bingo rules: card kinds and validation](../../references/bingo-rules-us-75.md#validation-rules), [glossary: Game, FREE space, Lucky-numbers card, Draft](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 3
- **Source:** client feedback on the build of specs 001–005, 2026-12-14

## Problem
The client has played with the first build and asked for three changes to screens that already exist.
- **No way to fix a Game.** A typo in the nickname, a Game set up for the wrong hall, or the wrong date stays wrong forever. Finished Games in History stay wrong too.
- **An extra tap on an empty app.** With no Games, the first thing a player does is create one, but the app opens on an empty Home and they have to find "Create game".
- **Lucky-numbers cards are slow to type.** A lucky-numbers card has only a few numbers. Today every other Cell must be marked FREE one by one, because an empty Cell blocks Save. The client wants empty Cells to simply count as FREE.

## Goals
- Edit any Game's nickname and date, active or finished.
- Open straight on Create game when there are no active Games.
- Let a Card be saved with empty Cells, which become FREE.

## Non-goals (out of scope)
- Deleting Games, and "delete everything": a separate spec (009).
- The Play redesign (a 75-number board and a Card carousel): a separate spec (010).
- How import (spec 006) fills the editor. 006 must make sure an unreadable Cell arrives flagged, not empty, so it is never silently made FREE (see Edge cases).

## User stories
1. As a player, I want to fix a Game's nickname or date, even after it's finished, so that Home and History show it right.
2. As a player opening the app with no Games, I want to land on Create game so that I can start in one step.
3. As a player with a lucky-numbers card, I want to type only its numbers and leave the rest empty so that I don't have to mark each FREE Cell.

## Acceptance criteria
**Edit a Game**
- **AC-1:** Given Game detail is open for an active Game, then it offers "Edit game". It opens with the current nickname and date filled in.
- **AC-2:** Given the Finished game view is open, then it offers "Edit game" too. Only the nickname and date of a finished Game can be changed; its Cards, Calls and wins stay read-only (spec 004).
- **AC-3:** Given "Edit game" is open, when the user confirms a valid nickname and a date, then the Game keeps its Cards, Calls and wins, and the new trimmed nickname and the date show at once wherever the Game appears: Game detail, Home, Play's title, History, and the Finished game view. The rules of spec 001 apply: the nickname is required (AC-11), trimmed (AC-12), at most 40 characters counted as the user sees them (AC-19), with no uniqueness check (AC-13); any past or future date can be chosen with the platform date picker (AC-9).
- **AC-4:** Given "Edit game" is open, when the user cancels (Cancel, back, or a swipe down), then nothing changes. When the user confirms the same nickname and date, nothing changes.
- **AC-4a:** Given an active Game's date changes, then Home orders it by the new date (spec 001 AC-3). History keeps ordering by when Games were finished (spec 004), so a finished Game's date change does not move it there.
- **AC-5:** Given the user confirms twice quickly, then the Game is saved once.
- **AC-6:** Given saving fails, then the user sees an error, "Edit game" stays open with the input kept, and the stored Game is unchanged.

**Open on Create game**
- **AC-7:** Given there are no active Games (finished ones may exist), when the app is launched (a cold start, not a return from the background), then Create game opens on top of Home. This replaces spec 001 AC-1, which showed the empty Home first.
- **AC-8:** Given Create game opened at launch (AC-7), when the user cancels or goes back, then they see Home with its empty state, and its "Create game", History and Settings actions. Create game does not open by itself again until the next launch.
- **AC-9:** Given Create game opened at launch, when the user creates a Game, then they land on its Game detail, and back from it goes to Home, as in spec 001 AC-10 and AC-17.
- **AC-10:** Given one or more active Games exist, when the app is launched, then Home shows as before, with no Create game on top.

**Empty Cells count as FREE**
- **AC-11:** Given a Cell is empty when the Card is saved, then it is saved as FREE. When the Card is reopened, that Cell shows FREE. This replaces spec 002 AC-12, which kept empty Cells empty and blocked Save. *Changed by [spec 006](../006-card-import/spec.md) AC-29: in an import, a Cell with no number found is Missing, never FREE, until the user fills it.*
- **AC-12:** Given no Cell is flagged, and the Card has 24 numbers with the center FREE or empty, or 25 numbers, when the user taps Save, then it is saved as a standard Card. This replaces spec 002 AC-24. *Spec [014](../014-lucky-numbers/spec.md) AC-8: every Card saved from the Cards step or section is regular.*
- **AC-13:** Given no Cell is flagged, the Card has at least one number, and its layout is anything else once empty Cells count as FREE, when the user taps Save, then it is saved as a lucky-numbers Card. This replaces spec 002 AC-25. *Replaced by [spec 014](../014-lucky-numbers/spec.md) AC-8: the kind comes from where the Card is added; such Cards saved before spec 014 were removed (AC-34).*
- **AC-14:** Given the Card editor is open, then the "Lucky numbers" tag (spec 002 AC-26) follows the layout with empty Cells counted as FREE. While a Card has any empty Cell, the editor also says how many are empty and that they'll be saved as FREE (e.g. "5 empty cells will be saved as FREE"). So a standard card with a forgotten Cell never turns lucky-numbers silently. *Spec [014](../014-lucky-numbers/spec.md): the regular editor no longer shows the "Lucky numbers" tag; the empty-Cell count stays.*
- **AC-15:** Given any Cell is flagged (out of range or duplicate), or the Card has no number at all (every Cell empty or FREE), when the user taps Save, then nothing is saved and the problem is pointed out, as in spec 002 AC-27 and AC-28. Empty Cells alone never block Save. This replaces spec 002 AC-28.
- **AC-16:** Given the editor has unsaved changes, when the user leaves, then the leave prompt follows the same rule: a Card that AC-15 would refuse gets "Save as draft / Discard / Keep editing" (spec 002 AC-32), and any other Card gets "Save / Discard / Keep editing" (spec 002 AC-34). A Draft is therefore a Card with a flagged Cell or no number.
- **AC-17:** Given a Draft saved before this spec with empty Cells and no flagged Cell, when it is opened and saved, then its empty Cells become FREE and it becomes a Card, as in AC-11 to AC-13. Until then it stays a Draft, unchanged. No stored data is rewritten.

**Offline**
- **AC-18:** Given the device has no network connection, then everything in this spec works as it does online.

## Edge cases & errors
- **A forgotten number on a standard card** now saves as a lucky-numbers Card instead of blocking Save. The live tag and the empty-Cell count (AC-14) are the safeguard, along with the "Lucky numbers" tag in Game detail (spec 002 AC-7). This is the client's choice (option C) over a prompt on Save.
- **The center left empty** on an otherwise full card is FREE, so the Card is standard (AC-12).
- **Import (spec 006):** OCR must never pass an unreadable Cell as empty, because it would become FREE without the user noticing ([validation rule 5](../../references/bingo-rules-us-75.md#validation-rules)). 006 flags such Cells instead.
- **Editing a Game while Play is open on another screen:** the title follows the stored nickname the next time it shows.
- **Launch with no active Games, but finished ones:** Create game opens (AC-7). History stays one tap away on Home.

## UX notes
- **Edit game:** the Create game form reused for editing, with the title "Edit game", the nickname and date filled in, the 40-character counter, the errors of spec 001 (required, too long, save failed), Save and Cancel. It opens as Create game does: pushed on Android, a sheet on iOS. Unlike Create game, the nickname field is not focused on open. In Game detail and the Finished game view, "Edit game" sits in the top bar.
- **Launch:** on Android, Create game is pushed over Home, so back returns to Home. On iOS, it's the existing Create game sheet, shown at launch.
- **Card editor:** the empty-Cell note sits under the grid, in plain text and not as an error. Empty Cells look as they do today until saved.
- Strings use the glossary terms "game", "card", "FREE".

## Open questions
- [x] **Q1. Can finished Games be renamed?** *Resolved by the client: yes (AC-2).*
- [x] **Q2. Create game at every launch or only the first?** *Resolved by the client: every launch with no Games; Cancel goes to the Games list (AC-7, AC-8).*
- [x] **Q3. Empty Cells and lucky-numbers cards:** *Resolved by the client: option C, empty Cells are saved as FREE with no prompt (AC-11). The empty-Cell count (AC-14) is proposed as the safeguard.*
- [x] **Q4. "No Games" at launch:** *Resolved as proposed: no active Games, because Home lists only active ones (AC-7).*
- [x] **Q5. Editing the date:** *Resolved by the client: the date can be edited too (AC-1 to AC-4a).*
