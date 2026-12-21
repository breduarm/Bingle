# Plan 006: Card import

- **Status:** Approved (owner, 2026-12-20)
- **Spec:** [spec.md](spec.md)

## Approach
Import is split into three parts, so the hard part is shared and tested:

1. **Platform (thin):** each platform turns the user's source into page images held in memory (camera, photos, PDF pages), and runs its built-in text recognizer on a page. The recognizer returns text pieces with their boxes and confidence. Nothing else is platform code.
2. **Parsing (pure Kotlin, `commonMain`):** `SheetParser` rebuilds every 5×5 Card from those pieces. Then `ImportKind` decides each Card's kind by exact shape match against the lucky Patterns in the library (AC-20, AC-21).
3. **Review and save (shared ViewModels):** an in-memory `ImportSession` holds the Cards found. `ImportViewModel` drives processing and the review list. The existing `CardEditorViewModel` gets an **import review mode** that edits a Card of the session instead of storage. `SaveImportUseCase` writes every Card, and every new lucky Pattern, in **one transaction** (AC-35, AC-40).

Two choices keep the data model small:
- A **"Missing" Cell** is a new `Cell.Missing` value. It is stored as a new token (`?`) in the existing `cards.cells` text column, so there is **no schema change and no migration**. A Draft keeps it until the Cell is filled or made FREE (AC-29, AC-37). The rule that turns empty Cells into FREE (spec 008 AC-11) never touches it.
- **No image is stored.** Page images live in the session and are dropped when the import is saved, discarded or cancelled (AC-41). The review list's source regions (AC-25a) are cropped from them in memory.

Everything stays in `feature/cards`. The review reuses its Card editor and its lucky Pattern rules, and `feature → feature` is not allowed. The new code goes in its own package, `feature.cards.importing`.

The work ships in **six PRs**: (1) core, data and import domain, (2) parser, platform readers and sample tests, (3) shared ViewModels, (4) Android UI, (5) iOS UI, (6) wrap-up docs.

## Modules touched
| Module | Change |
|---|---|
| `core/model` | `Cell.Missing`. `CardRules.validate` counts it as an unfilled Cell, so the Card is a Draft. `withEmptyAsFree` leaves it alone. `LuckyPatterns.findByShape` is reused for the import kind. |
| `core/database` | `CardMapper`: token `?` ↔ `Cell.Missing` (no schema change). `CardDao`/`PatternDao`: `saveImport(cards, newLuckyPatterns, activations)` in one transaction (AC-35, AC-40). |
| `core/database-testing` | Fakes follow. |
| `feature/cards` | New package `importing/`: `domain/` (parser, kind, session rules, duplicates, save all), `platform/` (interfaces), `presentation/` (`ImportViewModel`), `androidMain`/`iosMain` (recognizer and page readers). `CardEntry` and `CardEditorViewModel`: Missing Cells, and the import review mode. The lucky Pattern naming of `SaveCardUseCase` moves into a shared `LuckyPatternNaming`, which "Move to lucky numbers" also uses. |
| `feature/games` | Game detail and the setup steps: "Add card" and "Add lucky card" open the menu of AC-1. This is state only; navigation lives in the apps. |
| `sharedLogic` | Koin wiring, export of the import types, iOS ViewModel stores. |
| `sharedUI` | Add card menu, CameraX camera screen with "Add another page", photo and PDF pickers, processing screen, review screen, editor review mode. Strings in `values` and `values-es`. |
| `androidApp` | `CAMERA` permission in the manifest. |
| `iosApp` | The same screens in SwiftUI: VisionKit document camera, `PHPicker`, `.fileImporter`. String Catalog `en` + `es`. `NSCameraUsageDescription` in `Info.plist` and `InfoPlist.xcstrings` (approval asked below). New Swift files only, so no `pbxproj` edit. |
| `docs` | ADR-0006 → Accepted, with the changes below. Specs 002 AC-3, 008 AC-11 and 014 AC-8 marked as changed by 006. Screen flow, glossary ("Missing" Cell), bingo rules "Card kinds", ARCHITECTURE (`importing` package, platform capability table). |

## Domain model & interfaces
`core/model`:
```kotlin
public sealed interface Cell {
    …
    /** A Cell an imported Card left blank or unread: never made FREE on its own; filled or made FREE by the user (spec 006 AC-29, AC-37). */
    public data object Missing : Cell
}
```

