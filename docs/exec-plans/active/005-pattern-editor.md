# Exec plan 005: Pattern editor
Spec: ../../specs/005-pattern-editor/spec.md · Plan: ../../specs/005-pattern-editor/plan.md · Branch: feat/005-pattern-editor (5a), then one branch per PR

## Progress
- [x] 2026-12-14: tech debt #9 paid first (`core/database-testing`, PR #23)
- [x] 2026-12-14: spec approved (all open questions as proposed); plan approved, with the 3 → 4 migration
- [ ] 5a: storage, migration, Play and History reading custom Patterns
- [ ] 5b: `feature/patterns`
- [ ] 5c: screens on both platforms, tech debt #10

## Decision log
- 2026-12-14: custom Patterns are soft-deleted rows; a finished Game copies the custom Patterns it refers to at finish (plan: Approach). Chosen over Pattern versioning, which would have to re-point active Games and their wins on every edit.

## Surprises / blockers
- None yet.

## Next session should start by
- Reading this file and tasks.md, then continuing with the first unchecked task.
