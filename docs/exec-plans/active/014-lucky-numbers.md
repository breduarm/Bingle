# Exec plan 014: lucky-numbers
Spec: ../../specs/014-lucky-numbers/spec.md · Branch: feat/014-lucky-numbers

## Progress
- [x] 2026-12-17: spec approved; plan approved (migration 4→5 deleting old lucky Cards, `room-testing` test dependency, `PatternNameRules` moved to `core/common`, built-in-named lucky Patterns keep the text of the language at creation)
- [x] 2026-12-17: PR 1 core and data: kinds stored, lucky built-ins, `LuckyPatterns`, `WinRules`, schema v5 + `MIGRATION_4_5`, `PatternDao.saveLuckyCard`, `PatternNameRules` in `core/common`, docs
- [ ] PR 2: shared domain and ViewModels
- [ ] PR 3: Android UI
- [ ] PR 4: iOS UI

## Decision log
- 2026-12-17: a Game's lucky Patterns are derived from its valid lucky Cards and won lucky Patterns, not stored (plan, Data).
- 2026-12-17: a new lucky shape is activated on save only once the Game's setup is done, so "no active Pattern" still means "setup not finished" (AC-33).
- 2026-12-17: `room-testing` was **not** added after all: `core/database` already tests migrations by writing a real older file (`VERSION_n_SQL` + `writeDatabase`) and opening it with Room, so 4 → 5 uses the same harness (`VERSION_4_SQL`). No new dependency.
- 2026-12-17: `saveLuckyCard` lives in `PatternDao`, not `CardDao` (an interface, no transactions), so the lucky name and shape uniqueness checks are in one place.
- 2026-12-17: until PR 2, every Card is saved as regular and the regular editor shows no lucky tag (spec 014 AC-8).

## Surprises / blockers
- …

## Next session should start by
- Reading this file, then `tasks.md`, and continuing with PR 2 (shared domain and ViewModels).
