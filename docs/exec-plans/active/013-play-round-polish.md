# Exec plan 013: play-round-polish
Spec: ../../specs/013-play-round-polish/spec.md · Plan: ../../specs/013-play-round-polish/plan.md · Branch: feat/013-play-round-polish

## Progress
- [x] 2026-12-16: spec approved (Q1–Q7 resolved by the owner), plan approved
- [x] 2026-12-16: PR 1: all shared logic (save on each tap, Card detail state and delete, won Cells) + the picker sheet on Android and iOS; code review fixes (glow after an edit, revert on a failed read, reopening while a tap saves)
- [ ] next: PR 2, Android Card detail and gold glow

## Decision log
- 2026-12-16: Card detail is state of `PlayViewModel` (not its own ViewModel), so Play stays the single owner of win reconciliation and the Bingo! dialog shows over Card detail (plan, Approach 2).
- 2026-12-16: `PlayEvent.ConfirmPicker` is removed; its tests are rewritten as toggle tests with the same expectations (plan R3).

- 2026-12-16: PR 1 includes the picker sheet UI on both platforms: removing `PlayEvent.ConfirmPicker` breaks both UIs otherwise.
- 2026-12-16: on iOS the Bingo! dialog for a tap's win is presented from inside the picker sheet (a cover can't show over a sheet from the screen under it).
- 2026-12-16: a pattern save on a Game finished meanwhile is a quiet no-op (spec 004 AC-6), not a save error.

## Surprises / blockers
- Kotlin/Native rejects commas in backticked test names: the iOS test compile fails, the Android one doesn't.
- The usual emulator (Pixel9ProXLAPI35) has a full /data partition; the UI check used Small_Phone_API_34.

## Next session should start by
- Reading tasks.md: next is the Android UI block (WinGlow, Card detail).
