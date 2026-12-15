# Exec plan 011: Spanish language
Spec: ../../specs/011-i18n-spanish/spec.md · Plan: ../../specs/011-i18n-spanish/plan.md · Branches: feat/011-i18n-android (11a), feat/011-i18n-ios (11b), feat/011-i18n-corrections (11c)

## Progress
- [x] 2026-12-15: spec approved (PR #40); plan and term table approved by the owner
- [ ] 11a: shared and Android
- [ ] 11b: iOS
- [ ] 11c: client corrections and close-out

## Decision log
- 2026-12-15: Q8 names in `BuiltInPatternNameCatalog`, kept equal to the string files by a test, because Compose resources has no public API to read another locale at runtime.
- 2026-12-15: the completeness check is a `sharedUI` host test, not a Gradle task. The owner approved `kotlin-test`/JUnit for `sharedUI` tests.

## Surprises / blockers
- `iosApp.xcodeproj/project.pbxproj` has uncommitted Xcode changes that predate 011. The owner must decide on them before 11b edits `knownRegions`.

## Next session should start by
- Reading this file and tasks.md, then continuing the first unticked task.
