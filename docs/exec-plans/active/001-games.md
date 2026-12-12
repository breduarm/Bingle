# Exec plan 001: games
Spec: ../../specs/001-games/spec.md · Plan: ../../specs/001-games/plan.md · Branches: chore/code-skeleton (step 0), feat/001-games (steps 1a, 1b)

## Progress
- [x] 2026-12-12: spec approved (PR #3); plan and tasks approved
- [x] 2026-12-12: step 0 code skeleton built on `chore/code-skeleton`; allTests green on Android host + iOS simulator; both apps launch to a placeholder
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
- 2026-12-12: pinned versions: coroutines 1.11.0, datetime 0.8.0, serialization 1.13.0, Koin 4.2.2, Room 2.8.5, sqlite-bundled 2.6.2 (matches Room's sqlite), KSP 2.3.15, SKIE 0.10.16 (first release supporting Kotlin 2.4.21), navigation-compose 2.10.0, Turbine 1.2.1, Robolectric 4.18.1.
- 2026-12-12: convention plugins are binary plugins with `compileOnly` plugin deps (Now in Android style), so they don't clash with the root `apply false` aliases.
- 2026-12-12: ADR-0008 (Compose Navigation) drafted, then accepted by the owner.
- 2026-12-12: after review, `AppError.Storage` carries no `Throwable` (platform messages may hold PII); the catching boundary decides what to log.

## Surprises / blockers
- Room rejects a `@Database` with no entities, so `BingleDatabase` and its builders moved from step 0 to step 1a (small deviation from the plan, flagged to the human).
- `project.pbxproj` was re-serialized during a build (sections reordered, no setting changed). It was restored from git, and later `xcodebuild` runs left it untouched. Check `git status iosApp/iosApp.xcodeproj` before committing.
- KDoc treats `core/*` as the start of a nested comment; avoid `/*` inside comments.
- The JDK is 21, so `java.text.BreakIterator` supports extended grapheme clusters; the AC-19 risk on old JDKs does not apply to host tests.

## Next session should start by
- Once the skeleton PR merges: branch `feat/001-games` from `main` and start step 1a with the failing `GraphemeLengthTest`. Robolectric and Turbine are in the catalog but not yet applied to any module.
