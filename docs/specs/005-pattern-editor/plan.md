# Plan 005: Pattern editor

- **Status:** Approved (2026-12-14, migration 3 → 4 included)
- **Spec:** [spec.md](spec.md)

## Approach
**Custom Patterns are rows; built-ins stay code.** A new `custom_patterns` table holds each custom Pattern: its id, name, one shape, and creation time. **Delete is soft:** it sets `deletedAtEpochMs`. A deleted Pattern leaves the library, the picker and every unfinished Game's active Patterns, but its row stays, so the wins it already has keep a name and a shape (AC-25). Editing changes the row in place, so active Games use the new name and shape at once (AC-22).

**Finished Games keep a copy.** `PlayDao.finishGame` copies every custom Pattern the Game refers to (active, or with a win) into a new `finished_game_patterns` table, in the same transaction. The Finished game view reads custom Patterns from that copy, so later edits and deletes never reach it (AC-26). Built-ins never change, so they need no copy, and Games finished before 005 only have built-ins. This answers the forward note in plan 004.

**Play needs almost nothing new.** Today `BuiltInPatternCatalog` feeds `ObservePlayUseCase`. It's replaced by `DefaultPatternCatalog`: the built-ins, then the live custom Patterns from `core/database`, sorted by name. `PlayViewModel` already reconciles wins on every emission of the catalog. `PlayRules.reconcile` already keeps wins whose Pattern isn't in the catalog. So:
- an edited shape is re-checked at once (AC-23, like a Card edit);
- a deleted Pattern's wins stay (AC-25).

The picker gets "New pattern", and a pattern created from the picker comes back selected (AC-28).

