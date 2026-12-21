# Spec 006: Card import

- **Status:** In progress
- **Owner:** <human>
- **Related:** specs [002](../002-cards-manual/spec.md) (Card editor, Drafts, duplicate warning AC-29), [003](../003-play/spec.md) (Cards changed after Calls, AC-30 to AC-32), [008](../008-game-card-adjustments/spec.md) (empty Cells saved as FREE, AC-11 to AC-16), [011](../011-i18n-spanish/spec.md) (Spanish), [012](../012-game-setup-flow/spec.md) (setup steps, Game detail), [013](../013-play-round-polish/spec.md) (Card detail), [014](../014-lucky-numbers/spec.md) (lucky Cards and lucky Patterns), [ADR-0006](../../adr/0006-on-device-ocr-mlkit-vision.md) (on-device OCR), [card samples](../../references/bingo-cards/README.md), [bingo rules](../../references/bingo-rules-us-75.md), [glossary](../../GLOSSARY.md), [screen flow](../../references/ui/screen-flow.md), [PRINCIPLES](../../PRINCIPLES.md) 2, 3 and 10
- **Source:** client feedback, and decisions taken by the owner on 2026-12-20 (see Open questions).

## Problem
A player brings many cards to the hall, often 12 to 32 of them, printed four to a Sheet or sent as a phone-scanned PDF. Typing each one takes up to 24 numbers, so setting up a Game takes far too long, and typos creep in. Some of these Cards are regular and some are lucky numbers Cards, often mixed in one file. The client wants the player to load all their cards in as few steps as possible, ideally one: pick a photo or a PDF, check what the app read, and save. The app must work out on its own which Cards are lucky numbers Cards. Because a wrong number means a wrong mark, the player must be able to review and fix every Card before it is saved ([Principle 3](../../PRINCIPLES.md)).

## Goals
- Import every Card on a photo or PDF in one pass: pick the source, wait, review, "Save all".
- Read the Cards on the device, offline, and keep no image afterwards (Principles 2 and 10).
- Tell regular Cards from lucky numbers Cards by matching their shape against the lucky Patterns the app already has.
- Show every Card found on one review screen, with what the app is unsure about, and let the player fix, move or remove Cards before saving.
- Never turn a Cell the app could not read, or a missing number, into FREE without the player seeing it.

## Non-goals (out of scope)
- Cloud OCR or any LLM. Everything runs on the device (ADR-0006).
- Keeping, syncing or sharing card images. Nothing is saved to the gallery or app storage.
- 90-ball and 80-ball cards (Principle 4).
- Reading the Game's date, the prizes, the hall or the time from the Sheet.
- Importing Patterns. Lucky Patterns are only made as in spec 014 (AC-24).
- Guessing which lucky Pattern a Card was "meant" to have. Only an exact shape match counts (AC-20).
- Import from Play, Card detail or a finished Game.
- Adding Cards, by hand or by import, from Play. The client wants it handled separately, in its own future spec.
- Password-protected PDFs (AC-9).

## User stories
1. As a player with a PDF of 32 cards, I want to import them all at once, so that my Game is ready in a minute.
2. As a player with paper cards, I want to take a photo of a Sheet and get every Card on it.
3. As a player with regular and lucky numbers cards in one file, I want the app to sort them for me.
4. As a player, I want to see which numbers the app is unsure about and fix them before saving, so that my Cards match the paper.
5. As a player, I want each Card named by its printed serial, so that I can find the paper card it came from.
6. As a player in a hall with no signal, I want import to work offline, and my card photos to stay private.

## Acceptance criteria

**Entry points**
- **AC-1:** Given setup step 2 (Cards), setup step 3 (Lucky numbers), or Game detail's Cards or Lucky numbers section, when the user taps "Add card" or "Add lucky card", then one menu offers "Enter manually", "Camera", "Photos" and "PDF file". "Enter manually" opens the Card editor of that section's kind, as today (spec 014 AC-8). The other three start an import from that source (AC-4 to AC-6), with no other step in between. This replaces spec 002 AC-3.
- **AC-2:** Given an import is started, then it behaves the same from every entry point: it can add both regular and lucky Cards, whatever section or screen it was started from.
- **AC-3:** Given a finished Game, then it offers no import (spec 004 is read-only). Play and Card detail offer no import. In a round in progress, import is offered from Game detail only, like manual entry (AC-43).

