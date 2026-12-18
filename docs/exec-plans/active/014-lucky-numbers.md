# Exec plan 014: lucky-numbers
Spec: ../../specs/014-lucky-numbers/spec.md · Branch: feat/014-lucky-numbers

## Progress
- [x] 2026-12-17: spec approved; plan approved (migration 4→5 deleting old lucky Cards, `room-testing` test dependency, `PatternNameRules` moved to `core/common`, built-in-named lucky Patterns keep the text of the language at creation)
- [ ] PR 1: core and data
- [ ] PR 2: shared domain and ViewModels
- [ ] PR 3: Android UI
- [ ] PR 4: iOS UI

## Decision log
- 2026-12-17: a Game's lucky Patterns are derived from its valid lucky Cards and won lucky Patterns, not stored (plan, Data).
- 2026-12-17: a new lucky shape is activated on save only once the Game's setup is done, so "no active Pattern" still means "setup not finished" (AC-33).

## Surprises / blockers
- …

## Next session should start by
- Reading this file, then `tasks.md`, and continuing with the first unchecked task.
