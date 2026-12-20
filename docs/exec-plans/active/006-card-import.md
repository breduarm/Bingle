# Exec plan 006: card import
Spec: ../../specs/006-card-import/spec.md · Plan: ../../specs/006-card-import/plan.md · Branch: feat/006-card-import

## Progress
- [x] 2026-12-20: spec approved (PR #58), plan approved by the owner with its 7 approval items
- [ ] PR 1: core, data and import domain
- [ ] PR 2: parser, platform readers, sample tests
- [ ] PR 3: shared ViewModels
- [ ] PR 4: Android UI
- [ ] PR 5: iOS UI
- [ ] PR 6: wrap-up

## Decision log
- 2026-12-20: the owner approved ML Kit bundled Latin model, CameraX, the iOS camera usage string, kotlinx-serialization in feature/cards tests, the `?` token for `Cell.Missing` (no migration), ADR-0006 Accepted with changes (no embedded PDF text, rotation retry, camera choices), and an Android device test source set for fixture recording.
- 2026-12-20: import lives in `feature/cards` (package `importing`): it reuses the Card editor and lucky Pattern rules, and feature → feature is not allowed.

## Surprises / blockers
- …

## Next session should start by
- Reading tasks.md and continuing PR 1 from the first unchecked task.
