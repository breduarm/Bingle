# Exec plan 001: games
Spec: ../../specs/001-games/spec.md · Plan: ../../specs/001-games/plan.md · Branches: chore/code-skeleton (step 0), feat/001-games (steps 1a, 1b)

## Progress
- [x] 2026-12-12: spec approved (PR #3); plan and tasks approved
- [ ] step 0: code skeleton (`chore/code-skeleton`)
- [ ] step 1a: shared code (`feat/001-games`)
- [ ] step 1b: Android and iOS screens

## Decision log
- 2026-12-12: the human approved the plan, including:
  - the dependency list: coroutines, kotlinx-datetime, Room KMP + bundled SQLite + KSP, Koin, lifecycle-viewmodel, SKIE, Compose Navigation + kotlinx-serialization, Turbine, Robolectric;
  - accepting ADR-0003/0004/0005 and writing a navigation ADR;
  - deleting the template code;
  - a nullable `finishedAt` column in schema v1;
  - splitting 001 into PRs 1a and 1b;
  - moving CI, ktlint and Konsist to a follow-up chore.

## Surprises / blockers
- None yet.

## Next session should start by
- Checking which step 0 tasks in `../../specs/001-games/tasks.md` are ticked, then carrying on from the first unticked one on `chore/code-skeleton`.
