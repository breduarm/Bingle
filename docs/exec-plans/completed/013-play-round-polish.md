# Exec plan 013: play-round-polish
Spec: ../../specs/013-play-round-polish/spec.md · Plan: ../../specs/013-play-round-polish/plan.md · Branches: feat/013-play-round-polish (PR 1), feat/013-android-ui (PR 2), feat/013-ios-ui (PR 3)

## Progress
- [x] 2026-12-16: spec approved (Q1–Q7 resolved by the owner), plan approved
- [x] 2026-12-16: PR 1: all shared logic (save on each tap, Card detail state and delete, won Cells) + the picker sheet on Android and iOS; code review fixes (glow after an edit, revert on a failed read, reopening while a tap saves)
- [x] 2026-12-16: PR 2: Android Card detail (landscape side by side, Play's scroll kept while open) and the gold glow (one remembered clock, halo inside the Cell gap, sparkle on full-size Cards only, live "Remove animations"); code review fixes
- [x] 2026-12-16: PR 3: iOS Card detail and gold glow; Play's state is now observed for the model's lifetime
- [x] 2026-12-16: PRs #49, #50, #51 merged; the client approved the Spanish strings (AC-23); the owner checked TalkBack
- [x] 2026-12-16: wrap-up: screen flow, GLOSSARY "Card detail", spec Done, this plan moved to completed
- [ ] open: the owner runs a 36-Card Game on a device (glow performance, AC-22)
- [ ] open: iOS landscape for Card detail and Play: rotating did nothing in the owner's check. The app allows landscape on iPhone (built Info.plist) and nothing in Swift locks it; checking whether the device's Portrait Orientation Lock was on

## Decision log
- 2026-12-16: Card detail is state of `PlayViewModel` (not its own ViewModel), so Play stays the single owner of win reconciliation and the Bingo! dialog shows over Card detail (plan, Approach 2).
- 2026-12-16: `PlayEvent.ConfirmPicker` is removed; its tests are rewritten as toggle tests with the same expectations (plan R3).

- 2026-12-16: PR 1 includes the picker sheet UI on both platforms: removing `PlayEvent.ConfirmPicker` breaks both UIs otherwise.
- 2026-12-16: on iOS the Bingo! dialog for a tap's win is presented from inside the picker sheet (a cover can't show over a sheet from the screen under it).
- 2026-12-16: a pattern save on a Game finished meanwhile is a quiet no-op (spec 004 AC-6), not a save error.
- 2026-12-16: a won Cell's dauber turns gold with a near-black number, instead of the star mark in plan R4: on the device the outline alone was too faint. R4 updated.
- 2026-12-16: no sparkle on the Cards row's small Cells (about 17dp): it covered the number. The halo and gold border carry the win there.
- 2026-12-16: on iOS, "Edit" opens the Card editor as a full-screen cover from Play (plan said "pushes the Card editor route", but iOS has no such route: the editor is a cover everywhere, so no swipe skips its leave prompt).

## Surprises / blockers
- Kotlin/Native rejects commas in backticked test names: the iOS test compile fails, the Android one doesn't.
- The usual emulator (Pixel9ProXLAPI35) had a full /data partition; PR 1's UI check used Small_Phone_API_34. It was wiped before PR 2.
- iOS: `.task { await model.observe() }` is cancelled when a screen is pushed over Play, so Card detail (drawn from Play's state) froze: no delete prompt, no update after an edit. `PlayModel.startObserving()` now runs for the model's lifetime.
- A FREE Cell outside the center never counts on a lucky-numbers Card (WinRules), and a win is only found on a Call that marks the Card: worth knowing when setting up a test bingo.

## Next session should start by
- The two open checks above. Otherwise spec 013 is done; next is spec 006 (import), when the owner says go.
