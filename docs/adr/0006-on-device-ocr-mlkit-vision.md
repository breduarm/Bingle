# ADR-0006: On-device OCR with ML Kit (Android) and Apple Vision (iOS)

- **Status:** Accepted (owner, 2026-12-20, with the plan of [spec 006](../specs/006-card-import/plan.md))
- **Date:** 2026-11-07, amended 2026-12-20

## Context
Card import turns a photo or PDF into one or more 5×5 cards. This needs:
1. text recognition;
2. grid reconstruction;
3. validation against the [75-ball rules](../references/bingo-rules-us-75.md).

It must work offline in a bingo hall ([Principle 2](../PRINCIPLES.md)) and keep images private ([Principle 10](../PRINCIPLES.md)).

## Options considered
1. **Platform OCR on device:** ML Kit Text Recognition v2 on Android, Vision `VNRecognizeTextRequest` on iOS. Free, offline, and fast. Returns text blocks with bounding boxes.
2. **Cloud vision LLM.** Very good at reading grids, but needs a network connection, has a cost per scan, and sends images off device.
3. **Custom ML model.** Too heavy for an MVP.

## Decision
Option 1. Define a `TextRecognizer` interface in `feature/cards/importing/platform/` that returns recognized text pieces with bounding boxes and confidence. Reconstructing the grid and validating it is **pure Kotlin in `commonMain`**, so one implementation is shared and tested against [reference samples](../references/bingo-cards/README.md).

Amended before acceptance (2026-12-20, spec 006 plan):
- **Android model:** ML Kit Text Recognition v2 with the **bundled** Latin model, so recognition works offline from the first launch. The unbundled model downloads through Play Services on first use.
- **PDFs:** every page is rendered and recognized. A PDF's embedded text is **not** read: the reference PDFs are phone scans whose only text layer is watermark words, and Android has no PDF text extraction before API 35.
- **Three reads per page** (amended 2026-12-20 during PR 2, owner approved): the sample cards carry a gray outlined watermark across the digits, and one read of a page found only 52–88% of the Cells. Each page is now recognized three times: as it is, with only ink darker than a fixed level kept, and with only ink darker than a level set per region (for photos with uneven light). The shared parser reads each, and a per-Cell vote merges them; a Cell is sure only when two reads agree. The cleaning is shared Kotlin on the page's grayscale pixels. On the samples this gives 98.6–100% of Cells right with every wrong Cell flagged. Cost: three recognitions per page. The vote (`ReadMerge`): a Card counts when at least two reads find it; a Cell takes the number most reads saw (on a tie, the longer one) and is flagged "Check" unless two reads agree, one of them without doubt, and none saw another number. A Cell with no number is "Couldn't read" only when at least half the reads saw unreadable print there; otherwise it is blank. The owner confirmed (2026-12-20) that one read's smudge out of three is treated as blank (spec 006 AC-18).
- **Rotation:** a page that gives no Card is recognized again rotated a quarter turn at a time (spec 006 AC-19).
- **Capture:** CameraX on Android and VisionKit's document camera on iOS, so photos stay in memory (spec 006 AC-41). Photos come from the system photo pickers, PDFs from the system file pickers; nothing is copied to storage.

## Consequences
- The hard part (the parser) is shared, testable, and improves as samples are added.
- There are two thin platform adapters to maintain.
- Accuracy depends on photo quality. The review-and-correct step is mandatory ([Principle 3](../PRINCIPLES.md)).
- Revisit: a cloud LLM fallback may be added later as an opt-in feature, with its own spec and ADR.
