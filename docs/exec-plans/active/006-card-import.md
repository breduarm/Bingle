# Exec plan 006: card import
Spec: ../../specs/006-card-import/spec.md · Plan: ../../specs/006-card-import/plan.md · Branch: feat/006-import-ios-ui (PR 5)

## Progress
- [x] 2026-12-20: spec approved (PR #58), plan approved by the owner with its 7 approval items
- [x] 2026-12-20: PR 1 (core, data and import domain): `Cell.Missing`, `ImportKind`, `ImportReview`, `SaveImportUseCase`, `PatternDao.saveImport`; code review fixes applied; /verify green
- [x] 2026-12-21: PR 2 (parser, platform readers, sample tests) merged (#60)
- [x] 2026-12-21: PR 3 (shared ViewModels) merged (#61)
- [x] 2026-12-21: PR 4 (Android UI, three-of-three check rule) merged (#62)
- [ ] PR 5: iOS UI: built on `feat/006-import-ios-ui` and checked on the iOS 26 simulator in Spanish (photo, PDF, permission refused, review, editor, move to lucky with a name, duplicates, discard, result message, Game detail menus)
- [ ] PR 6: wrap-up

## Decision log
- 2026-12-20: the owner approved ML Kit bundled Latin model, CameraX, the iOS camera usage string, kotlinx-serialization in feature/cards tests, the `?` token for `Cell.Missing` (no migration), ADR-0006 Accepted with changes (no embedded PDF text, rotation retry, camera choices), and an Android device test source set for fixture recording.
- 2026-12-20: import lives in `feature/cards` (package `importing`): it reuses the Card editor and lucky Pattern rules, and feature → feature is not allowed.
- 2026-12-20: owner approved three reads per page (as is, fixed ink threshold 80, per-region threshold at 0.3 between ink and paper) merged by a per-Cell vote, with the cleaning in shared Kotlin (a change to plan R1; ADR-0006 amended).
- 2026-12-21: `ImportCardUi` gives each Card's flag counts, so Compose and SwiftUI only word them; iOS draws a region through `IosImportPages.uiImage` (Kotlin), not byte by byte in Swift.
- 2026-12-21: owner approved trusting a number all three reads agree on, even if each read it in doubt (ADR-0006 amended); it cuts ML Kit's false "Check" flags by 28–66% on the samples, with every wrong Cell still flagged.
- 2026-12-20: owner accepted the ML Kit result on photos/002 under AC-44 (3 of 4 kinds, 85 Cells; held as its floor), and decided that "Move to lucky numbers" is refused while a Cell couldn't be read (spec Q9, Q17).
- 2026-12-20: owner confirmed that print only one of three reads couldn't read counts as blank (AC-18, ADR-0006).
- 2026-12-21: the Add card menu (AC-1 to AC-3) needs no ViewModel state (a Finished Game has no Game detail, Play has no "Add card"); it is UI only in PR 4 and PR 5. tasks.md notes it.
- 2026-12-21: the editor's import mode is a constructor argument (`ImportEditing`: session and key), not the plan's `CardEditorTarget.Import`; plan.md updated. Every save event in import mode writes into the import: drafts and duplicates are decided on "Save all".
- 2026-12-21: Android hands picked pages to the import screen through an in-memory `PendingImports` token (navigation can't carry them); if the app is ended meanwhile, `ImportPages.Unavailable` shows "can't read". CameraX 1.7.0 (`camera-camera2`, `-lifecycle`, `-view`), approved with the plan; camera pages are scaled to 2,400 px and never written.
- 2026-12-21: `PageCards` keeps a gray preview of each page (long side 1200) for the source region (AC-25a); only pages with a Card keep one; in memory only, released with the import (AC-41).

## Surprises / blockers
- 2026-12-21: Vision reads text on the iOS 26 simulator (not on older ones), so the iOS flow was checked there end to end. On it, lucky card 0064907 of pdfs/002 got one extra number and so came in as a regular Card with Missing Cells (the designed fallback; "Move to lucky numbers" fixes it).
- ML Kit can't read one watermark-crossed "15" on the lucky photo in any form (page, cleaned, Card crop 2×, Cell alone 3×), so that lucky Card comes in as regular with its blanks flagged (plan R2's safe failure).
- Vision returns no text in iOS simulators before iOS 26 (any image, any setting), so Vision is recorded on a Mac from the pages the iOS test writes; the simulator test checks rendering only.
- ML Kit glues a card row into one word ("101857", "44|5872"); the parser splits digit runs by column ranges, and finds columns by range votes instead of x clusters.
- Experiment fixtures (vision/page-N.json, t80, a3, …) are still untracked in commonTest/resources/ocr: deleting them was blocked in auto mode; they must not be committed.
- Kotlin/Native rejects commas in backticked test names: keep import test names comma-free.
- 2026-12-21, on the emulator: ML Kit flags about half of the right Cells "to check" (pdf001 155 of 300, pdf002 327 of 791; Vision 22 and 19). The cause is not confidence (no change at 0): ML Kit glues a row into one word, every split number is flagged, and the vote clears a flag only if one read was clean. Trusting a number all three reads agree on (or two, with one clean) keeps every wrong Cell flagged on all samples and cuts ML Kit's to 52 and 128 (Vision 14 and 17). Owner approved (2026-12-21) trusting three of three: done in PR 4, test-first, ADR-0006 amended.

## Follow-ups (from the PR 4 review, not blocking)
- Closing the camera with pages taken drops them without a prompt (the spec asks for none).
- The result message and the review summary join translated parts with ", "; one format string per shape would suit translators better.

## Next session should start by
- PR 5 on `feat/006-import-ios-ui`: /verify, then open PR 5. Next: PR 6 (wrap-up: ARCHITECTURE routes, spec status).
- `SampleAccuracyTest` now reports "right but flagged" per run (report only).
- PR 4: the lucky editor in import mode offers only library lucky Patterns to type through, not the ones this import will make (AC-30 still holds: Done finds or makes the Pattern). Offer the import's pending ones too if the owner wants them there.
- PR 3 review notes, accepted: the source region scales both axes by the width's scale (at most a pixel off, inside the margin).
