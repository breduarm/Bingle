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

## Surprises / blockers
- Kotlin/Native rejects commas in backticked test names: keep import test names comma-free.
- Open for the owner: "Move to lucky numbers" makes an unreadable Cell FREE (AC-31 says empty Cells become FREE). Asked whether to refuse the move while a Cell is unreadable.

## Next session should start by
- Reading tasks.md and starting PR 2 (parser, platform readers, sample tests) from the first unchecked task.
- In PR 3's editor review mode, an emptied regular Cell must say "kept as missing", not "saved as FREE" (AC-29).