`feature/cards/.../importing/platform` (interfaces only; implementations in `androidMain` / `iosMain`, bound in Koin):
```kotlin
/** What the user picked: the pages are produced one at a time, so a 32-card PDF never sits whole in memory twice. */
interface ImportSource { val pageCount: Int; suspend fun page(index: Int): GrayImage; fun close() }   // throws UnreadableSourceException (AC-9)

interface TextRecognizer { suspend fun read(image: GrayImage): List<TextPiece> }
```
The values they pass are in `domain`: `GrayImage` (8-bit luminance, upright, in memory only; `rotated`), `TextPiece(text, box, confidence)` (box in page pixels) and `UnreadableSourceException`. A PDF is opened when its source is made, so a damaged or locked one fails then (AC-9).
Each platform supplies `ImportSource` factories: photos (several), camera pages (several), and PDF (every page rendered at about 2,000 px on its long side).

`feature/cards/.../importing/domain` (pure, `commonMain`):
```kotlin
enum class ReadFlag { CHECK, UNREADABLE, MISSING }                     // AC-18, AC-22
data class ReadCell(val cell: Cell, val flag: ReadFlag?)               // Number, Free (center), or Empty with a flag
data class ParsedCard(val cells: List<ReadCell>, val serial: String?, val page: Int, val bounds: Box)

object SheetParser {                                                   // AC-14 to AC-19
    fun parse(pieces: List<TextPiece>, page: Int): List<ParsedCard>
}
object ImportKind {                                                    // AC-20, AC-21, AC-22, AC-23
    fun of(card: ParsedCard, luckyLibrary: List<WinPattern>): ImportedKind   // Regular, or Lucky(pattern)
}
data class ImportedCard(val key: Int, val layout: CardLayout, val flags: Map<Int, ReadFlag>, val kind: CardKind,
                        val luckyPattern: WinPattern?, val label: String?, val page: Int, val bounds: Box)
class ImportSession(…)            // in memory: cards, pages, pending new lucky Patterns (names chosen on Move, AC-31)
object ImportReview {              // pure rules for the review list
    fun duplicates(cards, gameCards): Map<Int, DuplicateKind>          // AC-26, AC-27
    fun moveToLucky(card, library, pending, builtInNames): MoveResult  // AC-31: uses, reuses or needs a name
    fun moveToRegular(card): ImportedCard                              // AC-31a
    fun summary(cards): ImportSummary                                  // AC-25, AC-39
}
class SaveImportUseCase           // AC-35 to AC-40: valid → Card; Missing/unreadable/invalid → Draft; skip duplicates
class ReadSourceUseCase           // page by page: read, retry rotated when a page gives no Card (AC-19), report progress (AC-10)
```
`LuckyPatternNaming` (extracted from `SaveCardUseCase`): the regular name of the same shape, or a name is needed (spec 014 AC-12).

How the parser works, in short. Numbers are pieces of 1 or 2 digits, and two-number pieces such as `4156` are split by column ranges. They are grouped into rows and columns by their boxes, and a group that forms a 5×5 lattice whose columns fit B, I, N, G, O is a Card. The center is always FREE. Words (`FECHA`, `TABLA`, prices, dates, phone numbers) are dropped, except the serial: `TABLA # nnnnnnn` or a number with 6 or more digits above a Card. A lattice position with no piece is **blank**. A piece that isn't a number in its column's range, or one under the confidence threshold, is **unreadable** or **check**. On lucky sheets the lattice comes from the Card's numbered Cells plus the printed grid size of the other Cards on the page. If that is not enough, it comes from the width of the `FECHA` center.

`presentation`:
- `ImportViewModel(gameId, ImportPages, RegularPatternNames)`: reading starts when it is made. `ImportUiState` = `Processing(page, pageCount, cardsFound)` / `NoCards` / `CantRead` / `Review(summary, regular, lucky, dialog, isSaving, saveFailed)`. `ImportEvent` covers Cancel, Leave, Discard, KeepReviewing, Remove, MoveToLucky, MoveToRegular, PatternNameChanged, ConfirmPatternName, SaveAll, SaveAnyway, SkipDuplicates, ErrorShown. Effects: `Close`, `Done(regular, lucky, incomplete)`. A screen opens a Card itself, with the ViewModel's `session` and the Card's key; `regionImage(key)` is the source region (AC-25a).
- `ImportPages` is what the platforms hand in: `AndroidImportPages.pdf/photos/camera` and `IosImportPages.pdf/photoFiles/images`. Nothing is opened until reading starts.
- `CardEditorViewModel` with an `ImportSession` and a Card key (in Koin: `GameId`, `ImportSession`, `Int`, `RegularPatternNames`): `isImport` in its state for the title "Review card", the button "Done", and "Remove from import" (no prompt). Save writes into the session (AC-28), never to the Game; leaving with changes asks `EditorDialog.LeaveImport` ("Keep changes" / "Discard changes"). Read flags are shown on Cells (`CellUi.readFlag`) until a Cell changes. A lucky Card whose shape changes takes the lucky Pattern of its shape, or a new one named after its regular Pattern, or by the user (AC-30).

