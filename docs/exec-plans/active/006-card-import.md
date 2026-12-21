# Exec plan 006: card import
Spec: ../../specs/006-card-import/spec.md · Plan: ../../specs/006-card-import/plan.md · Branch: feat/006-card-import

## Progress
- [x] 2026-12-20: spec approved (PR #58), plan approved by the owner with its 7 approval items
- [x] 2026-12-20: PR 1 (core, data and import domain): `Cell.Missing`, `ImportKind`, `ImportReview`, `SaveImportUseCase`, `PatternDao.saveImport`; code review fixes applied; /verify green
- [ ] PR 2: parser, platform readers, sample tests
- [ ] PR 3: shared ViewModels
- [ ] PR 4: Android UI
- [ ] PR 5: iOS UI
- [ ] PR 6: wrap-up

## Decision log
- 2026-12-20: the owner approved ML Kit bundled Latin model, CameraX, the iOS camera usage string, kotlinx-serialization in feature/cards tests, the `?` token for `Cell.Missing` (no migration), ADR-0006 Accepted with changes (no embedded PDF text, rotation retry, camera choices), and an Android device test source set for fixture recording.
- 2026-12-20: import lives in `feature/cards` (package `importing`): it reuses the Card editor and lucky Pattern rules, and feature → feature is not allowed.
- 2026-12-20: owner approved three reads per page (as is, fixed ink threshold 80, per-region threshold at 0.3 between ink and paper) merged by a per-Cell vote, with the cleaning in shared Kotlin (a change to plan R1; ADR-0006 amended).
- 2026-12-20: owner accepted the ML Kit result on photos/002 under AC-44 (3 of 4 kinds, 85 Cells; held as its floor), and decided that "Move to lucky numbers" is refused while a Cell couldn't be read (spec Q9, Q17).
- 2026-12-20: owner confirmed that print only one of three reads couldn't read counts as blank (AC-18, ADR-0006).

## Surprises / blockers
- ML Kit can't read one watermark-crossed "15" on the lucky photo in any form (page, cleaned, Card crop 2×, Cell alone 3×), so that lucky Card comes in as regular with its blanks flagged (plan R2's safe failure).
- Vision returns no text in the iOS simulator (any image, any setting), so Vision is recorded on a Mac from the pages the iOS test writes; the simulator test checks rendering only.
- ML Kit glues a card row into one word ("101857", "44|5872"); the parser splits digit runs by column ranges, and finds columns by range votes instead of x clusters.
- Experiment fixtures (vision/page-N.json, t80, a3, …) are still untracked in commonTest/resources/ocr: deleting them was blocked in auto mode; they must not be committed.
- Kotlin/Native rejects commas in backticked test names: keep import test names comma-free.
- Open for the owner: "Move to lucky numbers" makes an unreadable Cell FREE (AC-31 says empty Cells become FREE). Asked whether to refuse the move while a Cell is unreadable.

## Next session should start by
- PR 2 on `feat/006-import-parser` (not committed yet): only the ML Kit lucky photo misses AC-44. Cell and Card-region re-reads were tried and dropped (they fixed nothing). Owner accepted the ML Kit lucky photo exception and the Unreadable move rule (2026-12-20). PR 2 opened. Next session: PR 3 (shared ViewModels) from tasks.md.
- In PR 3's editor review mode, an emptied regular Cell must say "kept as missing", not "saved as FREE" (AC-29).
