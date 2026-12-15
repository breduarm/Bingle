# Exec plan 009: delete-games
Spec: ../../specs/009-delete-games/spec.md · Branch: feat/009-delete-game (9a), feat/009-swipe-delete (9b), feat/009-delete-all (9c)

## Progress
- [x] 2026-12-14: spec approved with the client's answers (Q1–Q5); plan approved
- [x] 2026-12-14: 9a implemented: DAO delete + contents (cascade proven by `GameDaoTest`), games and history use cases and ViewModels, Android ⋮ menu + dialogs, iOS `Menu` + alerts. `./gradlew build allTests` and the iOS build pass.
- [x] 2026-12-14: 9a code review fixed (iOS `Int32` plural keys, no "not found" while deleting, confirm only from an open prompt, actions blocked while deleting, shared delete UI moved to the design system); emulator checked by the agent, iOS simulator checked by the owner
- [x] 2026-12-14: 9a merged (PR #33)
- [x] 2026-12-14: 9b implemented on `feat/009-swipe-delete`: `HomeEvent`/`HistoryEvent.DeleteGame` (at once, once per row in flight), `DeleteFailed` effects; Android `SwipeToRevealRow`; iOS `DeleteSwipeAction`. Emulator: a fling stops at the button, a second row closes the first, a tap on an open row closes it, Delete removes the Game at once.
- [x] 2026-12-14: 9b review fixed: TalkBack's "Delete" action moved onto the focused (clickable) node; a tap while any row is open or mid-swipe only closes it, as on iOS; RTL checked on the emulator with a per-app Arabic locale
- [x] 2026-12-14: 9b iOS, TalkBack and VoiceOver checked by the owner
- [x] 2026-12-14: 9b merged (PR #34)
- [x] 2026-12-14: 9c implemented on `feat/009-delete-all`: `GameDao.deleteAll`/`observeCounts` (DAO test: everything under every Game goes, custom Patterns stay), `DeleteRules.showsDeleteAll`, `DeleteAllGamesUseCase`, `DeleteAllGamesViewModel`; Settings "Data" section, warning, error and confirmation on both platforms. Tech debt #11 paid: one `FakeGameDao` in `core/database-testing`. Emulator: the section shows with 3 Games, the warning reads "2 active games and 1 finished game", Cancel keeps everything.
- [x] 2026-12-14: 9c review fixed: iOS alerts use read-only bindings (a setter sent "dismissed" before "Delete all" and cancelled it); a warning closes for good when the section hides; the VoiceOver announcement waits for the alert to close; `AppModulesTest` resolves `DeleteAllGamesViewModel`; tech debt #7 notes the hidden-on-error read
- [x] 2026-12-14: "Delete all" checked by the owner on Android and iOS
- [x] 2026-12-14: spec 009 Done; this plan moved to `completed/` with the 9c PR

## Decision log
- 2026-12-14: a read error of the Game counts hides "Delete all games" rather than showing an error: Settings still works, and nothing can be deleted by mistake.
- 2026-12-14: the agent didn't confirm "Delete all" on the emulator, since it would delete the owner's test Games; that path is covered by `DeleteAllGamesViewModelTest` and `GameDaoTest` and left to the owner's check.
- 2026-12-14: delete is `DELETE FROM games …`, relying on the existing `ON DELETE CASCADE` foreign keys; no migration.
- 2026-12-14: "Edit game" stays a visible top-bar button; "Delete game" goes in a ⋮ menu beside it.
- 2026-12-14: icons are vector drawables in `sharedUI` resources, not an icons library.
- 2026-12-14: the prompt's counts live on each screen's `Content` (no shared prompt type): same-named Kotlin types in two features come out mangled in Swift.
- 2026-12-14: a failed delete shows an alert, not a snackbar: no screen uses snackbars yet, and an alert matches Card and Pattern delete.

## Surprises / blockers
- `adb shell settings put global debug.force_rtl 1` doesn't apply until the system restarts. `adb shell cmd locale set-app-locales com.beam.bingle --locales ar` (then `--locales ""`) does, for the app alone.
- Kotlin/Native rejects commas in backticked test names; three new tests were renamed after the iOS test compile failed.

## Next session should start by
- Nothing: spec 009 is done. The roadmap continues with spec 010 (Play redesign), then 006 (import).
