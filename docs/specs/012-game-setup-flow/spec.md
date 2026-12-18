# Spec 012: Game setup flow

- **Status:** Done
- **Owner:** <human>
- **Related:** specs [001](../001-games/spec.md) (Create game, Game detail), [002](../002-cards-manual/spec.md) (Add card, Card list, Drafts), [003](../003-play/spec.md) (Play entry point, Pattern picker, resume), [005](../005-pattern-editor/spec.md) (custom Patterns, "New pattern"), [008](../008-game-card-adjustments/spec.md) (Create game at launch, Edit game), [011](../011-i18n-spanish/spec.md) (Spanish), [screen flow](../../references/ui/screen-flow.md), [glossary](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1, 2 and 4
- **Source:** client feedback, decisions taken by the owner on 2026-12-15 (see Open questions)

## Problem
Getting a Game ready takes three things: the Game itself, its Cards, and the Patterns being played. Today the app asks for them in three different places. After Create game the player lands on Game detail and must find "Add card" alone, and the Patterns are only asked for when they first open Play. The client reports that players get lost: they don't know what to do next, or they start Play before they have added all their Cards. The client wants a guided sequence of steps for every new Game, so the player always knows where they are and what comes next, and ends on a Game detail page from which they start playing.

## Goals
- Set up a new Game in a fixed sequence of steps: **1 Game** (date and nickname) → **2 Cards** → **3 Patterns**, then land on Game detail.
- Show at every step where the player is ("Step 2 of 3") and what comes next.
- Let the player skip the Cards step and add Cards later.
- If the player leaves before the end, reopen the Game at the step it stopped on.
- Make Game detail the place to start or resume playing. It shows the Game, its Cards and its chosen Patterns.
- Keep how Play works today, and how leaving and resuming it works.

## Non-goals (out of scope)
- Card import (spec 006). Its entry point will join the Cards step when 006 ships.
- Changing how the Card editor, Pattern editor, Play board, Bingo! dialog or Finish game work.
- More than one round per Game ([rounds and active patterns](../../references/bingo-rules-us-75.md#rounds-and-active-patterns-mvp)).
- A setup flow for editing an existing Game. "Edit game" (spec 008) stays a single form.
- Setup steps for finished Games.

## User stories
1. As a player creating tonight's Game, I want the app to take me through each step in order, so that I don't have to work out what to do next.
2. As a player, I want to see which step I'm on and how many are left, so that I know how close I am to playing.
3. As a player who hasn't got my cards in hand yet, I want to skip adding Cards and do it later.
4. As a player who is interrupted mid-setup, I want the Game to reopen where I left off.
5. As a player, I want a Game page that shows my Cards and Patterns with one clear "Start playing" button, so that I start the round knowing everything is ready.
6. As a player who steps out of Play, I want to come back to the same round, as I can today.

## Acceptance criteria

**Starting the flow**
- **AC-1:** Given Home is shown, when the user taps "Create game", then step 1 of the setup flow opens. It is the Create game form of spec 001 (date and nickname, same rules: AC-8 to AC-15, AC-19), with a step indicator showing "Step 1 of 3".
- **AC-2:** Given there are no active Games at launch, then step 1 opens on top of Home as in spec 008 AC-7, and cancelling it behaves as in spec 008 AC-8.
- **AC-3:** Given step 1 has a valid nickname, when the user taps "Next", then the Game is saved (spec 001 AC-10) and step 2 (Cards) opens for that Game. It replaces spec 001 AC-10's landing on Game detail.
- **AC-4:** Given step 1 for a new Game, when the user cancels or goes back, then no Game is saved and the user returns to Home (spec 001 AC-14).

**Step indicator**
- **AC-5:** Given any step of the flow is open, then it shows its number and the total ("Step N of 3") and the name of the step, and steps already done are told apart from those still to do. The indicator is read correctly by TalkBack and VoiceOver (for example "Step 2 of 3, Cards").

**Step 2: Cards**
- **AC-6:** Given step 2 is open, then it lists the Game's Cards and Drafts as Game detail does (spec 002 AC-4 to AC-7), with an empty state, and offers "Add card", which opens the Card editor as today (spec 002). After a save, discard or delete in the Card editor, the user returns to step 2 with the list updated.
- **AC-7:** Given step 2 is open, then it offers "Next", which opens step 3. "Next" is enabled whether the Game has zero, some, or only Draft Cards.
- **AC-8:** Given the Game has no Cards, then the step offers continuing without Cards, worded so the player knows they can add Cards later from the Game page (for example "Skip for now"). It goes to step 3, as "Next" does.
- **AC-9:** Given step 2 is open, when the user goes back, then step 1 opens with the Game's saved date and nickname. Changing them and tapping "Next" saves the change (the rules of spec 008 Edit game apply) and returns to step 2. Going back from step 1 here returns to Home, and the Game stays saved.

**Step 3: Patterns**
- **AC-10:** Given step 3 is open, then it shows the Pattern picker's content as a step: the built-in Patterns, then the custom ones, each with name and 5×5 preview, multi-select, and "New pattern" (spec 003 AC-5, spec 005 AC-27, AC-28). Nothing is preselected the first time (spec 003 Q2).
- **AC-11:** Given at least one Pattern is selected, when the user taps "Done", then the selection becomes the Game's active Patterns and Game detail opens for that Game. With no Pattern selected, "Done" is disabled and the step says at least one is needed.
- **AC-12:** Given step 3 is open, when the user goes back, then step 2 opens, and no active Patterns are saved.
- **AC-13:** Given the user reaches Game detail at the end of the flow, when they go back, then Home is shown. The setup steps are not shown again.

**Leaving and resuming setup**
- **AC-14:** Given the user leaves the flow at step 2 or 3 (closes it, goes back to Home, or the app is closed or killed), then the Game stays saved with any Cards added, and it is listed on Home as usual.
- **AC-15:** Given a Game has no active Patterns (its setup is not finished), when the user opens it from Home, then the setup flow reopens at step 2 if the Game has no Cards, or at step 3 if it has at least one Card or Draft. The step indicator shows the same numbering as in AC-5. *Replaced by [spec 014](../014-lucky-numbers/spec.md) AC-33: setup now has four steps, and a Game resumes at step 2 with no Card, step 3 (Lucky numbers) with regular Cards only, and step 4 (Patterns) once it has a lucky Card or Draft.*
- **AC-16:** Given a Game has at least one active Pattern, when the user opens it from Home, then Game detail opens, as today (spec 001 AC-16). Games set up before this spec shipped behave by these same rules.
- **AC-17:** Given a Game whose setup is not finished, then its row on Home looks the same as any other Game's row (spec 001 AC-2). Its setup state shows only when it is opened (AC-15).

**Game detail after setup**
- **AC-18:** Given Game detail is open, then it shows, in this order: the header (nickname and date, "Edit game" as in spec 008), a Patterns section listing the active Patterns by name with their 5×5 preview and a "Change" action, the Cards list with "Add card" (spec 002), and one primary action to play.
- **AC-19:** Given Game detail, the primary action reads "Start playing" when the Game has no Call, and "Resume" with the count of numbers called when it has (spec 003 AC-3). It is disabled with a visible reason when the Game has no valid Card (spec 003 AC-2).
- **AC-20:** Given Game detail, when the user taps "Change" in the Patterns section, then the Pattern picker opens with the current selection and "Won" marks (spec 003 AC-6 to AC-9). Confirming updates the Patterns section, and any win this causes is handled as in spec 003 AC-29.
- **AC-21:** Given Play is open, then its Patterns action stays, and works as today (spec 003 AC-6 to AC-9). Changes made there show in Game detail's Patterns section.

**Play and resume (unchanged)**
- **AC-22:** Given the user starts playing from Game detail, then Play opens directly on the board, with no Pattern picker first, because the Game already has active Patterns.
- **AC-23:** Given the user leaves Play (back button, back gesture, or close), then they return to Game detail with nothing lost and no prompt (spec 003 AC-33). Opening Play again shows the same Calls, marks, Patterns and wins (spec 003 AC-34).

**Language and offline**
- **AC-24:** Given the device language is Spanish, then every new text of this spec (step names, the step indicator, "Next", "Skip for now", "Done", "Start playing") is in Spanish, using the term table of spec 011 (Card = "cartón").
- **AC-25:** Given the device is offline and the user is not signed in, then the whole flow works as online.

## Edge cases & errors
- **Double tap on "Next" in step 1:** exactly one Game is saved (spec 001 AC-15).
- **Every Card deleted after setup:** the Game keeps its Patterns, so it still opens on Game detail (AC-16); "Start playing" is disabled with its reason (AC-19).
- **Every active Pattern removed later:** not possible. The picker needs at least one selected (spec 003 AC-5).
- **A custom Pattern that is active in an unfinished Game is deleted** (spec 005): the step 3 selection drops it, as the picker does today.
- **Process death mid-step:** the Game and any saved Card survive. The Pattern selection in step 3 is saved only on "Done", so an unconfirmed selection may be lost, and the Game reopens on step 3 (AC-15).
- **Save failure** (for example storage full) on "Next" or "Done": the user sees an error and stays on the same step with their input.
- **Delete game** (spec 009) from Game detail or by swiping its Home row works for unfinished Games too. The flow has no delete action of its own.
- **"Delete all games"** (spec 009) during setup is not reachable, because Settings is opened from Home only.

## UX notes
- **Steps:** 1 Game (Create game form), 2 Cards, 3 Patterns. Each step has the indicator (AC-5) at the top, a primary action at the bottom ("Next", or "Done" on step 3), and back in the platform's usual place. Android: back button and gesture. iOS: the navigation bar's back and the edge swipe.
- **Step 2** reuses the card list of Game detail, with "Add card" as the most visible action and "Skip for now" as a secondary one when the list is empty (AC-8).
- **Step 3** is a full screen, not a sheet. The same picker stays a sheet when it is opened from Game detail (AC-20) or Play (AC-21).
- **Game detail** gets a Patterns section and a single primary "Start playing" / "Resume" action, the most visible element on the screen (Principle 1).
- **Home row** is unchanged for an unfinished Game (AC-17).
- States to design: each step empty and filled, "Done" disabled, save error, Game detail with "Start playing" disabled.
- Longer Spanish labels must fit on small phones (spec 011).
- The [screen flow](../../references/ui/screen-flow.md) is updated in the implementation PR: Create game → Cards step → Patterns step → Game detail → Play.

## Open questions
- [x] **Q1. Opening a Game that has not finished setup:** *Resolved by the owner (2026-12-15): it reopens at its step (AC-15).* "Not finished" means the Game has no active Patterns; the step is 2 with no Cards, 3 otherwise.
- [x] **Q2. Must the Cards step have a Card?** *Resolved by the owner: no, it can be skipped (AC-7, AC-8).* Play stays disabled until there is a valid Card (AC-19).
- [x] **Q3. Where Patterns can be changed after setup:** *Resolved by the owner: on Game detail and in Play (AC-20, AC-21).*
- [x] **Q4. Build order:** *Resolved by the owner: this spec ships before spec 006, so import joins the Cards step.*
- [x] **Q5. Back from step 2:** *Resolved by the owner (2026-12-15): back reopens step 1 to edit the date and nickname (AC-9).*
- [x] **Q6. Home row for an unfinished Game:** *Resolved by the owner (2026-12-15): no change to the row (AC-17).* A "Setup: step N of 3" label was proposed and declined.
- [x] **Q7. Wording:** *Resolved by the owner (2026-12-15): "Next", "Skip for now", "Done" and "Start playing".* The Spanish is written by Claude and reviewed by the client, as in spec 011.
