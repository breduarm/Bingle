# Exec plan 008: Game and Card adjustments
Spec: ../../specs/008-game-card-adjustments/spec.md · Plan: ../../specs/008-game-card-adjustments/plan.md · Branches: feat/008-empty-cells-free (8a), feat/008-edit-game (8b), feat/008-launch-create-game (8c)

## Progress
- [x] 2026-12-14: spec approved (client answers: finished Games editable, the date editable, Create game at every launch with no active Games, option C for empty Cells); plan approved (no migration, no dependency)
- [ ] next: 8a, empty Cells as FREE

## Decision log
- 2026-12-14: one new spec for the three changes, replacing criteria of specs 001 and 002 (as spec 004 replaced part of 001 AC-5), rather than reopening the finished specs.
- 2026-12-14: the empty-Cell note (AC-14) is added to the client's option C as a safeguard; it never blocks Save.

## Surprises / blockers
- None yet.

## Next session should start by
- Continuing 8a on feat/008-empty-cells-free.
