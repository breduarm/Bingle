# US 75-Ball Bingo — Domain Rules

This is the reference for parsers, validators, and win detection. If code disagrees with this file, the code is wrong. To change the rules, change this file in a PR first.

## Card layout
- 5 columns headed **B I N G O**, 5 rows, 25 cells in total.
- The center cell (column N, row 3) is **FREE**. It is always marked and has no number.
- So a card has **24 numbers**.

| Column | Allowed range | Numbers on card |
|---|---|---|
| B | 1–15 | 5 |
| I | 16–30 | 5 |
| N | 31–45 | 4 + FREE |
| G | 46–60 | 5 |
| O | 61–75 | 5 |

## Validation rules
Use these when parsing and when the user edits a card.
1. Every number is in its column's range.
2. There are no duplicates within a card.
3. The center cell is FREE, and every other cell holds a number.
4. Order within a column is **not** guaranteed. Many printed cards sort columns ascending, but never rely on that.
5. If a parsed card breaks any rule, it is **not** silently fixed. The cells involved are flagged for the user to review.

## Calls
- Numbers run from 1 to 75. The letter comes from the range (e.g. 7 → B, 52 → G).
- A number can be called only once per game. Entering a duplicate gives a warning and is not marked twice.
- The user can undo the last call, in case of a mistyped number.

## Win patterns (MVP)
These are the built-in patterns. Users can add their own (see [custom patterns](#custom-patterns)).

| Pattern | Rule |
|---|---|
| Single line | Any full row, column, or one of the two diagonals (FREE counts as marked) |
| Four corners | The four corner cells |
| X | Both diagonals together: 9 cells, FREE included |
| Blackout / Coverall | All 25 cells |

## Rounds and active patterns (MVP)
- A game has exactly **one round** in the MVP.
- Before or during play, the user selects **one or more** active patterns for the round, e.g. only Blackout, or Single line + X + Blackout.
- When a card completes any active pattern, that is a bingo for that pattern. Play continues so the remaining active patterns can still be won.
- A card that completes several active patterns with one call counts as a bingo for each of them.

## Custom patterns
- Patterns are **data**, not hard-coded. A pattern is a name plus one or more 5×5 shapes (sets of cells). A card wins the pattern when every cell of **any one** of its shapes is marked. For example, Single line is 12 shapes (5 rows, 5 columns, 2 diagonals), and X is 1 shape.
- Built-in patterns are defined the same way. They cannot be edited or deleted.
- In the pattern editor, the user taps cells on a 5×5 grid to make one shape, and names it. The FREE center always counts as marked, whether or not it is part of the shape.
- A custom pattern needs a unique name and at least one cell besides FREE.
- Custom patterns are stored on the device and can be used in any game.

## Physical-card realities the parser must handle
- Sheets with several cards (often 3, 4, or 6 per page), sometimes with serial numbers or hall branding.
- The BINGO header letters may be missing, stylised, or coloured.
- Glare, perspective skew, creases, and dauber ink on cards that have already been played.
- PDFs from online hall stores. These are often vector text, so text can be extracted without OCR.
