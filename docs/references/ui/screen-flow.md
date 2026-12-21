# Screen Flow (Target)

This page lists the screens the app is planned to have and how the user moves between them. It is the shared product picture that the specs build on. No screen is built yet. Each spec's own `spec.md` is authoritative for the details of its screens. If a spec changes a screen or its navigation, update this page in the same PR.

Agreed 2026-12-12.

## Screens
| Spec | Feature | Screen | Purpose |
|---|---|---|---|
| 001 | Games | Home | Active games, newest first, with an empty state. Entry points to History (since spec 004, AC-8) and Settings (since spec 005, AC-1). Swiping a row reveals "Delete", which deletes it at once (spec 009). A tap opens a game with no active pattern at its setup step, with the earlier steps under it (spec 012). |
| 001, 012 | Games | Create game (setup step 1) | Pick a date and a nickname, then "Next". The first of four setup steps (spec 012, spec 014), with a "Step 1 of 4" indicator; back from step 2 reopens it with the saved values. Opens by itself over Home at launch when there are no active games (spec 008). The same form edits a game's nickname and date ("Edit game", spec 008) from Game detail and Finished game. |
| 012 | Cards | Add your cards (setup step 2) | The game's cards, the "Add card" menu (spec 006), and "Next", or "Skip for now" while there are none. |
| 014 | Cards | Lucky numbers (setup step 3) | The game's lucky cards, each with the shape it plays, "Add lucky card", and "Next", or "Skip for now" while there are none. |
| 012, 014 | Play | Choose patterns (setup step 4) | The pattern picker as a full screen, with the game's lucky patterns already ticked under "Lucky numbers"; "Done" saves and opens Game detail, with Home under it. |
| 001 | Games | Game detail | The game's active patterns with "Change" (spec 012), lucky ones grouped under "Lucky numbers" (spec 014), then its cards (a card belongs to exactly one game), its lucky cards with "Add lucky card" (spec 014), with "Add card" and "Start playing" / "Resume" in a bar at the bottom. Its ⋮ menu deletes the game (spec 009); then back to Home. |
| 002, 006 | Cards | Add card | A menu on "Add card" and "Add lucky card" (setup steps 2 and 3, Game detail): "Enter manually" opens the Card editor of that section's kind; "Camera", "Photos" and "PDF file" start an import (spec 006 AC-1). |
| 006 | Cards | Import | Over the screen it started from (a full-screen cover on iOS): reading with "Page x of y" and the cards found so far, then "Confirm import": every card found, regular and lucky in two sections, each with a small grid beside the printed part it was read from and its flags in words; a tap opens it in the Card editor's review mode, ⋮ moves it to the other kind or removes it, "Save all" saves them and returns with a message. "Can't read" and "No cards found" offer "Try again", which returns. |
| 002 | Cards | Card editor | 5×5 grid with live validation ([bingo rules](../bingo-rules-us-75.md)). Opens blank for manual entry, and pre-filled for import review. Also used to edit or delete an existing card. For a lucky card (spec 014) it offers a lucky pattern whose cells typing follows, shows the card's shape, and asks a name when that shape is new. |
| 003, 010 | Play | Play | Tap the number the caller calls on the 75-number board; tap it again to remove that call (spec 010). Every card in the game is marked automatically. A strip shows the latest call, the count and All calls; the cards sit in one horizontal row at the bottom. |
| 003 | Play | Pattern picker | Select one or more active patterns for the round, from the built-in ones (single line, four corners, X, blackout) and any custom ones, then the game's lucky patterns under "Lucky numbers" (spec 014). A sheet over Play, opened from Play's "Patterns" action, and over Game detail from "Change" (spec 012): each tick saves at once and "Close" hides it, keeping at least one pattern (spec 013). Full screen as setup step 4, which keeps "Done". |
| 013 | Play | Card detail | Opened by tapping a card in Play's cards row: the card large, with its marks and won cells, its bingos, "Edit card" (the Card editor; saving returns here) and "Delete card" (asks first). Back returns to Play. A bingo still shows over it. |
| 003 | Play | Bingo! | Shows which card won and with which pattern; the won cells glow gold, as they do in the cards row and Card detail (spec 013), and hold still when the system asks for less motion. Play continues for the patterns not yet won. A modal (a dialog on Android, a full-screen cover on iOS) that only "Keep playing" closes. A pattern change that completes a pattern is announced where it was made: on Play, or on Game detail (spec 012). |
| 004 | History | Finish game | An action on Play that ends the game. It leaves Home and moves to History. |
| 004 | History | History | Finished games, newest first. Stored on the device and needs no account. Swiping a row reveals "Delete", which deletes it at once (spec 009). |
| 004 | History | Finished game | Read-only view: the cards, the calls in order, and the wins (card, pattern, winning call). Its ⋮ menu deletes the game (spec 009); then back to History. |
| 005 | Patterns | Settings | Opened from Home. Links to Patterns. A "Data" section with "Delete all games" shows from two Games (spec 009). Spec 007 adds optional sign-in and logout here. |
| 005, 014 | Patterns | Patterns | The pattern library: built-in patterns (read-only) and custom ones, then "Lucky numbers": the built-in lucky patterns, custom lucky ones and "New lucky pattern". |
| 005 | Patterns | Pattern editor | Create or edit a custom pattern by tapping cells on a 5×5 grid, then give it a name. A saved lucky pattern can only be renamed or deleted (spec 014). |
| 006 | Import | Import source | Camera, photo library, or PDF. |
| 006 | Import | Capture / pickers | Platform-native camera and file pickers. |
| 006 | Import | Processing | OCR and parsing. One sheet can give several cards, and each one opens in the card editor for review ([Principle 3](../../PRINCIPLES.md)). |
| 007 | Auth | Welcome / Login | Optional. Email, Google, or Facebook. Opened from Settings. |
| 007 | Auth | Sign up | Email sign-up. |

