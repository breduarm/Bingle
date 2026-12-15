# Exec plan 011: Spanish language
Spec: ../../specs/011-i18n-spanish/spec.md · Plan: ../../specs/011-i18n-spanish/plan.md · Branches: feat/011-i18n-android (11a), feat/011-i18n-ios (11b), feat/011-i18n-corrections (11c)

## Progress
- [x] 2026-12-15: spec approved (PR #40); plan and term table approved by the owner
- [x] 2026-12-15: 11a built on `feat/011-i18n-android`: Q8 rule, completeness test, Spanish Compose texts, Binguerito on Android, review CSV, layout fixes (Play strip, dialogs, Pattern names)
- [x] 11a: merged (#41)
- [x] 2026-12-15: 11b built on `feat/011-i18n-ios`: iOS completeness checks, Spanish catalog, Binguerito on iOS, `es` region, Play strip and Clear button fixes
- [x] 11b: merged (#42)
- [x] 2026-12-15: Card = "cartón" confirmed by the owner ("tabla" only in "Tabla llena"); the app already says "cartón" everywhere
- [ ] 11c: waiting for the client's spreadsheet corrections (branch `feat/011-i18n-corrections`)
- [ ] 11c: client corrections and close-out

## Decision log
- 2026-12-15 (owner): iOS Play strip text is capped at XXXL, because at the AX sizes it took the board's space; written into AC-16a.
- 2026-12-15 (owner): kept the one-line `INFOPLIST_KEY_CFBundleDisplayName=Bingle` in `Config.xcconfig` (listed in the plan; approved after the edit).
- 2026-12-15: the agent's Android layout pass on API 34 is enough; the owner checks API 26 by hand (AC-15).
- 2026-12-15: owner: leave the pre-existing uncommitted pbxproj changes as they are (neither commit nor discard).
- 2026-12-15: Q8 names in `BuiltInPatternNameCatalog`, kept equal to the string files by a test, because Compose resources has no public API to read another locale at runtime.
- 2026-12-15: the completeness check is a `sharedUI` host test, not a Gradle task. The owner approved `kotlin-test`/JUnit for `sharedUI` tests.

## Surprises / blockers
- At font scale 2.0 the top bars and the Card editor's FREE cell break in English too. The owner deferred them to tech debt #14.
- Compose resources use only the device's first language (pt-BR, es-MX shows English): tech debt #15.
- The review CSV was made by a script in the session scratchpad. 11b reads its Spanish column for the iOS catalog.
- `iosApp.xcodeproj/project.pbxproj` has uncommitted Xcode changes that predate 011. The owner must decide on them before 11b edits `knownRegions`.

## Next session should start by
- Reading this file and tasks.md. 11b is merged. Wait for the client's spreadsheet corrections, then continue 11c on the existing branch `feat/011-i18n-corrections`. Apply corrections to `values-es/strings.xml`, then copy them to `Localizable.xcstrings` (the CSV's Spanish column is the source; `TranslationCompletenessTest` checks both match their English).
