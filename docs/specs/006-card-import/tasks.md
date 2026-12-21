# Tasks 006: Card import

## PR 1: core, data and import domain
- [x] Failing tests: `CardRulesTest` and `CardMapperTest` for `Cell.Missing` (AC-29, AC-37)
- [x] `Cell.Missing`; `CardRules.validate` / `withEmptyAsFree`; mapper token `?`; update exhaustive `when`s and the Swift `onEnum` switches
- [x] `CardEntry`: a Missing Cell takes a number or "Make FREE", and backspace keeps it Missing (AC-29)
- [x] Extract `LuckyPatternNaming` from `SaveCardUseCase` (no behavior change; existing tests stay green)
- [x] Failing tests: `ImportKindTest` (AC-20 to AC-23), `ImportReviewTest` (AC-26, AC-27, AC-31, AC-31a), `SaveImportUseCaseTest` (AC-24, AC-35 to AC-40; AC-43 is covered in PR 3 by `PlayViewModelTest`)
- [x] `ImportKind`, `ImportedCard`, `ImportReview`, `SaveImportUseCase` (`ImportSession` moved to PR 3: it holds page images and progress, so it lives with the ViewModel)
- [x] `saveImport` DAO transaction, with a DAO test (AC-40); `FakePatternDao` inherits it, `FakeCardRepository` gets `saveImport`
- [x] ADR-0006 → Accepted with the plan's changes; glossary ("Missing" Cell)
- [x] `/verify`, PR 1

## PR 2: parser, platform readers, sample tests
- [x] Failing tests: `SheetParserTest` with synthetic pieces (AC-14 to AC-18)
- [x] `SheetParser` (columns found by range votes; digit runs split by column ranges)
- [x] Platform interfaces `GrayImage`, `ImportSource`, `TextRecognizer`; `ReadSourceUseCase` with rotation retry and progress (AC-10, AC-19), test-first
- [x] Three reads per page (owner approved 2026-12-20): `InkFilter`, `PageRead`, `ReadMerge`, test-first
- [x] iOS: Vision recognizer, image (ImageIO) and PDF (PDFKit) sources; `IosSamplePagesTest` checks the pages and writes them for recording (Vision returns no text in the simulator)
- [x] Android: ML Kit recognizer, `ContentResolver` photo source (EXIF, HEIC), `PdfRenderer` source, in-memory camera source
- [x] Record OCR fixtures: Vision with `tools/record-vision-fixtures.swift` on a Mac, ML Kit with `MlKitFixtureRecorder` on an emulator
- [x] `SampleAccuracyTest` meets the AC-44 targets: Vision on all 4 samples, ML Kit on 3 of 4; the ML Kit lucky photo is an exception the owner accepted (spec Q9; one number ML Kit never reads, even cut out and enlarged; Cell re-read tried and dropped), held at its result
- [x] "Move to lucky numbers" refused while a Cell couldn't be read (owner, spec Q17): `LuckyMove.Unreadable`
- [x] Fixture recording documented in `docs/references/bingo-cards/README.md`
- [x] `/verify`, PR 2 (#60)

## PR 3: shared ViewModels
- [x] `ImportSession` (in memory: Cards, page previews, pending lucky Patterns), test-first
- [x] Failing tests: `ImportViewModelTest` (AC-9 to AC-13, AC-25, AC-25a, AC-32 to AC-34, AC-38, AC-39, AC-41)
- [x] `ImportViewModel`, `ImportUiState`, `ImportEvent`, effects
- [x] `CardEditorViewModel` import review mode (AC-28 to AC-30), test-first: `CardEditorImportModeTest`
- [x] ~~Game detail and setup step states: Add card menu (AC-1 to AC-3)~~ No ViewModel state needed: Game detail never shows a Finished Game, Play has no "Add card", and setup steps run before a Game can finish. The menu is UI only (PR 4, PR 5).
- [x] Koin modules (`cardsPlatformModule` binds the recognizer), `AndroidImportPages` / `IosImportPages`, iOS `CardsViewModelStore.importer` and `importCardEditor`
- [x] `PlayViewModelTest`: an imported Card that completes a Pattern is announced on return (AC-43)
- [x] `/verify`, PR 3 (#61)

## PR 4: Android UI
- [x] [P] Add card menu on setup steps 2 and 3 and on Game detail (AC-1)
- [x] [P] CameraX camera screen with "Add another page", permission and rationale (AC-4, AC-8)
- [x] [P] Photo and PDF pickers (AC-5, AC-6)
- [x] Processing, no card, can't read screens (AC-9 to AC-13)
- [x] Review screen: sections, flags, source region, menus, prompts, Save all (AC-25 to AC-40)
- [x] Editor review mode
- [x] Strings `values` + `values-es` (AC-45); TalkBack labels (AC-46). TalkBack on a device: owner
- [ ] Timing on a mid-range phone (AC-44a: about 7 s for pdfs/002 on the emulator); airplane mode (AC-47): owner, on a device
- [x] `/verify`, PR 4 (#62)

## PR 5: iOS UI
- [x] [P] Add card menu (AC-1)
- [x] [P] VisionKit document camera, `NSCameraUsageDescription` (en + es) (AC-4, AC-8)
- [x] [P] SwiftUI `photosPicker` (PHPicker) and `.fileImporter` (AC-5, AC-6)
- [x] Processing, review, editor review mode (AC-9 to AC-40)
- [x] String Catalog `es` (AC-45); VoiceOver labels (AC-46). VoiceOver on a device: owner
- [ ] Timing on an iPhone (AC-44a: 41 s for pdfs/002 on the simulator, which has no Neural Engine); airplane mode (AC-47): owner, on a device
- [x] `/verify`, PR 5 (#63)

## PR 6: wrap-up
- [x] Specs 002 AC-3, 008 AC-11 and 014 AC-8 marked "changed by spec 006"; screen flow; bingo rules "Card kinds"; ARCHITECTURE
- [x] Spec status Done; exec plan to `completed/`
- [x] Setup step 2 and empty Cards text mention import; import strings in `docs/references/i18n/strings-es-review.csv`
- [ ] Owner: TalkBack/VoiceOver on a device; the client reviews the Spanish strings
