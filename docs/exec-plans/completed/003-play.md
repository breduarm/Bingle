# Exec plan 003: play
Spec: ../../specs/003-play/spec.md · Plan: ../../specs/003-play/plan.md · Branch: feat/003-play (step 3a), then one branch each for 3b and 3c

## Progress
- [x] 2026-12-13: spec 003 approved (Q1–Q6 resolved with the proposed answers, PRs #13 and #14)
- [x] 2026-12-13: plan 003 approved by the owner, together with the DB migration 2 → 3 (auto-migration that adds `calls`, `active_patterns` and `wins`) and moving the Card ↔ entity mapping from `feature/cards` to `core/database`
- [x] 2026-12-13: step 3a on `feat/003-play`. Patterns, calls and win rules in `core/model`; the Card mapping moved to `core/database`; `CallEntity`, `ActivePatternEntity`, `WinEntity`, `PlayDao` and the v3 auto-migration; the empty `feature/play` module, wired into `sharedLogic`. `./gradlew build allTests` passes on the Android host and the iOS simulator, and the iOS app builds. Code review: no blockers; its points are fixed
- [x] 2026-12-13: PR #15 (3a) merged
- [x] 2026-12-13: step 3b on `feat/003-play-logic`. `CallEntry` and `PlayRules` written test-first, the repository, use cases, `PlayEntryViewModel` and `PlayViewModel` (tests for every AC in the plan), `playModule`, and the iOS `PlayViewModelStore`. Tech debt #8 paid. `./gradlew build allTests` passes on the Android host and the iOS simulator, and the iOS app builds
- [x] 2026-12-13: 3b code review: no blockers; every finding fixed (read failures, undo during a save, digits typed during a save, visibility, weak and missing tests, docs)
- [x] 2026-12-13: PR #16 (3b) merged
- [x] 2026-12-13: step 3c on `feat/003-play-ui`. Android `ui/play` (Play, call keypad, card grid, Pattern picker and All calls sheets, Bingo! dialog), the `Play(gameId)` route and Game detail's Play/Resume entry point; iOS `Features/Play` with the same screens, `.play(gameId)` and `onPlay`; strings on both platforms. `./gradlew build allTests` passes and the iOS app builds with no warnings. On the Android emulator: picker first, calls, "Not on any card", already called, Bingo! with the winning line outlined, back ignored on Bingo!, Keep playing, Undo removes the win, All calls newest first, Resume with the count
- [x] 2026-12-13: 3c code review: no blockers. Fixed: separate iOS "All calls" and "Patterns" buttons, VoiceOver announcements for Calls and messages, Dynamic Type for the large call and BINGO!, the iOS Play models created once (a throwaway `PlayViewModel` would reconcile wins), Bingo! shown on iOS only after a sheet closes (AC-29), TalkBack pane title on Bingo!, the message live region always composed, close buttons on the iOS sheets, the localized "Won" chip, a `primaryButton` size token, and more previews
- [x] 2026-12-13: PR #17 (3c) merged; spec 003 Done, plan archived
- [ ] open: the iOS walk-through (AC-29 Bingo! after the picker, VoiceOver) and the 36-Card and small-screen runs are not confirmed

## Decision log
- 2026-12-13: new `feature/play` module. Game detail composes its Play entry point in the app layer from `PlayEntryViewModel`, keeping `feature → core` only.
- 2026-12-13: patterns (`WinPattern`, built-ins) and win rules (marks, completion per kind) are data and pure functions in `core/model`, because specs 004 and 005 need them.
- 2026-12-13: marks are derived from the Calls, never stored. Wins are stored, with cascading foreign keys to their Call and their Card, so undo (AC-22) and Card delete (AC-32) remove them in the database.
- 2026-12-13: the Card ↔ entity mapping moves to `core/database`, so `feature/play` reads Cards without depending on `feature/cards` and the Cells encoding exists once.
- 2026-12-13: in-app call keypad, and the Pattern picker is a sheet in Play driven by `PlayViewModel`.

- 2026-12-13 (3a): `core/database` takes `api(core:model)`, not `implementation` as the plan said, because the public `toEntity()`/`toCard()` expose `BingoCard`. The plan is corrected.
- 2026-12-13 (3a): `PlayDao` is an abstract class whose single-row helpers are `internal`, so other modules can only write through its transactions.
- 2026-12-13 (3a): a win's `gameId` must be its Card's Game. The database can't enforce that without a schema change, so 3b's repository checks it. A duplicate win aborts the whole transaction, so `PlayRules` emits wins only for a (Card, Pattern) not yet won.
- 2026-12-13 (3a): the migration test helper `writeVersion1Database` became `writeDatabase(name, statements)` with frozen `VERSION_1_SQL` and `VERSION_2_SQL`.

- 2026-12-13 (3b): `kotlin-test-junit` (already in the catalog) added to `core/testing` androidMain, approved by the owner. It is needed for `MainDispatcherTest`'s `@BeforeTest`/`@AfterTest` on Android.
- 2026-12-13 (3b): combining four DAO flows could emit a Call without its wins, and reconcile would then store that win twice. `PlayDao.observePlayChanges` is a change signal, and `loadPlay` reads everything in one transaction. A test checks that a Card edit, which changes no count, still emits.
- 2026-12-13 (3b): `PlayViewModel` reads a fresh snapshot inside its lock before every write or reconcile, so a double tap or a queued reconcile never acts on state from before a Call. A confirm clears the entry at once, so a second tap finds nothing to call.
- 2026-12-13 (3b): `PlayDao`'s helpers are `protected` instead of `internal`: callable only from the DAO and its subclasses, so callers still write through the transactions, and a test can subclass the DAO for wiring tests. The win-belongs-to-the-Game check is in the use cases, which hold the snapshot.
- 2026-12-13 (3b): the Bingo! dialog counts a win's own Call when finding its cells, so it never flickers before the snapshot catches up. After each reconcile, it drops any win that is no longer stored.

- 2026-12-13 (3b, review): a failed read inside the lock shows an error instead of escaping `viewModelScope`. Undo is blocked while a Call or an Undo is saving. The keypad keeps taking digits during a save, and a failed or rejected Call restores its digits only if nothing new was typed. The five pure domain types are `internal`, as in the other features, so Swift doesn't see them. Active Pattern ids the catalog doesn't know are ignored.
- 2026-12-13 (3b): `PlayViewModel.uiState` uses `SharingStarted.Eagerly`, not `WhileSubscribed(5_000)`, because `init` already collects the snapshot to reconcile wins.

- 2026-12-13 (3c): the UI formats text per platform: "B-7", "Card N", pattern names and plurals live in `strings.xml` and `Localizable.xcstrings`. Play's title is the Game nickname from `GameDetailViewModel`, composed in the app layer.
- 2026-12-13 (3c): a won Pattern chip uses the primary tone plus the word "Won", not the error tone `BingleTag` uses for "emphasized", because a win is not an error.
- 2026-12-13 (3c): a marked Cell is a filled dauber circle, and a Cell in a winning shape gets a thick outline, so neither state relies on color alone.

- 2026-12-13 (3c, review): on iOS, `PlayView` creates its models in `onAppear`, not in `init`, because `PlayViewModel` writes as it starts. The Bingo! cover is driven by local state that turns on only when no sheet is up, since SwiftUI can drop a cover presented in the same update that dismisses a sheet.

## Surprises / blockers
- None yet.

## Next session should start by
- Spec 004 (game-history: finish a game, list finished games, read-only finished-game view). It has no spec yet, so draft one with the `spec-writer` subagent first. The screen flow already places "Finish game" as an action on Play.