## Data
- **No schema change and no migration.** `Cell.Missing` is the token `?` in `cards.cells`. A version that predates this one would not read it, but downgrades aren't supported.
- Once a Card is saved, a "Couldn't read" Cell and a "Missing" Cell are both stored as `Cell.Missing`, so a reopened Draft shows both as "Missing". "Check" flags are not stored, because a Card with only "Check" flags is valid (AC-36).
- New DAO transaction `saveImport`. It inserts the Cards, inserts the new custom lucky Patterns, and activates the new shapes once setup is done (spec 014 AC-16). If anything fails, nothing is kept (AC-40).
- Images never reach storage (AC-41).

## UI
- **Android (`sharedUI`):**
  - `AddCardMenu` (a dropdown on "Add card" and "Add lucky card") on the setup steps and in Game detail (AC-1).
  - Routes (built in PR 4; flat, not a nested graph): `ImportCamera(gameId)` (CameraX preview, shutter, "Add another page", "Done"; frames are kept as in-memory bitmaps of about 2,400 px, decoded off the main thread), `Import(gameId, token)` (processing and review are states of one screen), and `ImportCardEditor(gameId, token, key)`. When the camera is done, it is replaced by `Import`.
  - Navigation can't carry pages, so the menu hands them to `Import` through an in-memory `PendingImports` token. If Android ends the app meanwhile, the token is gone and `ImportPages.Unavailable` shows "can't read".
  - The photo picker (`PickMultipleVisualMedia`) and the PDF picker (`OpenDocument("application/pdf")`) are started from the menu. Their URIs go straight to `Import`. Files are read through `ContentResolver`, and nothing is copied. On a device with no camera, "Camera" says so and points to Photos and PDF.
  - The camera permission is asked when "Camera" is chosen. If it's denied, a rationale with "Open settings" is shown (AC-8).
  - The `ImportViewModel` is owned by the `Import` back stack entry; `ImportCardEditor` gets it through `getBackStackEntry<Import>()`, so the review and the editor share the session. The result message goes back to the origin through its `savedStateHandle`.
- **iOS (`iosApp/Features/Cards/Import/`):**
  - `AddCardMenu`.
  - `VNDocumentCameraViewController` for the camera: it's built in, takes several pages and gives in-memory images. The camera permission is checked first; if it's denied, an alert explains it with "Open settings" (AC-8). SwiftUI's `photosPicker` (PHPicker, no limit, in the order chosen) for photos, loaded as in-memory data, and `.fileImporter([.pdf])` for PDFs, read in place inside security-scoped access held until the import ends.
  - Built in PR 5: a `cardImport` modifier on setup steps 2 and 3 and Game detail runs the pickers and presents `ImportFlowView` as a full-screen cover (no swipe skips the discard prompt), with processing and review; a Card's editor is a full-screen cover over it. The result message is a banner on return, also announced to VoiceOver.
  - Pages are handed to Kotlin through `IosImportSources` (from `CGImage`, or from a PDF URL inside security-scoped access).
- Both platforms render the same `ImportUiState`. Flags use an icon and text, not only color (AC-26). TalkBack and VoiceOver read the labels of AC-46.

## Test strategy
Tests are written first for domain and ViewModels (`commonTest`). The sample tests use the reference samples.

**Sample tests (AC-44):** for each sample page there is a recorded **OCR fixture** per engine and read: the `TextPiece` list, stored as JSON in `feature/cards/src/commonTest/resources/ocr/<sample>/<engine>/page-N-<read>.json` (`<read>`: `as_is`, `ink`, `ink_by_region`).
- `SampleAccuracyTest` (commonTest) runs the three reads of every page through `SheetParser`, `ReadMerge` and `ImportKind`. It compares the result with that sample's `expected.json`, read in place from `docs/references/bingo-cards/` (the build passes the repository root to the tests), so the samples stay the single source of truth. It asserts the AC-44 targets, a baseline per run, and that every page of every run is recorded.
- iOS: Vision returns no text in the iOS simulator, so it can't be checked live. `IosSamplePagesTest` (iosSimulatorArm64Test) checks in every `allTests` that PDFKit and ImageIO make every page upright at about 2,000 px, and writes the pages; `feature/cards/tools/record-vision-fixtures.swift` runs Vision on them on a Mac. The Kotlin `VisionTextRecognizer` itself (box flip, word split) is checked by hand on an iPhone in PR 5; no automated test runs it.
- Android fixtures are recorded by `MlKitFixtureRecorder` (an Android device test run by hand, `./gradlew :feature:cards:connectedAndroidDeviceTest`), through the real Android sources and `MlKitTextRecognizer`. ML Kit doesn't run on the JVM, so `/verify` uses the recorded Android fixtures.
- How to record again: `docs/references/bingo-cards/README.md`.

