# Exec plan 009: delete-games
Spec: ../../specs/009-delete-games/spec.md · Branch: feat/009-delete-game (9a), then one branch per PR (9b swipe, 9c delete all)

## Progress
- [x] 2026-12-14: spec approved with the client's answers (Q1–Q5); plan approved
- [x] 2026-12-14: 9a implemented: DAO delete + contents (cascade proven by `GameDaoTest`), games and history use cases and ViewModels, Android ⋮ menu + dialogs, iOS `Menu` + alerts. `./gradlew build allTests` and the iOS build pass.
- [x] 2026-12-14: 9a code review fixed (iOS `Int32` plural keys, no "not found" while deleting, confirm only from an open prompt, actions blocked while deleting, shared delete UI moved to the design system); emulator checked by the agent, iOS simulator checked by the owner
- [ ] next: 9a PR; then 9b (swipe)

## Decision log
- 2026-12-14: delete is `DELETE FROM games …`, relying on the existing `ON DELETE CASCADE` foreign keys; no migration.
- 2026-12-14: "Edit game" stays a visible top-bar button; "Delete game" goes in a ⋮ menu beside it.
- 2026-12-14: icons are vector drawables in `sharedUI` resources, not an icons library.
- 2026-12-14: the prompt's counts live on each screen's `Content` (no shared prompt type): same-named Kotlin types in two features come out mangled in Swift.
- 2026-12-14: a failed delete shows an alert, not a snackbar: no screen uses snackbars yet, and an alert matches Card and Pattern delete.

## Surprises / blockers
- Kotlin/Native rejects commas in backticked test names; three new tests were renamed after the iOS test compile failed.

## Next session should start by
- Reading this file and tasks.md, then continuing 9a.
