# Glossary

Use these terms, in English, in code, docs, and UI strings keys. Each row shows which name to use in code and which to avoid.

| Term | Code name | Meaning |
|---|---|---|
| **Game** (es: *partida*) | `Game` | One session of bingo the user plays on a date. It is identified by a nickname, which may name the place (e.g. "Friday at St. Mary's"); there is no separate place field in the MVP. It owns a set of cards; each card belongs to exactly one game. In the MVP a game has one round. A game is either active or finished. Finished games appear in History. Don't use `Match`, `Session`, or `Partida`. |
| **Card** | `BingoCard` | One 5×5 grid of numbers under the columns B‑I‑N‑G‑O. |
| **Sheet** | `CardSheet` | One physical paper or PDF page. It may hold several cards (halls often print 3–6 per sheet). Importing one sheet can produce many cards. |
| **Cell** | `Cell` | One position on a card. It has a column, a row, a number (or FREE), and a marked state. |
| **FREE space** | `Cell.isFree` | The center cell (N column, row 3). It is always marked. |
| **Call** | `Call` | One number announced by the caller, e.g. "B‑7". In US 75-ball, the letter is implied by the number. |
| **Daub / Mark** | `mark()` | Marking a called number on a card. The app does this automatically on every card in the game. |
| **Pattern** | `WinPattern` | The shape needed to win: a line, four corners, X, blackout/coverall, and so on. A round can have several active patterns at once. Patterns are built-in or custom. |
| **Pattern editor** | `PatternEditor` | The screen where the user draws a custom pattern on a 5×5 grid and names it. |
| **Bingo** | `Win` | A card that completes the active pattern. |
| **Card editor** | `CardEditor` | The 5×5 grid screen where the user types or corrects a card's numbers, with live validation. It opens blank for manual entry and pre-filled when reviewing an import. |
| **Import** | `CardImport` | Turning a photo or PDF into one or more `BingoCard`s through OCR, parsing, user review, and save. |
| **Ground truth** | `expected.json` | The correct grid for a reference sample. Used by tests. See [bingo-cards](references/bingo-cards/README.md). |
