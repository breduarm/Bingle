# Tech Debt Tracker

These are deliberate shortcuts and deferred work. Each entry needs a reason and a trigger for when to pay it back.

| # | Item | Why deferred | Pay back when | Added |
|---|---|---|---|---|
| 1 | ~~Code skeleton: `build-logic`, `core/*`, Koin, SKIE, umbrella export (ADR-0002…0005)~~ **Paid 2026-12-12** (`chore/code-skeleton`) | We set up the agentic workflow first and left the code layout for later | Before spec 001 starts | 2026-11-07 |
| 2 | Spotless/ktlint + detekt + Konsist are not configured yet. Standards are enforced by review only | Depends on #1 | Follow-up chore right after the skeleton PR (kept out to keep that PR reviewable; agreed in plan 001) | 2026-11-07 |
| 3 | No CI workflow (`.github/workflows/ci.yml`) | Needs a stable module layout first. Pin the JDK toolchain (21) at the same time: AC-19 grapheme tests need JDK 20+ | Same follow-up chore as #2 | 2026-11-07 |
| 4 | Skills `new-feature` (module scaffold) and `swiftui-screen` (SKIE wiring pattern) | They depend on the code skeleton's conventions | After spec 001 step 1a, once a real feature module shows the pattern to scaffold | 2026-11-07 |
| 5 | Format-on-edit hook in `.claude/settings.json` | Needs Spotless (#2) | With #2 | 2026-11-07 |
| 6 | No edit or delete for a Game in the MVP. Delete matters most, so a Game created by mistake can be removed | Spec 001 is kept to create, list, and open | When a later spec adds Game edit/delete (not scheduled yet) | 2026-12-12 |
| 7 | No logger: `DefaultGameRepository` and `DefaultCardRepository` map storage exceptions to `AppError.Storage` without logging them (the message may contain user data). The list ViewModels (`HomeViewModel`, `GameDetailViewModel`, `CardListViewModel`) also turn a failed read into an Error state in `.catch` without logging it. Spec 003 adds the same pattern in `DefaultPlayRepository`, `PlayViewModel` (its `.catch` and `freshData()`) and `PlayEntryViewModel` | `core/common` logging is Target, not built yet. This is a deliberate, tracked exception to kotlin.md "never swallow an exception silently" | When `core/common` gets a PII-safe logger | 2026-12-12 |
| 8 | ~~`MainDispatcherTest` (swaps `Dispatchers.Main` for ViewModel tests) is copied in `feature/games` and `feature/cards` `commonTest`~~ **Paid 2026-12-13** (`feat/003-play-logic`: moved to `core/testing`) | Moving it to `core/testing` touches `feature/games`, outside step 2b | The next feature module that needs it, or any change to either copy | 2026-12-13 |
| 9 | `sharedLogic`'s `AppModulesTest` keeps a private copy of `feature/play`'s test `FakePlayDao` | Test fixtures of one module can't be shared with another, and `core/testing` may not depend on `core/database` (architecture rules) | When a third module needs a fake `PlayDao`, or when shared test fixtures get their own module | 2026-12-13 |
