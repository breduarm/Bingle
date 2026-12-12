# Exec plan 001: games
Spec: ../../specs/001-games/spec.md · Plan: ../../specs/001-games/plan.md · Branches: chore/code-skeleton (step 0), feat/001-games (steps 1a, 1b)

## Progress
- [x] 2026-12-12: spec approved (PR #3); plan and tasks approved
- [x] 2026-12-12: step 0 code skeleton built on `chore/code-skeleton`; allTests green on Android host + iOS simulator; both apps launch to a placeholder
- [x] 2026-12-12: step 1a shared code on `feat/001-games`, test-first: 53 tests, each green on the Android host and the iOS simulator (grapheme, nickname, today, create use case, DAO, repository, 3 ViewModels, Koin graph); iOS app builds with `feature/games` exported
- [x] 2026-12-12: step 1b screens on `feat/001-games-ui`. Android was checked by hand end to end on an API 35 emulator. On iOS, the app builds and Home renders; the owner then checked the remaining manual items (the iOS flow and the API 26 check) and reported all passing

- [x] 2026-12-12: PR #6 merged; spec 001 Done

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

- 2026-12-12 (1a): API changes from the plan's signatures, behavior unchanged. They are recorded in plan.md under "As built in step 1a": `create(game)`, `CreateGameResult`, `NicknameValidation`, no Home/GameDetail events, and a live nickname counter in the UI state.
- 2026-12-12 (1a): the Koin graph test resolves every ViewModel in commonTest (both platforms) instead of `verify()`, which is JVM-only.
- 2026-12-12 (1a): the human chose **minSdk 26** (Android 8.0) over core library desugaring. kotlinx-datetime needs `java.time`, which only exists from API 26. This adds no dependency, and API 26's ICU (Unicode 9) also counts emoji ZWJ sequences as one character, as AC-19 requires.
- 2026-12-12 (1a): Android host DAO tests use Robolectric's framework SQLite. The bundled driver ships Android native libraries only, and they can't load on the JVM host. iOS tests and both production apps use the bundled driver.

- 2026-12-12 (1b): UI-facing IDs are Strings (`GameRow`, `NavigateToDetail(gameId)`), because Kotlin value classes reach Swift as opaque `id`.
- 2026-12-12 (1b): no icon library (it would be a new dependency). The screens use text buttons.
- 2026-12-12 (1b): iOS Create game is a sheet rather than a push, so swipe-down cancel works and can be turned off while saving.

## Surprises / blockers
- Room rejects a `@Database` with no entities, so `BingleDatabase` and its builders moved from step 0 to step 1a (small deviation from the plan, flagged to the human).
- `project.pbxproj` was re-serialized during a build (sections reordered, no setting changed). It was restored from git, and later `xcodebuild` runs left it untouched. Check `git status iosApp/iosApp.xcodeproj` before committing.
- `xcodebuild` re-sorts `project.pbxproj` whenever a new Swift file or folder appears under the synchronized group. It is only a reorder: restore it with `git checkout`, and the next build leaves it alone.
- KDoc treats `core/*` as the start of a nested comment; avoid `/*` inside comments.
- The JDK is 21, so `java.text.BreakIterator` supports extended grapheme clusters; the AC-19 risk on old JDKs does not apply to host tests. On devices, `BreakIterator` uses the platform ICU. With minSdk 26 (ICU 58, Unicode 9) emoji ZWJ sequences should count as one; still to confirm on an API 26 emulator in 1b.
- Review of 1a found that kotlinx-datetime needs `java.time` (API 26+) on Android, but minSdk was 24 with no desugaring, so the date code would crash on Android 7.x. Resolved: minSdk raised to 26 (see the decision log).

## Next session should start by
- Nothing: spec 001 is complete. Spec 002 (cards-manual) gets its own exec plan.
