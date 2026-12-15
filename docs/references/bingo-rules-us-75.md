# US 75-Ball Bingo — Domain Rules

This is the reference for parsers, validators, and win detection. If code disagrees with this file, the code is wrong. To change the rules, change this file in a PR first.

## Card layout
- 5 columns headed **B I N G O**, 5 rows, 25 cells in total.
- On a standard printed card, the center cell (column N, row 3) is **FREE**. It is always marked and has no number, so the card has **24 numbers**. See [card kinds](#card-kinds) for the other layouts.

| Column | Allowed range | Numbers on a standard card |
|---|---|---|
| B | 1–15 | 5 |
| I | 16–30 | 5 |
| N | 31–45 | 4 + FREE |
| G | 46–60 | 5 |
| O | 61–75 | 5 |

## Card kinds
Each cell holds a **number**, is **FREE**, or is **empty**. While a card is being edited, empty and FREE are different. When it is saved, every empty cell becomes FREE ([spec 008](../specs/008-game-card-adjustments/spec.md)), so a lucky-numbers card needs only its numbers typed.

| Kind | Layout | FREE cells |
|---|---|---|
| **Standard** | 24 numbers with the center FREE, **or** all 25 cells numbered | The center FREE (when present) is always marked |
| **Lucky-numbers** | Any other complete layout: any cell, the center included, may be a number or FREE, with at least one number | FREE cells are **never** marked |

- The kind is derived from the layout, not chosen by the user.
- Both kinds can be played in the same round. Each card is checked with its own kind's rule.
- A card kept with a **flagged** cell or with **no number** is a **draft**. (Before spec 008 an empty cell also made a draft; such old drafts become cards when saved again.) A draft can be saved and finished later, but it is never used for marking or win detection until it is valid.

## Validation rules
Use these when parsing and when the user edits a card.
1. Every number is in its column's range. This applies to both card kinds.
2. There are no duplicates within a card.
3. Every cell holds a number or is FREE: no cell is empty once saved, because saving makes empty cells FREE (spec 008). The layout makes the card standard or lucky-numbers (see [card kinds](#card-kinds)), and a lucky-numbers card has at least one number. A card that breaks rules 1–3 can only be kept as a draft.
4. Order within a column is **not** guaranteed. Many printed cards sort columns ascending, but never rely on that.
5. If a parsed card breaks any rule, it is **not** silently fixed. The cells involved are flagged for the user to review.

## Calls
- Numbers run from 1 to 75. The letter comes from the range (e.g. 7 → B, 52 → G).
- A number can be called only once per game. On the board (spec 010), tapping a called number removes that call instead, wherever it is in the order, in case of a mis-tap.

## Win patterns (MVP)
These are the built-in patterns. Users can add their own (see [custom patterns](#custom-patterns)).

| Pattern | Rule |
|---|---|
| Single line | Any full row, column, or one of the two diagonals (a standard card's FREE center counts as marked) |
| Four corners | The four corner cells |
| X | Both diagonals together: 9 cells, FREE included |
| Blackout / Coverall | All 25 cells |

**On a lucky-numbers card**, FREE cells are never marked. A shape is won only when every cell in it holds a number and all of those numbers have been called. For example, a card with one number can never win Single line, Four corners, X or Blackout. It can only win a shape made entirely of its numbered cells. Blackout is possible only on a standard card.

## Rounds and active patterns (MVP)
- A game has exactly **one round** in the MVP.
- Before or during play, the user selects **one or more** active patterns for the round, e.g. only Blackout, or Single line + X + Blackout.
- When a card completes any active pattern, that is a bingo for that pattern. Play continues so the remaining active patterns can still be won.
- A card that completes several active patterns with one call counts as a bingo for each of them.

## Custom patterns
- Patterns are **data**, not hard-coded. A pattern is a name plus one or more 5×5 shapes (sets of cells). A card wins the pattern when every cell of **any one** of its shapes is marked. For example, Single line is 12 shapes (5 rows, 5 columns, 2 diagonals), and X is 1 shape.
- Built-in patterns are defined the same way. They cannot be edited or deleted.
- In the pattern editor, the user taps cells on a 5×5 grid to make one shape, and names it. On a standard card, the FREE center always counts as marked, whether or not it is part of the shape. On a lucky-numbers card, FREE cells never count (see [win patterns](#win-patterns-mvp)).
- A custom pattern needs a unique name and at least one cell besides FREE.
- Custom patterns are stored on the device and can be used in any game.

## Physical-card realities the parser must handle
- Sheets with several cards (often 3, 4, or 6 per page), sometimes with serial numbers or hall branding.
- The BINGO header letters may be missing, stylised, or coloured.
- Glare, perspective skew, creases, and dauber ink on cards that have already been played.
- PDFs from online hall stores. These are often vector text, so text can be extracted without OCR.
