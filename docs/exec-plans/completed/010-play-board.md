# Exec plan 010: play-board
Spec: ../../specs/010-play-board/spec.md · Branch: feat/010-play-board (10a), then one per PR (10b portrait UI, 10c landscape)

## Progress
- [x] 2026-12-15: spec approved with the client's answers (Q1–Q9); plan approved, including removing the keypad and Undo tests in 10b once every rule still in force has a board test
- [x] 2026-12-15: 10a implemented test-first: `PlayDao.removeCall` (+ file-reopen test), `PlayRules.onTap`/`onRemove`, `TapNumberUseCase`, `PlayEvent.TapNumber`, `PlayUiState.board`/`isBoardEnabled`, `PlayMessage.Removed` (text on both platforms, since the message is shown today). Keypad and Undo untouched. `./gradlew build allTests` and the iOS build pass.
- [x] 2026-12-15: 10a review fixed: a kept win must hold at its own winning Call; a win that no longer holds at it is removed, and the same Card completing the reopened Pattern by another shape is announced again, as the client chose (spec AC-7 updated); same-key re-add pinned by a DAO test; a `removeCall` that finds no Call changes nothing; Undo waits for taps; tech debt #12 for deleted custom Patterns and the Card-edit path
- [x] 2026-12-15: 10a PR #36 merged
- [x] 2026-12-15: 10b: keypad and Undo removed from shared logic, data and tests (keypad-only and Undo-only tests deleted; the rest now tap the board; Undo's rules kept as board tests: removing the last Call with its win, back to no Calls). `CallBoard`/`CallBoardView`, the strip, and the fixed Cards row of compact Cards (96dp/pt) on both platforms; `CallKeypad.kt` and `CallKeypadView.swift` deleted. Android checked on the emulator (~400dp wide): 4 whole Cards and part of a 5th, taps call and remove. iOS builds and runs on the iPhone 17 Pro Max simulator (layout not driven from the shell; 8 + 4×96 + 3×8 = 416pt of 440). Review fixed: "not called" spoken on both platforms, iOS 48pt All calls and OK, compact Card text at a fixed size on both (it no longer grows with the font scale, which clipped it), iOS board color tokens, a called number's outline on both, `★` in the string catalogs, stale keypad comments
- [x] 2026-12-15: 10b PR #37 merged after the client's checks
- [x] 2026-12-15: 10c: side by side when wider than tall on both platforms (Android `BoxWithConstraints`, iOS `GeometryReader`): the board on the start side; the chips, the strip and the Cards row on the other, which scrolls if the screen is short. Android rotated on the emulator during play, both ways: the Calls, marks and wins stay. iOS builds; rotation left to the client's check

## Decision log
- 2026-12-15: a win must hold at its own winning Call, or it is removed. The client chose (over keeping it quietly, moved to another Call) that the same Card completing the reopened Pattern by another shape is a new Bingo!, with the latest remaining Call, like any other Card (spec AC-7).
- 2026-12-15: removing a Call reuses `PlayRules.reconcile` (as for a Card edit), and stores the Call's removal and the win changes in one `PlayDao.removeCall` transaction; no migration, `seq` may have gaps.
- 2026-12-15: taps queue on the write `Mutex` (fair), and each decides call or remove on the snapshot it reads inside the lock.

## Surprises / blockers
- A new `PlayMessage` case breaks the exhaustive `when`/`switch` on both platforms, so 10a already carries the "B-7 removed" text, though nothing sends it until the board exists.

## Next session should start by
- Nothing: spec 010 is done (10c PR #38 merged 2026-12-15; the client checked iOS rotation and the 10b manual checks). The roadmap continues with spec 006 (import).
