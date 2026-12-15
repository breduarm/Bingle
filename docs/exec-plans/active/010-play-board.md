# Exec plan 010: play-board
Spec: ../../specs/010-play-board/spec.md · Branch: feat/010-play-board (10a), then one per PR (10b portrait UI, 10c landscape)

## Progress
- [x] 2026-12-15: spec approved with the client's answers (Q1–Q9); plan approved, including removing the keypad and Undo tests in 10b once every rule still in force has a board test
- [x] 2026-12-15: 10a implemented test-first: `PlayDao.removeCall` (+ file-reopen test), `PlayRules.onTap`/`onRemove`, `TapNumberUseCase`, `PlayEvent.TapNumber`, `PlayUiState.board`/`isBoardEnabled`, `PlayMessage.Removed` (text on both platforms, since the message is shown today). Keypad and Undo untouched. `./gradlew build allTests` and the iOS build pass.
- [x] 2026-12-15: 10a review fixed: a kept win must hold at its own winning Call; a win that no longer holds at it is removed, and the same Card completing the reopened Pattern by another shape is announced again, as the client chose (spec AC-7 updated); same-key re-add pinned by a DAO test; a `removeCall` that finds no Call changes nothing; Undo waits for taps; tech debt #12 for deleted custom Patterns and the Card-edit path
- [x] 2026-12-15: 10a PR opened
- [ ] next: 10b (portrait UI, removing the keypad and Undo), once 10a is merged

## Decision log
- 2026-12-15: a win must hold at its own winning Call, or it is removed. The client chose (over keeping it quietly, moved to another Call) that the same Card completing the reopened Pattern by another shape is a new Bingo!, with the latest remaining Call, like any other Card (spec AC-7).
- 2026-12-15: removing a Call reuses `PlayRules.reconcile` (as for a Card edit), and stores the Call's removal and the win changes in one `PlayDao.removeCall` transaction; no migration, `seq` may have gaps.
- 2026-12-15: taps queue on the write `Mutex` (fair), and each decides call or remove on the snapshot it reads inside the lock.

## Surprises / blockers
- A new `PlayMessage` case breaks the exhaustive `when`/`switch` on both platforms, so 10a already carries the "B-7 removed" text, though nothing sends it until the board exists.

## Next session should start by
- Reading this file and tasks.md, then 10b.
