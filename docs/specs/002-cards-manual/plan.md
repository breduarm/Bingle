# Plan 002: Cards (manual entry)

- **Status:** Approved
- **Spec:** [spec.md](spec.md)

## Approach
A new `feature/cards` module ([ARCHITECTURE Target](../../ARCHITECTURE.md#target)) holds the Card editor, the card list and their storage. The card rules that later specs need too, such as card kinds, validation and drafts, go into `core/model` as pure functions: 003 needs kinds and drafts, and 006 needs validation. The editor's typing behavior (focus, auto-advance, when a Cell is judged) is a pure reducer in `feature/cards/domain`, written test-first. The ViewModel adds saving, the leave prompts, the duplicate-Card warning and delete around it.

Game detail belongs to `feature/games`, and features never depend on each other. So the app layer composes the screen: the games header from `GameDetailViewModel`, and a cards section from a new `CardListViewModel(gameId)` in `feature/cards`. Both apps use an **in-app numeric keypad** rather than the system keyboard (see Decisions).

Cards are stored in a new `cards` table. That makes the database version 2, through a Room auto-migration that adds the table and changes nothing in `games`. **This migration needs approval.**

The work lands in three PRs, so each stays reviewable:
- **2a:** model, rules, storage and migration
- **2b:** the editor reducer and the ViewModels
- **2c:** the screens on both platforms

## Modules touched
| Module | Change | Step |
|---|---|---|
| `core/model` | new: `CardId`, `Cell`, `Column`, `CardLayout`, `CardKind`, `BingoCard`, `CardRules` / `CardValidation`, `CellFlag` (+ first `commonTest`) | 2a |
| `core/database` | new `CardEntity`, `CardDao`. `BingleDatabase` goes to version 2 with `AutoMigration(1 → 2)`, and `schemas/…/2.json` is committed | 2a |
| `feature/cards` | **new module** (`bingle.kmp.feature`): domain, data, presentation, di | 2a / 2b |
| `feature/games` | `GameDetailUiState` KDoc only: the cards section now comes from `feature/cards`, composed by the app layer | 2c |
| `sharedLogic` | depends on and `export`s `feature:cards`, adds `cardsModule` to `appModules`, `CardDao` in `coreModule`. New iosMain `CardsViewModelStore` | 2a / 2b |
| `sharedUI` | `ui/cards/` (card list section, Card editor, keypad, grid), new `CardEditor` route, Game detail shows the cards section and "Add card" | 2c |
| `iosApp` | `Features/Cards/` (CardListModel, CardEditorView/Model, grid, keypad). `GameDetailView` hosts the cards section and presents the editor | 2c |

`settings.gradle.kts` gets `include(":feature:cards")`. New Swift files are picked up by the synchronized group, so **`project.pbxproj` is not edited**. If Xcode re-sorts it, I restore it as in 001.

## Domain model & interfaces
```kotlin
// core/model (pure, no I/O)
@JvmInline value class CardId(val value: String)

enum class Column(val range: IntRange) { B(1..15), I(16..30), N(31..45), G(46..60), O(61..75) }

sealed interface Cell {                       // glossary: number, FREE or empty
    data class Number(val value: Int) : Cell  // 0..99 can be held; out-of-range values are flagged, never fixed
    data object Free : Cell
    data object Empty : Cell
}

/** 25 Cells, row-major (index = row * 5 + column). Order is exactly as typed: never sorted (rule 4). */
data class CardLayout(val cells: List<Cell>) {
    companion object { fun blank(): CardLayout /* center Free, other 24 Empty (AC-9) */ }
}

enum class CardKind { STANDARD, LUCKY_NUMBERS }
enum class CellFlag { OUT_OF_RANGE, DUPLICATE }

data class CardValidation(
    val flags: Map<Int, Set<CellFlag>>,  // by cell index, leaving out ignored Cells
    val emptyCells: Set<Int>,
    val numberCount: Int,
    val fullyJudgedFlagCount: Int,       // every Cell judged, ignored ones included
) {
    val isValid: Boolean                 // no flags, no empty Cells, numberCount >= 1
    val kind: CardKind?                  // null while not valid; STANDARD = 24 + center Free, or 25 numbers
}

object CardRules { fun validate(layout: CardLayout, ignoring: Set<Int> = emptySet()): CardValidation }
// `ignoring` holds a Cell still being typed: it is not judged yet (AC-21, AC-22).

data class BingoCard(
    val id: CardId, val gameId: GameId,
    val label: String?,                  // trimmed, 1..20 graphemes, or null
    val layout: CardLayout,
    val createdAt: Instant,              // list order (AC-4); kept when the Card is edited
) { val isDraft: Boolean /* !CardRules.validate(layout).isValid */ }

// feature/cards/domain
object CardLabel { const val MAX_LENGTH = 20; fun validate(raw: String): CardLabelValidation }  // like Nickname

/** Pure typing state: focus, digits in progress, auto-advance, which Cell is not judged yet. */
data class CardEntry(val layout: CardLayout, val focus: Int?, val pending: String) {
    fun typeDigit(d: Char): CardEntry      // AC-17, AC-18, AC-20
    fun backspace(): CardEntry
    fun next(): CardEntry                  // keypad Next: completes the Cell, moves to the next non-FREE (AC-18)
    fun focus(index: Int): CardEntry       // tapping a Cell completes the one being left
    fun makeFree(index: Int): CardEntry    // AC-10, AC-19
    fun makeNumber(index: Int): CardEntry  // AC-11
    fun commit(): CardEntry                // before Save / leave: no Cell left pending
    val unjudged: Set<Int>                 // the focused Cell while it can still take a digit
    companion object { fun open(layout: CardLayout): CardEntry  /* focus = first non-FREE (AC-16) */ }
}

interface CardRepository {
    fun observeCards(gameId: GameId): Flow<List<BingoCard>>   // createdAt ASC, then id
    suspend fun getCard(id: CardId): AppResult<BingoCard?>
    suspend fun save(card: BingoCard): AppResult<Unit>        // insert or update by id (upsert)
    suspend fun delete(id: CardId): AppResult<Unit>
}
class ObserveCardsUseCase(repo)
class SaveCardUseCase(repo, idGenerator, clock) {
    suspend operator fun invoke(gameId: GameId, existing: CardId?, layout: CardLayout,
                                rawLabel: String, asDraft: Boolean, allowDuplicate: Boolean): SaveCardResult
}   // Saved(id) | Invalid(validation) | DuplicateCard | InvalidLabel | CardNotFound | Failed
class DeleteCardUseCase(repo)
class LoadCardUseCase(repo)

// feature/cards/presentation
CardListViewModel(gameId)          → StateFlow<CardListUiState>   // Loading | Empty | Content(rows) | Error
CardRow(id: String, label: String?, number: Int, isDraft: Boolean, isLuckyNumbers: Boolean)  // String id for Swift
CardEditorViewModel(gameId, cardId?) → StateFlow<CardEditorUiState>, effects: Flow<CardEditorEffect>, onEvent(CardEditorEvent)
CardEditorUiState(
    isNew, isLoading, cells: List<CellUi /* text, isFree, isEmpty, flags, isFocused */>,
    label, labelLength, isLabelTooLong, kindTag: CardKind?, keypad: KeypadMode /* Number | Free */,
    dialog: EditorDialog? /* LeaveInvalid | LeaveValid | DuplicateCard | ConfirmDelete */,
    error: EditorError? /* NeedsANumber | IncompleteCells | SaveFailed | DeleteFailed */, isSaving,
)
CardEditorEvent: CellTapped(i) · Digit(d) · Backspace · Next · MakeFree · MakeNumber · LabelChanged ·
                 Save · Leave · SaveAsDraft · SaveAnyway · Discard · KeepEditing · Delete · ConfirmDelete
CardEditorEffect: Close
```

- **The kind is derived, never stored.** So is the draft state. Storing them could let them disagree with the Cells.
- **"Card N"** is the row's position, computed by `CardListViewModel` (AC-5).
- **Duplicate Card (AC-29):** all 25 Cells equal to another Card's in the same Game, the Card itself excluded. The check runs whenever the Card being saved is valid, so it also covers a valid Card sent through "Save as draft". "Save anyway" sets `allowDuplicate`.
- **Editing a Card that no longer exists** (deleted elsewhere, or in another Game) returns `CardNotFound` and saves nothing.
- **Unsaved changes (AC-32, AC-34, AC-36):** the current `(layout, trimmed label)` compared with the values the editor opened with.
- **As built (2b):** `Digit` takes an `Int`, `MakeFree`/`MakeNumber` carry a Cell index, the state has `focusedIndex`, `isLuckyNumbers` replaces `kindTag`, `CellUi.isMissing` marks empty Cells after a refused Save, and `EditorError.LoadFailed` covers a Card that can't be opened. The reasons are in the exec plan's decision log.

## Data
```kotlin
@Entity(
    tableName = "cards",
    foreignKeys = [ForeignKey(GameEntity::class, ["id"], ["gameId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("gameId")],
)
data class CardEntity(
    @PrimaryKey val id: String,
    val gameId: String,
    val label: String?,
    val cells: String,          // 25 comma-separated tokens, row-major: "" empty, "F" FREE, digits for a number
    val createdAtEpochMs: Long,
)

@Dao interface CardDao {
    @Query("SELECT * FROM cards WHERE gameId = :gameId ORDER BY createdAtEpochMs ASC, id ASC")
    fun observeByGame(gameId: String): Flow<List<CardEntity>>
    @Query("SELECT * FROM cards WHERE id = :id") suspend fun getById(id: String): CardEntity?
    @Upsert suspend fun upsert(card: CardEntity)
    @Query("DELETE FROM cards WHERE id = :id") suspend fun delete(id: String)
}
```
- **Cells in one text column:** a Card is always read and written whole, and 25 columns, or a child table, would add joins and partial writes for no gain. `CardMapper` owns the encoding and round-trip tests cover it. Invalid values such as 0 or 99 are stored as typed, because a Draft must reopen exactly (AC-37).
- **Migration 1 → 2:** a Room `@AutoMigration` that only creates `cards`, so `games` rows are untouched. Approved 2026-12-13.
  - **As built:** `MigrationTest` writes a real version 1 file with spec 001's frozen SQL, then opens it with Room, which migrates it and checks the result against schema 2. That runs on both platforms and needs no new dependency, so `room-testing` (approved) was **not added**. Room's `MigrationTestHelper` would have needed an instrumentation context and copied schema assets on the Android host.
- **The CASCADE is defensive:** no Game delete exists yet (tech debt #6), but when one comes, its Cards go with it.

## UI
- **Both platforms:**
  - **Editor layout:** a title ("New card" or "Edit card"), an optional label field, the "Lucky numbers" tag, the 5×5 grid under B I N G O, and the in-app keypad (digits 0–9, ⌫, FREE/Number, Next). Save and Cancel are in the top bar. Delete shows for existing Cards only.
  - **States:** flags are shown with an icon-free text marker ("!") and an inline reason, not color alone. FREE shows the word "FREE" and empty shows a blank outline, so they differ without color.
  - **Dialogs:** two leave prompts, a duplicate warning, and a delete confirmation.
- **Android (`sharedUI`):**
  - **Game detail:** `ui/cards/CardListSection.kt` is hosted by `GameDetailScreen`. It shows the empty state with "Add card", or the rows plus "Add card".
  - **Editor:** `ui/cards/CardEditorScreen.kt` (Route + stateless Screen), with `CardGrid.kt` and `CardKeypad.kt`.
  - **Navigation:** a new route `CardEditor(gameId: String, cardId: String?)`. Closing pops only that route.
  - **Leaving:** `BackHandler` sends `Leave` to the ViewModel, which closes at once or shows a prompt (AC-32, AC-36).
  - **Accessibility:** each Cell has a content description, Role.Button, selected state, and custom accessibility actions "Make FREE" and "Make number". Touch targets are at least 48dp.
  - **Previews:** blank, pre-filled with flags, lucky numbers, each dialog, and loading.
- **iOS (`iosApp/iosApp/Features/Cards`):**
  - **Game detail:** `CardListModel` and `CardListSection` sit inside `GameDetailView`.
  - **Editor:** `CardEditorView` and `CardEditorModel`, with `CardGridView` and `CardKeypadView`.
  - **Presentation:** the editor is a `fullScreenCover`, so there is no swipe gesture that could skip the leave prompt. Cancel sends `Leave`.
  - **Accessibility:** each Cell has an `accessibilityLabel` and `accessibilityAction(named:)` for "Make FREE" and "Make number".
  - **Wiring:** `CardsViewModelStore` (sharedLogic iosMain) provides `cardList(gameId:)` and `cardEditor(gameId:cardId:)`.
  - **Strings:** `Localizable.xcstrings`, and the keys use glossary terms (card, cell, free, draft, label).

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | `CardListViewModelTest.\`emits Empty for a game with no cards\``; manual: Add card in empty and content states, no Play |
| AC-3 | Manual: Add card opens the blank editor directly |
| AC-4 | `CardDaoTest.\`lists a game's cards oldest first and no other game's\``; `CardListViewModelTest.\`editing or completing a draft keeps its place\`` |
| AC-5 | `CardListViewModelTest.\`rows show the label or their position number\``, `` `numbers follow position after a delete` `` |
| AC-6, AC-7 | `CardListViewModelTest.\`flags drafts as incomplete and only valid lucky cards as lucky\`` |
| AC-8 | `CardDaoTest.\`lists 36 cards\``; manual: scroll 36 cards on both platforms |
| AC-9 | `CardLayoutTest.\`blank has a free center and 24 empty cells\``; `CardEditorViewModelTest.\`opens blank for a new card\`` |
| AC-10, AC-11 | `CardEntryTest.\`make free clears the number\``, `` `make number empties the cell and focuses it` `` (center included) |
| AC-12 | `CardRulesTest.\`empty is never free\``; `CardMapperTest.\`empty and free round-trip distinctly\`` |
| AC-13 | `CardMapperTest.\`keeps every number in the cell it was typed\``; `CardDaoTest` round trip |
| AC-14 | `CardEditorViewModelTest.\`opens pre-filled with numbers free empty and flags unchanged\`` |
| AC-15 | `CardLabelTest.\`trims\``, `` `blank means no label` ``, `` `accepts 20 rejects 21 characters` ``, `` `counts emoji as one` `` |
| AC-16 | `CardEntryTest.\`opens focused on the first non-free cell in column order\`` |
| AC-17 | `CardEntryTest.\`accepts at most two digits\`` (non-digits can't be sent: the keypad has digits only) |
| AC-18 | `CardEntryTest.\`B 4 advances at once\``, `` `B 1 waits` ``, `` `I 5 advances and is flagged` ``, `` `skips free cells` ``, `` `no focus after the last cell` ``, `` `next and tapping complete the cell` `` |
| AC-19 | `CardEntryTest.\`make free moves focus to the next non-free cell\`` |
| AC-20 | `CardEntryTest.\`07 becomes 7\``, `` `0 and 00 are 0 and flagged` `` |
| AC-21 | `CardRulesTest.\`flags each column's out-of-range numbers\``, `` `ignores free and empty` ``; `CardEntryTest.\`a cell still typing is not judged\`` |
| AC-22 | `CardRulesTest.\`flags every copy of a duplicate\``, `` `out of range and duplicate together` ``; `CardEditorViewModelTest.\`duplicate flag clears on all copies when one changes\`` |
| AC-23 | `CardEditorViewModelTest.\`flag clears when fixed or made free\`` |
| AC-24 | `CardRulesTest.\`24 numbers with free center is standard\``, `` `25 numbers is standard` `` |
| AC-25 | `CardRulesTest.\`numbered center with other free cells is lucky\``, `` `one number and 24 free is lucky` `` |
| AC-26 | `CardEditorViewModelTest.\`lucky tag follows the layout live\`` |
| AC-27 | `CardRulesTest.\`zero numbers is invalid\``; `CardEditorViewModelTest.\`all free shows needs a number and saves nothing\`` |
| AC-28 | `CardEditorViewModelTest.\`save with empty or flagged cells saves nothing and points them out\`` |
| AC-29 | `SaveCardUseCaseTest.\`identical card in the same game is a duplicate\``, `` `same numbers in other cells is not` ``, `` `another game's card is not` ``, `` `the card itself is not` ``; `CardEditorViewModelTest.\`save anyway saves, keep editing keeps input\`` |
| AC-30 | `CardEditorViewModelTest.\`valid save closes\`` |
| AC-31 | `CardEditorViewModelTest.\`double save saves exactly one card\`` |
| AC-32, AC-33 | `CardEditorViewModelTest.\`leaving an invalid changed card prompts\``, `` `save as draft saves and closes` `` |
| AC-34 | `CardEditorViewModelTest.\`leaving a valid changed card prompts save discard keep\`` |
| AC-35 | `CardEditorViewModelTest.\`discard saves nothing\``, `` `keep editing keeps cells flags and label` `` |
| AC-36 | `CardEditorViewModelTest.\`leaving unchanged closes without prompt\`` (blank and existing) |
| AC-37 | `CardEditorViewModelTest.\`a draft reopens exactly with the same flags\`` |
| AC-38 | `SaveCardUseCaseTest.\`completing a draft updates it and keeps createdAt\`` |
| AC-39, AC-40 | `CardEditorViewModelTest.\`opens an existing card\``; `SaveCardUseCaseTest.\`editing updates the same card\`` |
| AC-41 | `SaveCardUseCaseTest.\`a valid card saved invalid as draft keeps its place\`` |
| AC-42 | `CardEditorViewModelTest.\`delete asks to confirm\``, `` `confirm deletes and closes` ``, `` `cancel changes nothing` ``, `` `no delete for a new card` `` |
| AC-43 | `CardDaoTest.\`cards survive closing and reopening the database file\``; `MigrationTest.\`1 to 2 keeps games and adds cards\`` |
| AC-44 | Structural: no network dependency in `feature/cards` (code review now, Konsist later); manual airplane-mode run |
| Edge: save/delete failure | `CardEditorViewModelTest.\`keeps input and shows error when save fails\``, `` `… when delete fails` `` |
| Edge: cross-column duplicate impossible in range | `CardRulesTest.\`out of range duplicate across columns carries both flags\`` |

- **Where tests run:** every domain, ViewModel and DAO test is in `commonTest`, so it runs on the Android host and the iOS simulator. Domain tests are written first. The migration test is in `commonTest` too (a real v1 file opened by Room), so it runs on both platforms.
- **Koin:** `CardsModuleTest`, and `AppModulesTest` extended to resolve the card ViewModels.
- **UI-only ACs** are checked by hand on the emulator and simulator: API 35, and API 26 for the grid and keypad on a small screen.

## Decisions (need approval)
1. **New module `feature/cards`**, with Game detail composed in the app layer from both features. This follows `feature → core only` and the Target architecture.
2. **Card rules in `core/model`:** kinds, validation and drafts are pure functions next to the types, because specs 003 and 006 need them too.
3. **In-app keypad** instead of the system keyboard:
   - The iOS number pad has no Next key.
   - Keeping 25 text fields in focus order is fragile on both platforms.
   - A keypad lets auto-advance, the FREE key and judging timing live in tested shared code.

   The label field still uses the system keyboard, and the keypad hides while the label is being edited.
4. **Cells stored as one encoded text column.** Kind and draft are derived when the Card is read, never stored.
5. **The database goes to version 2** through an auto-migration that adds the `cards` table (stop-and-ask: migration).
6. **iOS editor as a `fullScreenCover`**, so no swipe gesture can skip the leave prompt. Create game stays a sheet.
7. **Delivery in three PRs:** 2a model and storage, 2b editor logic and ViewModels, 2c screens.

## Risks & open questions
- ~~**Room foreign keys:** SQLite only enforces them when `PRAGMA foreign_keys` is on.~~ **Resolved in 2a:** Room enforces them on both platforms (`CardDaoTest.\`a card needs an existing game\``).
- **A small screen with the grid and keypad:** 5 × 48dp = 240dp wide fits easily. Grid rows plus keypad rows must fit an API 26 / iPhone SE height. If they don't, the grid scrolls and the keypad stays pinned. Checked by hand.
- **No real card samples yet** (`docs/references/bingo-cards/` is empty). Manual checks use cards typed from the rules doc.

## New dependencies / ADRs
- **`androidx.room:room-testing`** (test-only): approved 2026-12-13, **not added**, because the migration test doesn't need it (see Data).
- **DB migration 1 → 2** (auto-migration adding `cards`): approved 2026-12-13.
- No ADR is needed: `feature/cards` is already in the Target architecture, and the rest follows ADR-0002/0004. Decisions 3 and 4 are recorded in this plan and the exec plan.
