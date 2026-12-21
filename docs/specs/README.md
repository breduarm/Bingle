# Product Specs

Each feature has one folder, `NNN-<name>/`, which holds three files:

| File | Written by | Approved by | Contains |
|---|---|---|---|
| `spec.md` | Human, or agent draft (`spec-writer`) | Human | What and why: user stories, acceptance criteria, edge cases, out of scope |
| `plan.md` | Agent (plan mode) | Human | How: modules, interfaces, data model, test strategy, risks |
| `tasks.md` | Agent | — | An ordered checklist that the agent ticks off while implementing |

Templates for all three are in [`_template/`](_template/). The full lifecycle is described in [agentic workflow](../workflow/agentic-workflow.md).

## Index

| # | Feature | Status | Depends on |
|---|---|---|---|
| [001](001-games/spec.md) | games: create a game (date + nickname), list games on home | Done | code skeleton |
| [002](002-cards-manual/spec.md) | cards-manual: type a card into a blank 5×5 card editor with live validation; edit and delete cards | Done | 001 |
| [003](003-play/spec.md) | play: enter a called number, auto-mark all cards, detect bingo | Done | 002 |
| [004](004-game-history/spec.md) | game-history: finish a game; list finished games; read-only finished-game view | Done | 003 |
| [005](005-pattern-editor/spec.md) | pattern-editor: settings entry, pattern library; create, edit, and delete custom patterns | Done | 003 |
| [008](008-game-card-adjustments/spec.md) | game-card-adjustments (client feedback): edit a game's nickname and date; open on Create game when there are none; empty cells saved as FREE | Done | 002, 004 |
| [009](009-delete-games/spec.md) | delete-games (client feedback): delete any Game, active, in Play, or finished, from its screen or by swiping its row; delete all games from Settings | Done | 004, 005 |
| [010](010-play-board/spec.md) | play-board (client feedback): call a number by tapping it on a board of all 75; the Cards in a horizontal row below | Done | 003 |
| [011](011-i18n-spanish/spec.md) | i18n-spanish (client feedback): the app in neutral Latin American Spanish when the device language is Spanish, English otherwise, on Android and iOS | Done | 001–010 |
| [012](012-game-setup-flow/spec.md) | game-setup-flow (client feedback): new Games are set up in steps (Game → Cards, skippable → Patterns) and end on Game detail, which starts or resumes Play; an unfinished setup reopens at its step | Done | 001–005, 008 |
| [013](013-play-round-polish/spec.md) | play-round-polish (client feedback): the Patterns sheet saves on each tap; Card detail from the Cards row with Edit and Delete; a gold, sparkling glow on won Cells | Done | 003, 010, 012 |
| [014](014-lucky-numbers/spec.md) | lucky-numbers (client feedback): lucky Cards are a mini game, added in their own setup step; each brings a lucky Pattern that only lucky Cards can win, shown under "Lucky numbers" | Done | 003, 005, 012, 013 |
| [006](006-card-import/spec.md) | card-import (client feedback): camera, photo or PDF → on-device OCR → every card found, regular or lucky by shape match, on one review screen → "Save all" | In progress | 002, 008, 012, 014, card samples |
| 007 | auth (optional): email, Google, and Facebook sign-up; login; logout | Not started | ADR-0007 |

Specs are numbered in build order: 001 → 007. Manual cards come before play and import, so the app can be played end to end without OCR, and the importer's review step reuses the same card editor. History and the pattern editor are small and fully offline, so they come before import, which carries the most risk (OCR on real cards). Auth is optional and comes last. Specs 008 to 011 come from client feedback on the first build and are built before 006: 006 reuses the Card editor that 008 changes, and 011 translates every screen of 001–010, so import's new screens are written in both languages from the start. Spec 012 also comes from client feedback and is built before 006, so import joins its Cards step. Specs 013 and 014 also come from client feedback and are built before 006. The agreed screens and navigation are in [screen flow](../references/ui/screen-flow.md).

Status values: `Not started` → `Draft` → `Approved` → `In progress` → `Done`.