| AC | Test |
|---|---|
| AC-1, AC-2, AC-3 | `GameDetailViewModelTest` / `SetupCardsViewModelTest` `add card menu offers manual and three sources`, `finished game offers no import`; Play has no import (no state, checked in review) |
| AC-4, AC-5, AC-6 | `ReadSourceUseCaseTest` `reads every page in order` (fake `ImportSource` of 1, 3 and 8 pages); platform: manual check list in the PR |
| AC-7 | `SampleAccuracyTest` (pdfs/001 page 3 gives its 4 Cards; no embedded text is used, see ADR changes) |
| AC-8, AC-9 | `ReadSourceUseCaseTest` `a page the source can't read stops reading`, `a source with no page can't be read`; `ImportViewModelTest` `unreadable source shows cant read and keeps nothing`; damaged or locked PDF and camera permission: manual check, both platforms |
| AC-10, AC-11 | `ReadSourceUseCaseTest` `every page is read in order and progress is reported after each`, `cancelling stops reading before the next read`; `ImportViewModelTest` `progress counts pages and cards`, `cancel stops reading and keeps nothing` |
| AC-12, AC-13 | `ImportViewModelTest` `cards found open review`, `no card shows no cards` |
| AC-14, AC-15, AC-16 | `SheetParserTest` (synthetic pieces: 4 per sheet, header numbers, price strip, FECHA date, merged `4156`), `ReadMergeTest`, `InkFilterTest`, `SampleAccuracyTest` |
| AC-17 | `SheetParserTest` `serial pre-fills label`, `no serial no label` |
| AC-18 | `SheetParserTest` `low confidence is check`, `non number is unreadable`, `no piece is blank` |
| AC-19 | `ReadSourceUseCaseTest` `page with no card is retried rotated` |
| AC-20 to AC-23 | `ImportKindTest` `exact built in shape is lucky`, `custom lucky shape is lucky`, `unreadable cell makes regular`, `full card is regular`, `blank cells are missing on regular`, `lucky cells outside shape are free` |
| AC-24 | `SaveImportUseCaseTest` `new lucky pattern saved to library and activated after setup` |
| AC-25, AC-25a | `ImportViewModelTest` `review groups by kind with names and summary`, `card carries page and bounds` |
| AC-26, AC-27 | `ImportReviewTest` `already in game`, `found twice`, `kinds never compared` |
| AC-28, AC-29, AC-30 | `CardEditorViewModelTest` (import mode) `done writes to session not storage`, `missing stays missing`, `lucky shape change moves pattern`; `CardEntryTest` `backspace on a missing cell keeps it missing` |
| AC-31, AC-31a | `ImportReviewTest` `move to lucky uses library pattern`, `takes regular name`, `needs name`, `cancel name keeps regular`, `same new shape shares name`, `move to regular makes free cells missing and drops unused pending pattern` |
| AC-32, AC-33, AC-34 | `ImportViewModelTest` `remove updates summary`, `discard saves nothing`, `nothing to save disables save all` |
| AC-35, AC-36, AC-37 | `SaveImportUseCaseTest` `valid cards saved in order`, `check only is valid`, `missing or invalid saved as draft`; `CardRulesTest` `missing makes draft and is never made free`; `CardMapperTest` `missing round trips` |
| AC-38 | `SaveImportUseCaseTest` `duplicates ask`, `skip duplicates keeps first of a pair`, `save anyway` |
| AC-39 | `ImportViewModelTest` `done reports added counts` |
| AC-40 | `SaveImportUseCaseTest` `failure saves nothing`; `ImportViewModelTest` `double tap saves once`; DAO test `saveImport is one transaction` |
| AC-41, AC-42 | `ImportViewModelTest` `session pages released on save, discard and cancel`; no network permission or client in the module (review) |
| AC-43 | `SaveImportUseCaseTest` `game with calls keeps cards`; play: `PlayViewModelTest` `imported card completing a pattern is announced on return` |
| AC-44 | `SampleAccuracyTest`, `IosSamplePagesTest` (page making only; see above) |
| AC-44a | Manual timing on a mid-range Android phone and an iPhone, recorded in PR 4 and PR 5 |
| AC-45, AC-46 | String parity check (`values-es`, `es` catalog) in review; TalkBack and VoiceOver by the owner on a device |
| AC-47 | Offline by construction (no network); checked in airplane mode on both platforms |

