# Exec plan 013: play-round-polish
Spec: ../../specs/013-play-round-polish/spec.md · Plan: ../../specs/013-play-round-polish/plan.md · Branches: feat/013-play-round-polish (PR 1), feat/013-android-ui (PR 2)

## Progress
- [x] 2026-12-16: spec approved (Q1–Q7 resolved by the owner), plan approved
- [x] 2026-12-16: PR 1: all shared logic (save on each tap, Card detail state and delete, won Cells) + the picker sheet on Android and iOS; code review fixes (glow after an edit, revert on a failed read, reopening while a tap saves)
- [x] 2026-12-16: PR 2: Android Card detail (landscape side by side, Play's scroll kept while open) and the gold glow (one remembered clock, halo inside the Cell gap, sparkle on full-size Cards only, live "Remove animations"); code review fixes
- [ ] next: PR 3, iOS Card detail and gold glow

## Decision log
- 2026-12-16: Card detail is state of `PlayViewModel` (not its own ViewModel), so Play stays the single owner of win reconciliation and the Bingo! dialog shows over Card detail (plan, Approach 2).
- 2026-12-16: `PlayEvent.ConfirmPicker` is removed; its tests are rewritten as toggle tests with the same expectations (plan R3).

- 2026-12-16: PR 1 includes the picker sheet UI on both platforms: removing `PlayEvent.ConfirmPicker` breaks both UIs otherwise.
- 2026-12-16: on iOS the Bingo! dialog for a tap's win is presented from inside the picker sheet (a cover can't show over a sheet from the screen under it).
- 2026-12-16: a pattern save on a Game finished meanwhile is a quiet no-op (spec 004 AC-6), not a save error.
- 2026-12-16: a won Cell's dauber turns gold with a near-black number, instead of the star mark in plan R4: on the device the outline alone was too faint. R4 updated.
- 2026-12-16: no sparkle on the Cards row's small Cells (about 17dp): it covered the number. The halo and gold border carry the win there.

## Surprises / blockers
- Kotlin/Native rejects commas in backticked test names: the iOS test compile fails, the Android one doesn't.
- The usual emulator (Pixel9ProXLAPI35) had a full /data partition; PR 1's UI check used Small_Phone_API_34. It was wiped before PR 2.
- A FREE Cell outside the center never counts on a lucky-numbers Card (WinRules), and a win is only found on a Call that marks the Card: worth knowing when setting up a test bingo.

## Next session should start by
- Reading tasks.md: next is the iOS UI block (WinGlow.swift, CardDetailView). Mirror Android's choices: gold dauber, no sparkle on small Cards, landscape side by side.
