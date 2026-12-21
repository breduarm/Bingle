# Glossary

Use these terms, in English, in code, docs, and UI strings keys. Each row shows which name to use in code and which to avoid.

The Spanish UI uses the terms in [spec 011](specs/011-i18n-spanish/spec.md#spanish-terms-for-the-domain) (e.g. Card = *cartón*, Pattern = *modo de juego*, FREE = *LIBRE*). Keep that table and `values-es/strings.xml` in step when a term changes.

| Term | Code name | Meaning |
|---|---|---|
| **Game** (es: *partida*) | `Game` | One session of bingo the user plays on a date. It is identified by a nickname, which may name the place (e.g. "Friday at St. Mary's"); there is no separate place field in the MVP. It owns a set of cards; each card belongs to exactly one game. In the MVP a game has one round. A game is either active or finished. Finished games appear in History. Don't use `Match`, `Session`, or `Partida`. |
| **Card** | `BingoCard` | One 5×5 grid of numbers under the columns B‑I‑N‑G‑O. |
| **Sheet** | `CardSheet` | One physical paper or PDF page. It may hold several cards (halls often print 3–6 per sheet). Importing one sheet can produce many cards. |
| **Cell** | `Cell` | One position on a card. It has a column, a row, a number, FREE, empty or missing, and a marked state. |
| **Missing cell** | `Cell.Missing` | A cell an imported regular card left blank or couldn't read (spec 006). Unlike an empty cell it is never saved as FREE: the card stays a Draft until the cell gets a number or is made FREE. |
| **FREE space** | `Cell.Free` | A cell with no number: set on purpose in the editor, or an empty cell when the card is saved (spec 008). On a regular card only the FREE center counts as marked. On a lucky numbers card FREE cells are never marked. |
| **Regular card** | `CardKind.REGULAR` | A card added in the Cards step or section (spec 014). It plays the regular patterns. Its kind never comes from its layout. |
| **Lucky numbers card** | `CardKind.LUCKY_NUMBERS` | A card added in the Lucky numbers step or section (spec 014): a mini game inside the Bingo game. It plays only the lucky pattern of its shape (its numbered cells), in the same round as the regular cards. |
| **Lucky pattern** | `PatternKind.LUCKY` | A pattern only lucky numbers cards of exactly its shape can win (spec 014). Built-in: "1", "4", "7", "=", "+"; others come from lucky cards and are kept in the pattern library. |
| **Draft** | `BingoCard.isDraft` | A card kept with a flagged cell or with no number at all (spec 008). It keeps its cells as typed, empty ones included, can be finished later, and is never played until valid. Drafts saved before spec 008 may have only empty cells; saving them again makes them cards. |
| **Call** | `Call` | One number announced by the caller, e.g. "B‑7". In US 75-ball, the letter is implied by the number. |
| **Daub / Mark** | `mark()` | Marking a called number on a card. The app does this automatically on every card in the game. |
| **Pattern** | `WinPattern` | The shape needed to win: a line, four corners, X, blackout/coverall, and so on. A round can have several active patterns at once. Patterns are built-in or custom, and regular or lucky (spec 014). |
| **Pattern editor** | `PatternEditor` | The screen where the user draws a custom pattern on a 5×5 grid and names it. |
| **Bingo** | `Win` | A card that completes an active pattern. A win is stored per card and pattern, with the call that completed it; each pattern is won at most once per card, and removing that call (spec 010) removes it. |
| **Card editor** | `CardEditor` | The 5×5 grid screen where the user types or corrects a card's numbers, with live validation. It opens blank for manual entry and pre-filled when reviewing an import. |
| **Card detail** | `CardDetail` | The screen opened by tapping a card in Play's cards row: the card large with its marks and won cells, its bingos, and "Edit card" / "Delete card" (spec 013). Only from Play. |
| **Import** | `CardImport` | Turning a photo or PDF into one or more `BingoCard`s through OCR, parsing, user review, and save. |
| **Ground truth** | `expected.json` | The correct grid for a reference sample. Used by tests. See [bingo-cards](references/bingo-cards/README.md). |
