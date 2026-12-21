# Bingo Card Reference Samples

Put real bingo cards here. They serve two purposes:
1. **Context for agents.** Claude can look at the images to see what real cards look like.
2. **Regression fixtures.** The card-import parser tests run against every sample that has an `expected.json`.

## Folder layout
```
bingo-cards/
├── photos/
│   └── 001-short-name/
│       ├── card.jpg          # the raw photo, as a user would take it (jpg/png/heic)
│       ├── expected.json     # ground truth (see below)
│       └── notes.md          # optional: hall, lighting, glare, sheet with N cards, etc.
└── pdfs/
    └── 001-short-name/
        ├── card.pdf
        └── expected.json
```
- Number the folders in order (`001-`, `002-`, …) and use short kebab-case names, e.g. `004-glare-angled`, `007-six-per-sheet`.
- Keep the raw file unedited: no cropping and no filters. The parser has to cope with real input.
- Before committing, remove anything personal: names, membership numbers, faces. The names, numbers and phone numbers on the current samples are mock data (owner, 2026-12-20), so they can stay.

## `expected.json`
Each entry in `cards` is one card on the sheet, read left to right and top to bottom (and page by page in a PDF). Each column lists its numbers from **top to bottom**. Write the FREE center as `0`, and a blank cell (no number printed, as on lucky numbers cards) as `null`.

```json
{
  "source": "pdf",
  "pages": 2,
  "cardsOnSheet": 4,
  "cards": [
    {
      "serial": "0158077",
      "page": 1,
      "kind": "regular",
      "columns": {
        "B": [3, 11, 7, 14, 1],
        "I": [22, 19, 30, 17, 25],
        "N": [41, 33, 0, 38, 44],
        "G": [52, 60, 47, 55, 49],
        "O": [70, 63, 75, 68, 61]
      }
    },
    {
      "serial": "0064902",
      "page": 2,
      "kind": "lucky",
      "luckyPattern": "=",
      "columns": {
        "B": [null, 15, null, 5, null],
        "I": [null, 19, null, 28, null],
        "N": [null, 44, 0, 43, null],
        "G": [null, 58, null, 53, null],
        "O": [null, 72, null, 63, null]
      }
    }
  ]
}
```

| Field | Meaning |
|---|---|
| `source` | `photo` or `pdf`. |
| `pages` | PDFs only: the number of pages. |
| `cardsOnSheet` | Cards per sheet (per page in a PDF). |
| `serial` | The printed serial (`TABLA # …`), or `null`. |
| `page` | PDFs only: the page the card is on, from 1. |
| `kind` | The kind import must infer when the library holds only the built-in lucky Patterns: `lucky` if the card's numbered Cells are exactly a lucky Pattern's shape, otherwise `regular` (spec 006). |
| `luckyPattern` | Lucky cards only: the name of the built-in lucky Pattern matched ([spec 014 AC-29a](../../specs/014-lucky-numbers/spec.md)). |

You don't have to write `expected.json` yourself. Drop in the image, ask Claude to draft it, and correct the draft.

## Coverage
Aim for 10–20 samples that cover:
- different halls or printers;
- sheets with one card and sheets with several;
- glare, angle, creases, and cards already daubed;
- dark and bright lighting;
- PDFs from online stores, both text-based and scanned.

## Samples
| Sample | Cards | What it covers |
|---|---|---|
| [pdfs/001](pdfs/001-scan-4-per-sheet-3-pages/notes.md) | 12 regular, 3 pages | Phone-scanned PDF; color, watermarked, and black-and-white pages; a text layer holding only watermark words |
| [pdfs/002](pdfs/002-scan-4-per-sheet-with-lucky-8-pages/notes.md) | 20 regular + 12 lucky, 8 pages | Regular and lucky numbers cards in one file; heavy watermarks |
| [photos/001](photos/001-screen-photo-regular/notes.md) | 4 regular | Photo of a screen: toolbar, cursor, cropped header, moiré |
| [photos/002](photos/002-screen-photo-lucky/notes.md) | 4 lucky | Photo of a screen: glare, cursor, blank cells over a photo background |

Still missing: photos of paper cards (angle, creases, daubed cards, dim light) and a PDF exported from a computer, with real text in it.

## OCR fixtures
The tests can't run a text recognizer, so each engine's reads of every sample page are recorded in `feature/cards/src/commonTest/resources/ocr/<sample>/<engine>/page-N-<read>.json` (`<read>`: `as_is`, `ink`, `ink_by_region`; plan 006). `SampleAccuracyTest` runs them through the shared parser on every build. Record them again when a sample is added, or when the page rendering or cleaning changes:
- **Vision (Mac):** `./gradlew :feature:cards:iosSimulatorArm64Test --tests '*IosSamplePagesTest*'` writes the pages as the app makes them to `feature/cards/build/ocr-pages/`, then `swift feature/cards/tools/record-vision-fixtures.swift` runs Vision on them. Vision returns no text in the iOS simulator, so it runs on the Mac.
- **ML Kit (emulator or device):** `./gradlew :feature:cards:connectedAndroidDeviceTest`, then copy `feature/cards/build/outputs/connected_android_test_additional_output/androidDeviceTest/connected/<device>/ocr/.` into `feature/cards/src/commonTest/resources/ocr/`.

Then run the tests and review the change in the fixtures and the scores before committing. A score below its baseline needs the owner's approval.

## Rules for agents
- Never modify or delete a sample's raw file or its `expected.json` without approval from the project owner.
- If a test fails against a sample, fix the parser. Do not change the fixture.
