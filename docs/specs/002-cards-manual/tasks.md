# Tasks 002: Cards (manual entry)

Tasks are small and ordered. Each one names the acceptance criteria it serves. `[P]` means it can run in parallel with the task next to it.

## Step 2a: Model, rules, storage (PR 1)
### Domain (`core/model`, test-first)
- [x] Failing tests: `CardLayoutTest` (AC-9) and `CardRulesTest` (AC-12, 21, 22, 24, 25, 27; cross-column edge)
- [x] Implement `CardId`, `Column`, `Cell`, `CardLayout`, `CardKind`, `CellFlag`, `CardValidation`, `CardRules`, `BingoCard`

### Data
- [x] `CardEntity`, `CardDao`. `BingleDatabase` version 2 with `AutoMigration(1 → 2)`, and `schemas/…/2.json` committed (**approved migration only**)
- [x] `CardDaoTest`: order and isolation by game, 36 cards, upsert keeps the row, delete, survives reopening (AC-4, 8, 13, 43)
- [x] `MigrationTest`: version 1 with a Game migrates to 2, the Game is kept, and `cards` exists (AC-43). Real v1 file opened by Room; `room-testing` was not needed
- [x] Check whether Room enforces foreign keys: it does, on both platforms

### Module
- [x] Create `feature/cards` (`bingle.kmp.feature`), `include` it, and add the sharedLogic dependency and `export`
- [x] `CardLabel` + tests (AC-15)
- [x] `CardMapper` + `CardMapperTest` (AC-12, 13): the encoding round trip, including invalid values
- [x] `CardRepository`, `DefaultCardRepository` + tests (storage failure → `AppError.Storage`)
- [x] `SaveCardUseCase` + tests (AC-29, 38, 40, 41), `DeleteCardUseCase`, `LoadCardUseCase`, `ObserveCardsUseCase`
- [x] `cardsModule`, `CardDao` in `coreModule`, `appModules`; `CardsModuleTest`, `AppModulesTest`

## Step 2b: Editor logic and ViewModels (PR 2)
- [x] Failing `CardEntryTest` (AC-10, 11, 16–21), then implement `CardEntry`
- [x] `CardListViewModel` + `CardListUiState` + `CardRow`, with tests (AC-1, 2, 4–7)
- [x] `CardEditorViewModel` + `CardEditorUiState`, `…Event`, `…Effect`, with tests for every transition (AC-9, 14, 22, 23, 26–37, 39, 42, failures)
- [x] `CardsViewModelStore` (sharedLogic iosMain): `cardList(gameId:)`, `cardEditor(gameId:cardId:)`, `clear()`

## Step 2c: Screens (PR 3)
### Android UI
- [x] [P] `CardListSection` in `GameDetailScreen`, with "Add card" (AC-1–8)
- [x] [P] `CardGrid` + `CardKeypad`: accessibility labels and actions, 48dp targets, flags not shown by color alone
- [x] `CardEditorScreen` (Route + Screen): label, tag, dialogs, `BackHandler` → `Leave`, previews
- [x] `CardEditor(gameId, cardId?)` route in `BingleNavHost`; close pops only the editor

### iOS UI
- [x] [P] `CardListModel` + `CardListSection` in `GameDetailView`
- [x] [P] `CardGridView` + `CardKeypadView` with accessibility actions
- [x] `CardEditorView` + `CardEditorModel`, a `fullScreenCover` from Game detail, dialogs, previews
- [x] Strings in `Localizable.xcstrings` and `composeResources`

## Wrap-up
- [x] `/verify` passes
- [x] Manual checklist on the API 35 and API 26 emulators and the simulator: AC-1–3, 8, 16–19, 26, 32–36, 42, 44 (airplane mode), small-screen fit, TalkBack and VoiceOver on the grid (Android smoke run by the agent on API 35; the owner signed off the rest and marked the spec Done, 2026-12-13)
- [x] Docs updated: spec status Done, ARCHITECTURE.md (`feature/cards` Current, database version 2), screen-flow.md (Add card goes straight to the editor until 006), and the exec plan moved to `completed/`
