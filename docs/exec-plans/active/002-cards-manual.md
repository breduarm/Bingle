# Exec plan 002: cards-manual
Spec: ../../specs/002-cards-manual/spec.md · Plan: ../../specs/002-cards-manual/plan.md · Branch: feat/002-cards-manual (step 2a), then feat/002-cards-editor-logic (2b) and feat/002-cards-ui (2c)

## Progress
- [x] 2026-12-13: plan 002 approved by the owner, together with the DB migration 1 → 2 (auto-migration that adds `cards`) and `androidx.room:room-testing` as a test-only dependency
- [x] 2026-12-13: step 2a on `feat/002-cards-manual`. Card types and rules in `core/model`, `CardEntity`/`CardDao` and the v2 auto-migration, and `feature/cards` domain, data and DI. 240 test runs pass on both platforms, there are no build warnings, and the iOS app builds
- [ ] step 2b: CardEntry reducer, CardListViewModel, CardEditorViewModel, CardsViewModelStore
- [ ] step 2c: Android and iOS screens, Game detail cards section

## Decision log
- 2026-12-13: new `feature/cards` module. Game detail is composed in the app layer from `feature/games` (header) and `feature/cards` (cards section), keeping `feature → core` only.
- 2026-12-13: card rules (kinds, validation, drafts) are pure functions in `core/model`, because specs 003 and 006 need them.
- 2026-12-13: in-app numeric keypad instead of the system keyboard, so auto-advance, FREE and judging timing live in tested shared code.
- 2026-12-13: Cells stored as one encoded text column; kind and draft state are derived on read, never stored.
- 2026-12-13: iOS Card editor is a `fullScreenCover`, so no swipe can skip the leave prompt.

- 2026-12-13 (2a): the migration test writes a real v1 database file and lets Room migrate it, on both platforms. `room-testing` was approved but not added, because it isn't needed.
- 2026-12-13 (2a): `SaveCardUseCase` checks duplicates whenever the layout is valid, whichever button was used; only a still-invalid Draft and "Save anyway" skip it. An edit keeps the Card's id and `createdAt`, and an edit of a vanished Card returns `CardNotFound`.
- 2026-12-13 (2a): `observeCards` fails its flow on a storage error or unreadable row; the 2b ViewModels must `.catch` it into an Error state, as in 001.

## Surprises / blockers
- Room enforces foreign keys on both platforms (checked by test), so the `cards → games` cascade is live.
- Kotlin/Native rejects a comma in a backtick test name. Use "and" instead.
- `project.pbxproj` has an uncommitted Xcode re-sort (reorder only, checked 2026-12-12). Never commit it.

## Next session should start by
- Once PR 2a merges: branch `feat/002-cards-editor-logic` from `main`, then write the failing `CardEntryTest` (AC-10, 11, 16–21).