**Sources**
- **AC-4:** Given "Camera", then the platform camera opens. After each photo is taken and accepted, the user can choose "Add another page" to take one more, or "Done". Every photo taken goes to processing together (AC-10), in the order taken.
- **AC-5:** Given "Photos", then the platform photo picker opens and allows several photos. Every photo chosen that the device can show, HEIC, JPEG and PNG included, goes to processing together, in the order chosen.
- **AC-6:** Given "PDF file", then the platform file picker opens, limited to PDF files. Every page of the chosen PDF is read.
- **AC-7:** Given a PDF page has embedded text, then that text is used only if it yields Cards. Otherwise the page is read as an image. (Sample pdfs/001 page 3 has a text layer that holds only watermark words; its 4 Cards must still be found.)
- **AC-8:** Given the camera permission is denied, then the user sees why it is needed and how to allow it in the device settings, and "Photos" and "PDF file" stay available. Nothing else is asked.
- **AC-9:** Given a file that can't be opened (damaged, password-protected, or not a real PDF), then the user is told the file can't be read and can choose another source. Nothing is imported.

**Processing**
- **AC-10:** Given a source is chosen, then a processing screen shows progress (for a PDF or several photos, "Page 3 of 8") and the number of Cards found so far, and offers "Cancel".
- **AC-11:** Given processing, when the user taps "Cancel" or goes back, then processing stops, nothing is kept, and the user returns to the screen the import started from.
- **AC-12:** Given processing ends with at least one Card, then the review screen opens (AC-25).
- **AC-13:** Given processing ends with no Card, then the user is told no card was found, with short tips (whole Sheet in frame, good light, flat paper), and can try again or choose another source. Nothing is saved.

**Reading Cards**
- **AC-14:** Given a Sheet or page holds several Cards, then every Card on it is found and listed, read left to right and top to bottom, page by page and photo by photo. There is no limit on the number of Cards in one import (sample pdfs/002 gives 32).
- **AC-15:** Given text outside a Card's 5×5 grid (headers, prizes, dates, times, phone numbers, serials, price strips between Cards, codes, footers, artwork such as a numbered ball or a mini grid in the header), then none of it is read as a Card number.
- **AC-16:** Given any Card, then its center Cell is FREE, whatever is printed there. The "FECHA dd/mm/yyyy" printed in the center of the sample Cards is never read as a number.
- **AC-17:** Given a printed serial is read for a Card (for example "TABLA # 0158077"), then the serial ("0158077") pre-fills the Card's label (spec 002 AC-15). With no serial read, the label is empty.
- **AC-18:** Given a Cell holds a number the app read with low confidence, then the Cell keeps that number and is flagged **"Check"**. Given a Cell holds print the app could not read, then the Cell has no number and is flagged **"Couldn't read"**; it is never treated as blank (spec 008, Edge cases). Each page is read three times (ADR-0006): print only one of the three reads couldn't read, where the others saw nothing, counts as blank (owner, 2026-12-20).
- **AC-19:** Given a Sheet photographed sideways or upside down, or slightly tilted, then its Cards are read as if upright.

**Card kind**
- **AC-20:** Given a Card is read, then it is a **lucky Card** only if the Cells with a number are exactly the shape of a lucky Pattern in the library, built-in ("1", "4", "7", "=", "+", spec 014 AC-29a) or custom, and the Card has no "Couldn't read" Cell. It then uses that lucky Pattern (spec 014 AC-11). Otherwise it is a **regular Card**. This is the one exception to spec 014 AC-8, which keeps applying to manual entry.
- **AC-21:** Given a Card with every Cell numbered (24 with the FREE center), then it is regular, even if a lucky Pattern has that shape.
- **AC-22:** Given a regular Card with a Cell that is blank on the paper, then that Cell is empty and flagged **"Missing"**. It is not made FREE.
- **AC-23:** Given a lucky Card, then its Cells outside the shape are FREE, as on a manually entered lucky Card.
- **AC-24:** Given import makes or uses lucky Patterns, then they follow spec 014: same shape, same Pattern (AC-11), naming (AC-12), saved to the library (AC-29), added to the Game and selected (AC-16).