**The library and the editor are a new `feature/patterns` module** ([ARCHITECTURE Target](../../ARCHITECTURE.md#target)). It depends only on `core/*`. Name and shape rules are pure and tested first. **Settings is UI only:** a list with one "Patterns" row, on each platform, with no ViewModel.

**Tech debt #10 is paid here.** The Pattern name and date helpers move to `ui/designsystem` / `DesignSystem/`, because the library and the editor need them too.

Three PRs:
- **5a:** storage, migration, Play and History reading custom Patterns
- **5b:** `feature/patterns`: rules, repository and ViewModels
- **5c:** screens on both platforms, with tech debt #10

## Modules touched
| Module | Change | Step |
|---|---|---|
| `core/common` | `NameOrder`, an `expect`-backed comparator for locale-aware, case-insensitive ordering (`Collator` on Android, `localizedCaseInsensitiveCompare` on iOS), tested like `graphemeLength` | 5a |
| `core/model` | `PatternRules` (pure): name trim, the 30-character limit, a case-insensitive name key, "at least one Cell besides the center", same-shape lookup | 5a |
| `core/database` | `CustomPatternEntity`, `FinishedGamePatternEntity`, `PatternDao`, the Pattern ↔ entity mapping (`PatternMapper.kt`, shape encoded like Cells), the copy in `PlayDao.finishGame`, and `PlayDao.loadFinishedPatterns`. **Version 3 → 4, auto-migration (two new tables)** | 5a |
| `core/database-testing` | `FakePatternDao` (shared by play, patterns and sharedLogic tests) | 5a |
| `feature/play` | `DefaultPatternCatalog` replaces `BuiltInPatternCatalog`. `PlayEvent.PatternCreated(id)` selects a new Pattern in the open picker. `PatternPickerUi.canCreate` | 5a |
| `feature/history` | `FinishedGame.customPatterns` from the copy; `FinishedGameMapper` resolves built-in or copied Patterns (it now shows custom wins) | 5a |
| `feature/patterns` | **new module** (`bingle.kmp.feature`): domain, data, presentation, di; `PatternLibraryViewModel`, `PatternEditorViewModel` | 5b |
| `sharedLogic` | depends on and `export`s `feature:patterns`, adds `patternsModule` to `appModules`, binds `PatternDao`; iosMain `PatternsViewModelStore` | 5b |
| `sharedUI` | `ui/settings` (Settings), `ui/patterns` (library, editor with `PatternGrid`); routes `Settings`, `Patterns`, `PatternEditor(patternId?)`; Settings on Home; "New pattern" in the picker; Pattern name and date helpers move to `ui/designsystem` | 5c |
| `iosApp` | `Features/Settings`, `Features/Patterns` (same screens); `AppNavigation` routes; Settings on Home; "New pattern" in the picker; `PlayText.patternName`, `PlayTag` and the date helpers move to `DesignSystem/` | 5c |

`settings.gradle.kts` gets `include(":feature:patterns")`. New Swift files are picked up by the synchronized group, so **`project.pbxproj` is not edited**.

## Domain model & interfaces
```kotlin
// core/model
public object PatternRules {
    public const val NAME_MAX_LENGTH: Int = 30
    /** Case-insensitive identity of a name (AC-14). */
    public fun nameKey(name: String): String
    /** True when [shape] has a Cell besides the center (AC-11). */
    public fun hasCellBesidesCenter(shape: Set<Int>): Boolean
    /** The first Pattern, other than [except], with a shape of exactly these Cells (AC-15). */
    public fun sameShapeAs(shape: Set<Int>, patterns: List<WinPattern>, except: PatternId? = null): WinPattern?
}
// feature/patterns (as built, see the exec plan): trimming and PatternNameProblem { EMPTY, TOO_LONG, TAKEN },
// because counting user-visible characters needs core/common's graphemeLength.

// core/database
@Entity(tableName = "custom_patterns")
public data class CustomPatternEntity(@PrimaryKey val id: String, val name: String, val cells: String, val createdAtEpochMs: Long, val deletedAtEpochMs: Long?)
@Entity(tableName = "finished_game_patterns", primaryKeys = ["gameId", "patternId"], /* FK games, cascade */)
public data class FinishedGamePatternEntity(val gameId: String, val patternId: String, val name: String, val cells: String)

@Dao public abstract class PatternDao {
    /** Live custom Patterns (not deleted). Order is applied in Kotlin (locale collation). */
    public abstract fun observeLive(): Flow<List<CustomPatternEntity>>
    public abstract suspend fun getLive(id: String): CustomPatternEntity?
    /** Inserts or updates (keeping the creation time); refuses a deleted id, and a name another live Pattern has (AC-14). */
    @Transaction public open suspend fun save(pattern: CustomPatternEntity)   // PatternDeletedException, PatternNameTakenException
    /** Unfinished Games where it is active (the delete prompt, AC-24). */
    public abstract suspend fun countActiveGamesUsing(id: String): Int
    /** Soft delete; removes it from every unfinished Game's active Patterns; keeps wins (AC-24, AC-25). */
    @Transaction public open suspend fun delete(id: String, atEpochMs: Long)
}
public abstract class PlayDao {
    // finishGame: also copies the custom Patterns referred to by active_patterns or wins into finished_game_patterns
    public abstract suspend fun loadFinishedPatterns(gameId: String): List<FinishedGamePatternEntity>
}
public fun CustomPatternEntity.toWinPattern(): WinPattern   // PatternName.Custom; one shape
public fun FinishedGamePatternEntity.toWinPattern(): WinPattern

// feature/play
internal class DefaultPatternCatalog(patternDao: PatternDao) : PatternCatalog   // sorts with core/common's NameOrder
// PlayEvent: + PatternCreated(patternId)   — selects it in the open picker once the catalog has it (AC-28)
// PatternPickerUi: + canCreate = true

// feature/history
internal data class FinishedGame(/* existing */, val customPatterns: List<WinPattern>)

// feature/patterns
internal interface PatternRepository {
    fun observeLibrary(): Flow<PatternLibrary>                       // built-ins + live custom, sorted (AC-3)
    suspend fun load(id: PatternId): AppResult<WinPattern?>
    suspend fun save(id: PatternId?, name: String, shape: Set<Int>): AppResult<PatternId>
    suspend fun activeGameCount(id: PatternId): AppResult<Int>
    suspend fun delete(id: PatternId): AppResult<Unit>
}
internal class SavePatternUseCase   // runs PatternRules; Invalid(problems) | SameShape(pattern) | Saved(id); `force` skips SameShape (AC-15)

sealed interface PatternLibraryUiState { Loading; Error; Content(builtIns: List<PatternRowUi>, custom: List<PatternRowUi>) }   // custom empty → empty state (AC-4)
data class PatternRowUi(val id: String, val name: PatternName, val cells: List<Int>, val cellCount: Int, val isBuiltIn: Boolean)

data class PatternEditorUiState(
    val isNew: Boolean, val name: String, val shape: Set<Int>, val cellCount: Int,
    val nameProblem: PatternNameProblem?, val needsCell: Boolean,          // shown after a save attempt (AC-11 to AC-14)
    val sameShapeAs: PatternName?, val leavePrompt: LeavePrompt?,          // SaveDiscardKeep | DiscardKeep (AC-18, AC-19)
    val deletePrompt: DeletePromptUi?(activeGameCount), val isSaving: Boolean, val saveFailed: Boolean, val loadFailed/notFound,
)
sealed interface PatternEditorEvent { ToggleCell(i); Clear; NameChanged(s); Save; SaveAnyway; KeepEditing; Leave; Discard; Delete; ConfirmDelete; CancelDelete; DismissError }
sealed interface PatternEditorEffect { Saved(patternId); Closed }       // Saved drives AC-28; Closed after discard/delete/leave
class PatternEditorViewModel(patternId: PatternId?, builtInNames: List<String>) : ViewModel
```
- **As built (5b):** the shapes above were a sketch; the reasons for each difference are in the exec plan's decision log.
  - `PatternRepository` exposes `observeCustom`, `customPatterns`, `getCustom`, `save(...): PatternSaveOutcome`, `activeGameCount` and `delete(...): AppResult<Boolean>`; `ObservePatternLibraryUseCase` adds the built-ins.
  - The pure name and shape check is `PatternCheck.of(...)`; `SavePatternUseCase` has one `invoke`.
  - The editor's state has one `dialog` (`SameShape`, `LeaveSavable`, `LeaveUnsavable`, `ConfirmDelete(activeGameCount?)`) and an `error` (`LOAD_FAILED`, `NOT_FOUND`, `SAVE_FAILED`, `DELETE_FAILED`). There is no `CancelDelete` or `DismissError`: `KeepEditing` closes any dialog, and an error clears when the input changes, as in the Card editor.
- **Built-in names in the app's language (AC-14):** they're platform strings, so the screen passes them to `PatternEditorViewModel` as a Koin parameter. Kotlin then checks them like any other name. There's no logic on the platform side: it only reads its own resources.
- **Ids:** custom Patterns get a `UuidIdGenerator` id. That can't clash with the built-ins' word ids.
- **Double save (AC-17):** the ViewModel ignores Save while `isSaving`. *(As built: a new id is made per save attempt; a failed save stores nothing, so a retry can't leave a duplicate.)*
- **Name uniqueness** is checked twice. The domain checks it to show the error. `PatternDao.save` checks it again in its transaction, against live Patterns only, so a deleted Pattern's name can be reused. SQLite's `NOCASE` covers ASCII only, so it isn't used.

## Data
- **Migration (needs approval):** version 3 → 4 adds `custom_patterns` and `finished_game_patterns`. Existing tables are untouched, so it's a Room `AutoMigration(from = 3, to = 4)`, like 1 → 2 and 2 → 3. Schema `4.json` is exported. `MigrationTest` gets 3 → 4: a real version-3 file opens with its Games, Cards, Calls and wins intact.
- `active_patterns.patternId` and `wins.patternId` keep **no foreign key**, as today, because built-ins aren't rows. Soft delete means a referenced custom Pattern row is never removed.
- `finished_game_patterns` cascades from `games`, like every other per-Game table.
- The shape is stored as sorted cell indices in a text column (`"0,4,20,24"`). It's encoded and decoded in `PatternMapper.kt`, with tests.
- **Atomicity:**
  - **Delete:** one transaction soft-deletes and clears it from unfinished Games' `active_patterns`.
  - **Finish:** one transaction sets `finishedAtEpochMs` and writes the copy.
  - A process death leaves either state, never half.

## UI
- **Android (`sharedUI`):**
  - Routes `Settings`, `Patterns` and `PatternEditor(patternId: String?)`. Home's top bar gets "Settings" next to "History" (AC-1).
  - `ui/patterns/PatternLibraryScreen`: built-in section with tags, "My patterns" or the empty state, and a "New pattern" FAB.
  - `PatternEditorScreen`:
    - a `PatternGrid` of 48dp+ toggle Cells with B I N G O headers; selected Cells are filled and show a check; the center says "FREE";
    - a name field (not focused on open), the count, and Clear;
    - Save, and Delete in the overflow menu;
    - dialogs for the leave prompts, the same-shape notice and delete; `BackHandler` sends `Leave`.
  - **From the picker (AC-28):** the picker sheet hides and the editor opens as a route. On `Saved(id)`, the result is passed back through `SavedStateHandle`. Play sends `PatternCreated(id)` and the sheet reopens with its selection.
- **iOS (`iosApp/Features/Settings`, `Features/Patterns`):**
  - `SettingsView`, `PatternLibraryView`/`PatternLibraryModel` and `PatternEditorView`/`PatternEditorModel`, with stateless Content views and previews.
  - `AppNavigation`: `.settings`, `.patterns`, `.patternEditor(patternId?)`. Home gets a toolbar Settings button.
  - From the picker, the editor opens as a full-screen cover over the sheet (interactive dismiss off, so a leave prompt can't be skipped, as for the Card editor). `onSaved(id)` sends `PatternCreated`.
- **Shared helpers (tech debt #10):**
  - Android: `patternName`, the date formatters and the Card title helper move to `ui/designsystem`.
  - iOS: `PlayText.patternName`, `PlayTag` and the date helpers move to `DesignSystem/`. Play and History call the moved versions, with no behavior change.
- **Accessibility:** editor Cells are read as "B, row 1, in pattern" (FREE as "Free space"). Previews are read as the name plus the Cell count. Nothing relies on color alone.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2 | UI: Home → Settings → Patterns → back (manual run, previews) |
| AC-3 | `PatternLibraryViewModelTest`: `built-ins first in fixed order then custom by name`; `DefaultPatternCatalogTest`: `custom patterns sorted with the locale comparator`; `NameOrderTest` (core/common, both platforms): `ignores case` |
| AC-4 | `PatternLibraryViewModelTest`: `no custom patterns is an empty custom section` |
| AC-5, AC-7 | UI (manual run); `PatternEditorViewModelTest`: `opening an existing pattern shows its name and shape` |
| AC-6 | `PatternLibraryViewModelTest`: `built-in rows are marked built-in`; `PatternEditorViewModelTest`: `a built-in id is not found` |
| AC-8, AC-9, AC-10 | `PatternEditorViewModelTest`: `a new pattern starts empty`, `toggle adds and removes a cell`, `the center toggles`, `clear empties the shape`, `cell count follows the shape` |
| AC-11 | `PatternRulesTest`: `center only has no cell besides center`; `SavePatternUseCaseTest`: `center only is not saved` |
| AC-12, AC-13 | `PatternRulesTest`: `blank name is empty`, `30 characters after trimming is accepted`, `31 is too long`, `emoji count as one character` |
| AC-14 | `PatternRulesTest`: `name taken ignoring case`, `own name is not taken`; `SavePatternUseCaseTest`: `a built-in name is taken`; `PatternDaoTest`: `save refuses a live name ignoring case`, `a deleted pattern's name can be reused` |
| AC-15 | `PatternRulesTest`: `same shape as four corners`, `same shape as a single line`; `PatternEditorViewModelTest`: `same shape asks then save anyway saves`, `keep editing after same shape saves nothing` |
| AC-16, AC-17 | `PatternEditorViewModelTest`: `save trims the name and emits saved`, `double save saves once`; `PatternDaoTest`: `save inserts then updates` |
| AC-18 to AC-21 | `PatternEditorViewModelTest`: `leave with valid changes asks save discard keep`, `leave with invalid changes asks discard keep`, `discard saves nothing and closes`, `keep editing keeps the input`, `leave unchanged closes without prompt` |
| AC-22 | `PatternDaoTest`: `edit changes name and shape`; `DefaultPatternCatalogTest`: `an edit reaches the catalog` |
| AC-23 | `PlayRulesTest`: `a changed shape removes wins that no longer hold and adds new ones`; `PlayViewModelTest`: `a catalog change reconciles wins and announces new ones` |
| AC-24 | `PatternDaoTest`: `count active games using a pattern ignores finished games`; `PatternEditorViewModelTest`: `delete asks with the active game count`, `confirm delete emits closed`, `no delete for a new pattern` |
| AC-25 | `PatternDaoTest`: `delete removes it from unfinished games only and keeps wins`; `PlayRulesTest`: `wins of a pattern missing from the catalog are kept` (exists); `PlayViewModelTest`: `no active pattern left opens the picker` |
| AC-26 | `PlayDaoTest`: `finish copies custom patterns referred to by the game`, `a later edit or delete leaves the copy`; `FinishedGameMapperTest`: `custom wins show the copied name and shape` |
| AC-27, AC-28 | `PlayViewModelTest`: `picker lists custom patterns after built-ins`, `pattern created selects it in the open picker`, `pattern created before the catalog has it is selected when it arrives`; UI (manual run) |
| AC-29 | `WinRulesTest` cases with a custom shape: `center in shape counts on a standard card`, `center free on a lucky card never completes` |
| AC-30 | Previews and manual run on both platforms; the shared name helper (tech debt #10) |
| AC-31 | `PatternDaoTest`: `patterns read back after reopening the database file` (real database file, both platforms) |
| AC-32 | No network code exists; manual run in airplane mode |
| AC-33 | Manual run with 50 custom Patterns on the emulator and the simulator |
| Migration | `MigrationTest`: `3 to 4 keeps games cards calls and wins` |
| Errors | `PatternEditorViewModelTest`: `a failed save keeps the input and shows the error`, `a failed delete keeps the pattern`; `PatternLibraryViewModelTest`: `a read failure is error` |

DAO and migration tests run on both platforms, as in 003 and 004.

## Risks & open questions
- **Migration.** It's the first one since 003. It's additive and automatic, and a real version-3 file is tested. It still needs the owner's approval (stop-and-ask).
- **Locale collation in `commonMain`.** It's an `expect` function, like `graphemeLength`, with one platform call each. The test checks only what both platforms agree on: case is ignored, and "a" < "b".
- **Built-in names passed in from the platform.** This is a small seam, and it's documented on the ViewModel. The alternative, a platform interface bound in Koin from Swift, is more wiring for no gain.
- **Picker → editor → picker on Android.** Today the picker is a `ModalBottomSheet` inside Play, and the editor is a full route. Play keeps the picker selection in its ViewModel, which survives the navigation, so the sheet reopens with it. This is checked in a manual run.
- **Tech debt #10** touches Play and History UI on both platforms. It only moves code, and it's checked with the existing previews.

## New dependencies / ADRs
- **No new library.**
- **Database migration 3 → 4 (two new tables, auto-migration): needs approval.**
- **No ADR.** `feature/patterns` follows the ARCHITECTURE Target and ADR-0002. Soft delete plus the copy at finish is recorded here and in ARCHITECTURE.md.
