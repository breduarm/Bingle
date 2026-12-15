# Spec 001: Games

- **Status:** Done
- **Owner:** <human>
- **Related:** [screen flow](../../references/ui/screen-flow.md) (Home, Create game, Game detail), [glossary: Game](../../GLOSSARY.md), [PRINCIPLES](../../PRINCIPLES.md) 1 and 2, [ADR-0004](../../adr/0004-room-kmp-local-db.md)

## Problem
A player goes to a bingo hall on a given night with a stack of paper cards. Before the app can mark anything, it needs a place to hold that night's cards. Today there is nothing in the app: no way to say "this is Friday at St. Mary's", and nothing to come back to. The player needs to create a Game in a few seconds at the table, see it on Home, and open it, all without a network.

## Goals
- Create a Game from a date and a nickname.
- Show active Games on Home, newest first, with an empty state when there are none.
- Open a Game from Home into its Game detail screen.
- Keep Games on the device, so they survive app restarts and need no network or account.

## Non-goals (out of scope)
- Adding, editing, or deleting Cards, and the card list in Game detail: spec 002. The "Add card" entry point in Game detail is not shown until 002 ships.
- Playing a Game (Calls, marking, Patterns, Bingo): spec 003. The "Play" entry point in Game detail is not shown until 003 ships. The pattern picker and custom patterns: specs 003 and 005.
- Finishing a Game, History, and the finished-game view: spec 004. In 001 every Game is active. The History entry point on Home is hidden until 004 ships.
- The Settings screen: spec 005, whose AC-1 adds the Settings entry point on Home. Sign-in and sync: spec 007.
- Import of Sheets: spec 006.
- Editing or deleting a Game. Deferred to a later spec; tracked in the [tech debt tracker](../../exec-plans/tech-debt-tracker.md). *(Editing the nickname and date: [spec 008](../008-game-card-adjustments/spec.md). Deleting: spec 009.)*
- A separate "place" field. In the MVP the place, if any, is part of the nickname (e.g. "Friday at St. Mary's").

## User stories
1. As a player arriving at the hall, I want to create a Game for tonight with a nickname so that my Cards for this session have a home.
2. As a player, I want to see my active Games on Home, newest first, so that I can find tonight's Game quickly.
3. As a player, I want to open a Game from Home so that I can get to its Cards and to play.
4. As a player with no signal in the hall, I want all of this to work offline.

## Acceptance criteria
**Home**
- **AC-1:** Given there are no Games, when the user opens the app, then Home shows an empty state that explains there are no Games yet and offers a "Create game" action. *(Since [spec 008](../008-game-card-adjustments/spec.md) AC-7, a cold launch with no active Games opens Create game over this empty Home.)*
- **AC-2:** Given one or more active Games exist, when Home is shown, then each Game is listed as one row showing its nickname and its date.
- **AC-3:** Given several active Games, when Home is shown, then they are ordered by Game date, newest date first; Games with the same date are ordered by creation, the most recently created first.
- **AC-4:** Given Home is shown, then it has a "Create game" action that opens Create game, whether or not Games exist.
- **AC-5:** Given only spec 001 is shipped (specs 004 and 005 are not), when Home is shown, then it shows no History entry point and no Settings entry point. Each appears when its spec ships. *(History shipped with spec 004, whose AC-8 replaces the History part of this criterion. Settings shipped with spec 005, whose AC-1 replaces the Settings part.)*
- **AC-6:** Given the app is closed and relaunched, when Home is shown, then every Game created before is still listed with the same nickname and date.
- **AC-7:** Given the device has no network connection and the user is not signed in, when the user creates, lists, or opens Games, then every action in this spec works as it does online.

**Create game**
- **AC-8:** Given the user opens Create game, then the date is pre-filled with today's date on the device, and the nickname is empty.
- **AC-9:** Given Create game is open, when the user changes the date with the platform date picker, then the chosen date is shown in the device's locale format. Any past or future date can be chosen, with no limit.
- **AC-10:** Given a nickname that is valid (see AC-11 and AC-19), when the user confirms, then a Game is saved with that date and the trimmed nickname, and the user lands on that Game's Game detail screen.
- **AC-11:** Given the nickname is empty or contains only whitespace, when the user tries to confirm, then no Game is saved and the user sees that a nickname is required.
- **AC-12:** Given the nickname has leading or trailing whitespace, when the Game is saved, then the stored nickname has that whitespace removed.
- **AC-13:** Given a Game already exists with the same nickname and/or the same date, when the user creates another one, then it is saved as a separate Game with no warning, and both appear on Home. Any number of active Games may exist at once, and creating one never prompts about the others.
- **AC-14:** Given Create game has unsaved input, when the user cancels or goes back (back button, back gesture, or close), then no Game is saved and the user returns to Home with the list unchanged.
- **AC-15:** Given the user confirms twice quickly (double tap), then exactly one Game is saved.

**Game detail**
- **AC-16:** Given Home lists a Game, when the user taps its row, then Game detail opens for that Game and shows its nickname and date.
- **AC-17:** Given Game detail is open, when the user goes back, then Home is shown with the same list and order.
- **AC-18:** Given a newly created Game and only spec 001 shipped, when Game detail opens, then it shows the header (nickname and date) and an empty state for Cards, and it shows no "Add card" and no "Play" entry point. Those appear when specs 002 and 003 ship.

**Nickname length**
- **AC-19:** Given the user enters a nickname longer than 40 characters after trimming leading and trailing whitespace, when they try to confirm, then no Game with a nickname over 40 characters is saved, and the user sees that the limit is 40 characters. A nickname of exactly 40 characters after trimming is accepted. Characters are counted as the user sees them: one emoji or one accented letter counts as one character, and Android and iOS count the same nickname identically.

## Edge cases & errors
- **Past and future dates:** a player may log a Game after the fact or set one up ahead. Both are allowed, with no limit (AC-9).
- **Long nicknames:** the limit is 40 characters after trimming (AC-19). Rows on Home must not break the layout with a 40-character nickname (truncate with an ellipsis if needed).
- **Emoji and non-Latin text** in the nickname are accepted as typed and shown unchanged.
- **Date at midnight / time zone change:** the Game date is a calendar date, not a time. It does not shift when the device time zone changes. "Today" in AC-8 is today in the device's current time zone.
- **Save failure** (for example, the device storage is full): the user sees an error, stays on Create game with their input kept, and no partial Game appears on Home.
- **Process death during Create game:** whether unsaved input is restored is not required by this spec.

## UX notes
- **Home:** states are empty (AC-1) and list (AC-2, AC-3). Loading from the device should be near-instant; if a loading state is shown it must not flash for a fast load. Entry points in 001: Create game and a tap on a Game row. History and Settings came with 004 and 005 (AC-5).
- **Create game:** date field with the platform-native date picker, a nickname text field, Confirm, and Cancel/back. The nickname field gets focus on open, so the fastest path is: open, type, confirm ([Principle 1](../../PRINCIPLES.md)). Error states for an empty nickname (AC-11), a nickname over 40 characters (AC-19), and a save failure.
- **Game detail:** header with nickname and date, and an empty Cards state. No "Add card" or "Play" until 002 and 003 (AC-18).
- Dates are shown in the device locale (for example, "Dec 12, 2026" in en-US). UI string keys use the glossary term "game", never "match" or "session".
- No wireframes exist yet. Add them as `docs/references/ui/games-<screen>.png`.

## Open questions
None. Q1–Q11 are resolved and reflected in the acceptance criteria.