**Review screen ("Confirm import")**
- **AC-25:** Given the review screen opens, then it lists every Card found in two sections, "Cards" (regular) and "Lucky numbers", each Card with its 5×5 preview, its name (label, or "Card N" / "Lucky card N" counted after the Game's existing Cards of that kind, spec 014 AC-9), where it came from (page and position on the Sheet), and its flags. A lucky Card also shows its lucky Pattern's name. A summary at the top gives the totals (for example "30 cards, 2 lucky cards, 5 to check").
- **AC-25a:** Given a Card in the review list, or opened in the editor from it, then the part of the source photo or page where it was found is shown with it, so the user can compare what was read with what is printed. That image is held in memory only (AC-41).
- **AC-26:** Given a Card in the list, then its flags are shown on the preview and in words, without relying on color: "Check" Cells, "Couldn't read" Cells, "Missing" Cells, invalid Cells (out of column range or duplicate, spec 002 AC-21, AC-22), and "Already in this game" when its 25 Cells match a Card of the same kind already in the Game (spec 002 AC-29, spec 014 AC-10).
- **AC-27:** Given two Cards of the same import have the same 25 Cells (the same Card found twice), then both are flagged "Found twice in this import".
- **AC-28:** Given the user taps a Card, then the Card editor opens pre-filled with it (spec 002 AC-14), the regular editor for a regular Card, the lucky editor for a lucky Card (spec 014 AC-6), with every flag shown. Its "Save" applies the changes to the review list and returns to it; it saves nothing to the Game. Leaving with changes asks "Keep changes" or "Discard changes".
- **AC-29:** Given the editor shows a regular Card from an import, then its empty Cells stay "Missing" when the user returns; they are not turned into FREE (unlike spec 008 AC-11). The user can fill them, or make a Cell FREE on purpose with "Make FREE" (spec 002 AC-10). The empty-Cell note says they will be kept as missing.
- **AC-30:** Given a lucky Card is edited so its shape changes, then it uses the lucky Pattern of its new shape, or a new one, as in spec 014 AC-7d and AC-12.
- **AC-31:** Given a regular Card in the review list, then it offers "Move to lucky numbers". It becomes a lucky Card: its empty Cells become FREE, and it uses the library's lucky Pattern of its numbered Cells' shape. If there is none, a new lucky Pattern is made, named as in spec 014 AC-12: the regular Pattern of the same shape lends its name, otherwise the user is asked for one now, and cancelling the name leaves the Card regular. Lucky Cards of the same import with the same new shape share it and its name. While the Card has a "Couldn't read" Cell, the move is refused and says to fix those Cells first.
- **AC-31a:** Given a lucky Card in the review list, then it offers "Move to regular cards". It becomes a regular Card: its FREE Cells other than the center become empty and are flagged "Missing" (AC-22), and it no longer uses its lucky Pattern. A lucky Pattern that this import would make, and that no Card of the import uses any more, is not made.
- **AC-32:** Given any Card in the review list, then it offers "Remove from import". The Card leaves the list at once, with no prompt; the summary updates.
- **AC-33:** Given the review screen, when the user leaves it (back, close, or gesture), then they are asked "Discard N cards?" with "Discard" and "Keep reviewing". "Discard" saves nothing, no Card and no lucky Pattern.
- **AC-34:** Given every Card is removed, then "Save all" is disabled and the screen says there is nothing to save.

**Save all**
- **AC-35:** Given the review screen, when the user taps "Save all", then every Card in the list is added to the Game in list order, regular ones to its Cards and lucky ones to its Lucky numbers, together with any new lucky Pattern. Nothing is saved before this moment.
- **AC-36:** Given a Card with no flag, or only "Check" flags, then it is saved as a valid Card.
- **AC-37:** Given a regular Card with a "Missing" or "Couldn't read" Cell, or any Card with an invalid Cell, then it is saved as a **Draft** with its Cells as they are, flags included (Drafts as in spec 002, spec 008 AC-15 and AC-16). When the Draft is opened later, its "Missing" Cells are still flagged until filled or made FREE, so it never becomes playable with FREE Cells the user did not choose.
- **AC-38:** Given at least one Card is flagged "Already in this game" or "Found twice in this import", when the user taps "Save all", then they are told how many, and can choose "Save anyway", "Skip duplicates" or "Keep reviewing" (as spec 002 AC-29). "Skip duplicates" saves every other Card: it leaves out each Card flagged "Already in this game", and of Cards "Found twice in this import" it keeps the first one in list order.
- **AC-39:** Given "Save all" succeeds, then the user returns to the screen the import started from, with both lists updated, and sees what was added (for example "28 cards and 4 lucky cards added, 2 incomplete"). Started from setup step 2, lucky Cards added are counted in that message and shown in step 3.
- **AC-40:** Given saving fails (for example storage full), then nothing is saved, the user sees an error, and the review screen stays as it was. A double tap on "Save all" saves once.

**Images and privacy**
- **AC-41:** Given an import, then the photo or PDF is held only while processing and reviewing, and is let go when the import is saved, discarded or cancelled. No image is written to the gallery, the app's storage, or any server. A camera photo is not added to the gallery.
- **AC-42:** Given import, then no network is used at any point.

**Import during a round in progress**
- **AC-43:** Given a Game that is not finished and already has Calls, then import is offered from Game detail only (AC-1), just like "Enter manually"; Play offers no import. The Cards are saved as in AC-35, and marked from the Game's Calls; any active Pattern, regular or lucky, that a saved Card completes is announced when the user returns to Play, as for Cards added by hand (spec 003 AC-31). Drafts are not marked (spec 002).

**Accuracy**
- **AC-44:** Given each reference sample with an `expected.json`, then automated tests read it and compare the result: every Card found, its kind, its lucky Pattern, its serial, and every Cell. The tests run with every build, and a sample's result never gets worse without the owner's approval. Target on the current samples: 100% of Cards found; 100% correct kind and lucky Pattern; no non-card text read as a number; at least 98% of Cells correct; and every wrong Cell flagged "Check" or "Couldn't read". The target is raised as samples of paper cards are added.
- **AC-44a:** Given an 8-page PDF of 32 Cards (sample pdfs/002), then the review screen opens in under 30 seconds on a mid-range phone, with progress shown throughout.

**Language, accessibility, offline**
- **AC-45:** Given the device language is Spanish, then every new text of this spec ("Import cards", the sources, processing, the no-card message, the review screen, flags, "Move to lucky numbers", "Remove from import", "Save all", the prompts and summaries) is in Spanish, with the term table of spec 011 (Card = "cartón", for example "Importar cartones"), and counts agree in number (spec 011 AC-13).
- **AC-46:** Given TalkBack or VoiceOver, then each Card in the review list is read with its name, kind and status, for example "Card 0158077, regular, 2 cells to check, 1 missing", and each flagged Cell in the editor with its flag (spec 002 accessibility). Progress on the processing screen is announced.
- **AC-47:** Given the device is offline and the user is not signed in, then everything in this spec works as online.

## Edge cases & errors
- **Partial or cut-off Card** at the edge of a photo: the Cells that can't be seen are "Couldn't read", so the Card comes in regular and is saved as a Draft unless the user fixes it (AC-18, AC-20, AC-37). A Card too cut off to place on a 5×5 grid is not listed; the summary says some Cards may be cut off.
- **Same file imported twice:** every Card is flagged "Already in this game" (AC-26), and the user can remove them or "Save anyway".
- **Same serial on two Cards with different numbers:** both are imported; labels need not be unique (spec 002 AC-15).
- **A regular Card with a blank Cell whose numbered Cells happen to match a lucky shape:** it becomes lucky (AC-20). The review screen shows it under "Lucky numbers" with its Pattern, and the user can tap "Move to regular cards" (AC-31a).
- **A custom lucky Pattern shaped like a full Card:** never matched (AC-21).
- **Unreadable Cell inside a lucky shape**, for example under glare: the Card comes in regular (AC-20). The user fixes it, then taps "Move to lucky numbers" (refused until then, AC-31).
- **The same Sheet photographed twice** in one import: its Cards are flagged "Found twice in this import" (AC-27).
- **Very many Cards or pages:** progress keeps moving, and the review list stays smooth with 36 or more Cards (spec 002 AC-8).
- **App sent to the background during processing or review:** the import continues where it was when the user returns. If the system ends the app, the import is lost, since nothing was saved and the image is not kept; the user imports again.
- **Game deleted on another screen** while reviewing: not reachable, since the import is opened from the Game.
- **Library lucky Pattern deleted** while reviewing: not reachable during import; Settings is opened from Home only.
- **A Card with zero numbers read** (a blank area taken for a Card): it is listed as invalid and would be saved as a Draft; the user can remove it.

## UX notes
- **Steps:** Add card → "PDF file" (or "Camera" or "Photos") → picker → processing → review → "Save all". In the common case, a PDF takes two taps plus the file pick.
- **Processing:** full screen, progress bar, Cards found so far, "Cancel". Never blocks the system back.
- **Review:** a scrollable list with the summary at the top, "Cards" then "Lucky numbers" section headers as visible text, a compact 5×5 preview per Card with flagged Cells marked by icon or symbol, not color alone, and "Save all" fixed at the bottom with the count. Each Card has an overflow menu or swipe for "Move to lucky numbers" or "Move to regular cards", and "Remove from import". The source region (AC-25a) can sit beside or under the preview. A filter "Only cards to check" may help on long lists.
- **Editor from review:** the existing Card editor; its title says "Review card" and Save reads "Done". "Delete" reads "Remove from import".
- States to design: camera permission denied, file can't be read, processing, no card found, review with and without flags, the lucky name prompt, the discard prompt, the duplicate prompt, save error, the success message.
- Longer Spanish labels must fit on small phones (spec 011).
- The [screen flow](../../references/ui/screen-flow.md) 006 rows change in the implementation PR: processing opens one review screen, not one editor per Card.

## Changes to other specs
Made in the implementation PR, not in this draft:
- **Spec 014 AC-8:** applies to manual entry only. Imported Cards get their kind from AC-20 of this spec. Also its Non-goal on import, and the glossary rows "Regular card" and "Lucky numbers card" and the bingo rules "Card kinds" table ("Added in").
- **Spec 008 AC-11:** empty Cells of an imported regular Card are kept as "Missing" and make it a Draft (AC-29, AC-37), not FREE. Its edge case on import is met by AC-18.
- **Spec 002 AC-3:** replaced by the menu of AC-1. The screen flow's Add card row and diagram follow.

## Open questions
- [x] **Q1. Sources:** *Decided by the owner (2026-12-20): camera, photo library (HEIC included) and PDF files, every page read; all on device, offline; a PDF's embedded text only when it yields Cards (AC-4 to AC-7).*
- [x] **Q2. Cards per import:** *Decided by the owner (2026-12-20): every Card in the source, as many as there are; non-card text is never read as a number; the center is always FREE (AC-14 to AC-16).*
- [x] **Q3. Steps:** *Decided by the owner (2026-12-20): as few as possible: entry, source, processing with progress and Cancel, one review screen, "Save all"; offered wherever Cards are added, and the same from each (AC-1, AC-2, AC-10 to AC-12).*
- [x] **Q4. Card kind on import:** *Decided by the owner (2026-12-20): lucky only on an exact match with a library lucky Pattern, otherwise regular with blank Cells flagged missing; a full Card is regular; spec 014 AC-8 now applies to manual entry only (AC-20 to AC-22).*
- [x] **Q4a. Move a lucky Card back to regular in review:** *Decided by the owner (2026-12-20): yes, "Move to regular cards" (AC-31a).*
- [x] **Q5. Review screen:** *Decided by the owner (2026-12-20): grouped by kind with preview, label and flags; each Card opens in the Card editor; "Move to lucky numbers" makes its lucky Pattern if needed, named per spec 014 AC-12; Cards can be removed (AC-25 to AC-34).*
- [x] **Q6. Save all:** *Decided by the owner (2026-12-20): valid Cards are saved; regular Cards with missing Cells and invalid Cards become Drafts; nothing is saved before "Save all"; leaving asks to discard (AC-33, AC-35 to AC-37).*
- [x] **Q7. Label:** *Decided by the owner (2026-12-20): the printed serial pre-fills the label (AC-17).*
- [x] **Q8. Images:** *Decided by the owner (2026-12-20): not kept; held only during the import (AC-41).*
- [x] **Q8a. Source image during review:** *Decided by the owner (2026-12-20): yes, the Card's region of the source, in memory only (AC-25a).*
- [x] **Q9. Accuracy target:** *Decided by the owner (2026-12-20): as in AC-44. Accepted exception (owner, 2026-12-20): on Android, ML Kit can't read one watermark-crossed number on photos/002, so that lucky Card comes in regular with its blanks flagged (3 of 4 kinds, 85 of 100 Cells); the test holds that result as its floor.*
- [x] **Q10. Speed target:** *Decided by the owner (2026-12-20): 32 Cards from an 8-page PDF in under 30 seconds on a mid-range phone (AC-44a).*
- [x] **Q11. Several photos in one import:** *Decided by the owner (2026-12-20): yes, multi-select in Photos and "Add another page" after the camera (AC-4, AC-5).*
- [x] **Q12. Fewer taps at the entry:** *Decided by the owner (2026-12-20): one menu with "Enter manually", "Camera", "Photos" and "PDF file" (AC-1).*
- [x] **Q13. Duplicates on "Save all":** *Decided by the owner (2026-12-20): also offer "Skip duplicates" (AC-38).*
- [x] **Q14. Unreadable Cells and the kind:** *Decided by the owner (2026-12-20): any "Couldn't read" Cell makes the Card regular (AC-20).*
- [x] **Q15. Missing Cells after saving:** *Decided by the owner (2026-12-20): a saved imported Draft keeps its "Missing" flags until filled or made FREE (AC-37).*
- [x] **Q16. Import during a round in progress:** *Decided by the owner (2026-12-20): allowed in an ongoing round from Game detail only, like manual entry; never in a finished Game; not from Play or Card detail. Adding Cards from Play is left to a separate future spec, as the client asked (AC-3, AC-43).*
- [x] **Q17. "Move to lucky numbers" with a "Couldn't read" Cell:** *Decided by the owner (2026-12-20): refused until those Cells are fixed (AC-31).*