## Navigation
```mermaid
flowchart TD
    Launch([App launch]) --> Home
    Launch -. no active games: over Home, spec 008 .-> Create

    Home[Home<br/>games list / empty state] --> Create[Create game · step 1<br/>date + nickname]
    Create -- next, spec 012 --> SetupCards[Add your cards · step 2]
    SetupCards -- next / skip for now --> SetupLucky[Lucky numbers · step 3, spec 014]
    SetupLucky -- next / skip for now --> SetupPatterns[Choose patterns · step 4<br/>full-screen picker]
    SetupLucky -- back --> SetupCards
    SetupLucky -- add lucky card / tap card --> Editor
    SetupCards -- back: step 1, saved values --> Create
    SetupCards -- add card / tap card --> Editor
    SetupPatterns -- back --> SetupLucky
    SetupPatterns -- done --> Detail
    Home -- setup done --> Detail[Game detail<br/>patterns · cards · start playing]
    Home -. setup unfinished: its step, spec 012 .-> SetupCards
    Home -. setup unfinished, regular cards only, spec 014 .-> SetupLucky
    Home -. setup unfinished, a lucky card, spec 014 .-> SetupPatterns
    Home --> History[History<br/>finished games]
    History --> Finished[Finished game<br/>cards · calls · wins]
    Detail -- delete game, spec 009 --> Home
    Finished -- delete game, spec 009 --> History
    Home --> Settings[Settings]
    Settings -- sign in, optional --> Login[Welcome / Login<br/>email · Google · Facebook]
    Login --> SignUp[Sign up]
    Login --> Settings
    SignUp --> Settings
    Settings -- logout --> Settings
    Settings --> Patterns[Patterns<br/>built-in + custom]
    Patterns --> PatternEditor[Pattern editor<br/>tap cells on 5×5 · name]
    PatternEditor -- save, delete or leave --> Patterns

    Detail -- change patterns, spec 012 --> DetailPicker[Pattern picker sheet<br/>each tick saves]
    DetailPicker -- close --> Detail
    Detail --> AddCard{Add card}
    AddCard -- enter manually --> Editor[Card editor<br/>5×5 grid · live validation]
    Detail -- tap card / add lucky card, spec 014 --> Editor
    Editor -- save / delete --> Detail

    AddCard -- camera · photos · PDF file, spec 006 --> Capture[Camera / photo picker / PDF picker]
    SetupCards -- add card menu, spec 006 --> Capture
    SetupLucky -- add lucky card menu, spec 006 --> Capture
    Capture --> Processing[Reading<br/>page x of y · cards found]
    Processing -- cards found --> Review[Confirm import<br/>cards · lucky numbers · save all]
    Processing -- can't read / no cards: try again --> Detail
    Review -- tap a card --> ImportEditor[Card editor, review mode<br/>done · remove from import]
    ImportEditor -- done --> Review
    Review -- save all, with a message / discard --> Detail

    Detail --> Play[Play<br/>tap board · auto-mark · tap again to remove]
    Play --> Pattern[Pattern picker sheet<br/>select one or more:<br/>built-in + custom<br/>each tick saves]
    Pattern -- close --> Play
    Play -- tap a card in the row, spec 013 --> CardDetail[Card detail<br/>card · bingos · edit · delete]
    CardDetail -- edit card --> Editor
    Editor -- save, from Card detail --> CardDetail
    CardDetail -- back / delete card --> Play
    Pattern -- new pattern --> PatternEditor
    PatternEditor -- save: back selected, or cancel --> Pattern
    Play -- win detected --> Win[Bingo! dialog]
    Win -- keep playing for remaining patterns --> Play
    Play -- back --> Detail
    Play -- finish game --> History
```

The app always launches into Home. With no active games, Create game opens over it at once; leaving it shows the empty Home (spec 008). A new game is set up in four steps (spec 012, spec 014); back from Game detail after "Done" goes to Home. A game with no active pattern reopens at step 2 (no cards), step 3 (regular cards only) or step 4 (any lucky card), with the earlier steps under it. Sign-in is optional and is reached from Settings.

## MVP decisions (2026-12-12)
- **Sign-in is optional.** Every feature works without an account ([Principle 2](../../PRINCIPLES.md)).
- **A card belongs to exactly one game.** There is no card library shared across games.
- **One round per game,** with one or more active patterns at once. See [rounds and active patterns](../bingo-rules-us-75.md#rounds-and-active-patterns-mvp).
- **History of finished games** is kept on the device and works without an account.
- **Patterns are data, not code.** The app ships with built-in patterns, and the user can add their own with the pattern editor. See [custom patterns](../bingo-rules-us-75.md#custom-patterns).