## Risks & open questions
- **R1, accuracy on watermarked scans.** Watermarks cross the digits. If the AC-44 targets fail, the next steps, in order, are: grayscale and contrast before recognition; re-reading one Card's region at a higher scale; re-reading single flagged Cells. All of these stay inside the platform recognizer call, and the parser doesn't change. *Outcome (2026-12-20, owner approved a change):* one read reached only 52–88% of Cells. Pages are now read three times (as is, fixed ink threshold, per-region ink threshold) by shared Kotlin cleaning, and `ReadMerge` votes per Cell: 98.6–100% on the samples. See ADR-0006. If three reads miss AC-44a on Android, the third read runs only on pages where the first two disagree. *Re-reading single Cells and Card regions (2026-12-20):* tried with ML Kit on every blank Cell of the samples (cut out on a sheet, alone at 2–3×, and whole Cards at 2×, from the page as is and cleaned). It filled none: the one number ML Kit misses (a 15 crossed by a watermark letter on the lucky photo) stays unread in every form, and no blank Cell got a false number. The step was not kept.
- **R2, blank vs unreadable.** The recognizers report text, not ink. A digit they miss entirely looks blank. On a regular Card that is still flagged (Missing → Draft), so it's safe. On a lucky Card it gives a shape mismatch, so the Card comes in as regular, flagged, and the user fixes it or moves it. A Cell is "unreadable" only when a piece is there but isn't a valid number. The sample tests measure this.
- **R3, Vision from Kotlin.** I plan to call `platform.Vision` from `iosMain`. If the interop is awkward, the recognizer is written in Swift and bound into Koin from the app at startup. The interface doesn't change.
- **R4, memory.** 32 Cards come from 8 pages. Pages are rendered one at a time at about 2,000 px. For the review regions, only a downscaled copy of each page is kept (about 1,200 px).
- **R5, HEIC on Android 8.x (API 26–27).** These versions can't decode HEIC, so such a photo gets "can't be read" (AC-9). Newer devices are fine.
- **R6, the app is closed during review.** The import is lost, as the spec accepts.
- **R7, tech debt #12** (wins after Card edits) isn't changed. Import only adds Cards, and the existing derivation marks them.

## New dependencies / ADRs (approval needed before implementation)
1. **ML Kit Text Recognition v2, bundled Latin model** (`com.google.mlkit:text-recognition`), in `feature/cards` `androidMain`. The bundled model works offline from the first launch (Principle 2) and adds about 4 MB per ABI. The unbundled Play Services model downloads on first use, which could fail in a hall.
2. **CameraX** (`androidx.camera:camera-core`, `camera-camera2`, `camera-lifecycle`, `camera-view`) in `sharedUI`, plus the `CAMERA` permission. Frames stay in memory, which AC-41 needs. The system camera intent would write each photo to a file. ARCHITECTURE already names CameraX.
3. **iOS camera usage string:** `NSCameraUsageDescription` in `iosApp/iosApp/Info.plist`, translated in `InfoPlist.xcstrings`. VisionKit and PDFKit are part of iOS, so nothing is added to the project.
4. **`kotlinx-serialization-json`** (already in the version catalog) and the serialization plugin, in `feature/cards` **tests only**, to read the fixtures and `expected.json`. A small Gradle task in `feature/cards` generates the test source that points at `docs/references/bingo-cards/`.
5. **Card storage format:** the new `?` token for `Cell.Missing` in `cards.cells`. No schema change and no migration, but it changes how Cards are stored.
6. **ADR-0006 → Accepted, with three changes:**
   - (a) A PDF's embedded text is not read. Every page is rendered and recognized. The samples' PDFs are scans, their only text layer is watermark words (AC-7), and Android has no text extraction before API 35.
   - (b) A page that gives no Card is read again rotated (AC-19).
   - (c) Camera: CameraX on Android, VisionKit's document camera on iOS.
7. **An Android device test** (`androidDeviceTest`) source set in `feature/cards`, used only to record the ML Kit fixtures by hand. It is not part of `/verify`.
