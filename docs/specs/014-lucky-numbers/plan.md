# Plan 014: Lucky numbers mini game

- **Status:** Approved (owner, 2026-12-17)
- **Spec:** [spec.md](spec.md)

## Approach
A Card's kind and a Pattern's kind become **stored data**, and the win rules match them: a lucky Card can win only a lucky Pattern, and only when the shape of its numbers is exactly that Pattern's shape. A regular Card can win only a regular Pattern. Lucky Patterns live in the existing Pattern library: five built-ins in code, plus custom rows with a kind flag. A Game's lucky Patterns are not stored. They are **derived** from its valid lucky Cards, plus any lucky Pattern already won, by one pure function in `core/model` that `feature/cards`, `feature/play` and `feature/games` all use. Only the selection is stored, in `active_patterns` as today. The setup flow gets a fourth step, which reuses the Cards step's screen filtered to lucky Cards. The Card editor gets a lucky mode, with a Pattern choice that sets the typing route. Schema version 5 adds the two kind columns, and a **manual migration** deletes Cards that were lucky by the old layout rule (AC-34).

The work ships in four PRs, as in specs 012 and 013: (1) core and data, (2) shared domain and ViewModels, (3) Android UI, (4) iOS UI.

## Modules touched
| Module | Change |
|---|---|
| `core/model` | `CardKind` becomes `REGULAR` / `LUCKY_NUMBERS` and is stored on `BingoCard`. `PatternKind` on `WinPattern`. New `LuckyBuiltInPattern` ("1", "4", "7", "=", "+"). New `LuckyPatterns` (a Game's lucky Patterns, and the shape of a lucky Card). `WinRules` follows the new rules. Layout-derived kinds are removed (`CardValidation.kind`, `CardRules.prospectiveKind`, `kindFor`). |
| `core/common` | Gets `PatternNameRules` and `PatternNameProblem`, moved from `feature/patterns`, so `feature/cards` can check a lucky Pattern's name (AC-12). This adds the edge `core/common → core/model`, which the dependency table allows (**approval asked, see below**). |
| `core/database` | Schema v5: `cards.isLucky`, `custom_patterns.isLucky`, `finished_game_patterns.isLucky`. `Migration(4, 5)`. `PatternDao.saveLuckyCard(…)` transaction. Lucky-aware `PatternDao` queries. Setup row gains `luckyCardCount`. |
| `core/database-testing` | Fakes follow the DAO changes. |
| `feature/cards` | `SaveCardUseCase` takes the kind and, for a lucky Card, finds or creates its lucky Pattern (AC-7d, AC-11, AC-12, AC-16, AC-29). `CardEntry` gets a Pattern route (AC-7b, AC-7c). `CardEditorViewModel` gets a lucky mode, the Pattern choice, the live shape preview and the name prompt. `CardListViewModel` filters by kind and numbers Cards per kind (AC-3, AC-9). |
| `feature/games` | `SetupStep.LuckyCards` and the resume rule (AC-33). Game detail gets the Lucky numbers Cards section (AC-25). |
| `feature/play` | `PlayRules` / `WinRules` kind matching (AC-20 to AC-24). The catalog holds both kinds. The picker gets a Lucky numbers section limited to the Game's lucky Patterns (AC-15, AC-32), with first-open defaults (AC-16). The Cards row puts regular Cards first, then lucky ones (AC-27). |
| `feature/patterns` | The library gets a Lucky numbers section (built-in, then custom) and "New lucky pattern" (AC-30). The editor gets a lucky mode: shape fixed once saved, names unique among lucky Patterns, a same shape blocked (AC-30a, AC-30b). Lucky delete (AC-31). |
| `feature/history` | Lucky Cards and wins carry the tag (AC-28). The finished copy keeps `isLucky`. |
| `sharedLogic` | Koin wiring and iOS ViewModel stores for the new constructor parameters. |
| `sharedUI` | Setup "Step N of 4" and new route `SetupLuckyCards`. `CardEditor` route takes `lucky`. Editor Pattern choice, shape preview and name dialog. Game detail section. Picker sections. Library section. Strings in `values` and `values-es`. |
| `iosApp` | The same in SwiftUI, String Catalog `en` + `es`. New Swift files only (synchronized folders): **no `pbxproj` edit expected**. |
| `docs` | Spec status, [bingo rules](../../references/bingo-rules-us-75.md) (card kinds, win patterns, lucky built-ins), [glossary](../../GLOSSARY.md), [screen flow](../../references/ui/screen-flow.md), ARCHITECTURE (schema v5). Specs 002 AC-7/AC-26, 008 AC-13/AC-14 and 012 AC-15 are marked "replaced by spec 014". |

## Domain model & interfaces
`core/model`:
```kotlin
public enum class CardKind { REGULAR, LUCKY_NUMBERS }           // stored, chosen by where the Card is added (AC-8)
public data class BingoCard(…, val kind: CardKind)               // validation no longer derives a kind

public enum class PatternKind { REGULAR, LUCKY }
public data class WinPattern(val id, val name, val shapes, val kind: PatternKind = PatternKind.REGULAR) {
    val isBuiltIn: Boolean                                     // BuiltInPattern or LuckyBuiltInPattern id
}

/** AC-29a. Names are symbols, the same in every language; the center is never in a shape. */
public enum class LuckyBuiltInPattern(public val id: PatternId, public val symbol: String) {
    ONE(PatternId("lucky_1"), "1"), FOUR(PatternId("lucky_4"), "4"), SEVEN(PatternId("lucky_7"), "7"),
    EQUALS(PatternId("lucky_equals"), "="), PLUS(PatternId("lucky_plus"), "+");
    public val pattern: WinPattern                             // kind = LUCKY, one shape
}

public object LuckyPatterns {
    /** The numbered Cells of a lucky Card: the shape of its lucky Pattern (AC-11). */
    public fun shapeOf(card: BingoCard): Set<Int>
    /** The library's lucky Pattern with exactly [shape], or null (AC-7d, AC-11). */
    public fun findByShape(shape: Set<Int>, library: List<WinPattern>): WinPattern?
    /** A Game's lucky Patterns: those of its valid lucky Cards, plus any already won (AC-13), in library order. */
    public fun forGame(cards: List<BingoCard>, wins: List<Win>, library: List<WinPattern>): List<WinPattern>
}

public object WinRules {
    // A regular Card: a number counts when called; FREE counts only at the center (AC-23).
    // A lucky Card: FREE never counts (AC-20).
    fun isMarked(card: BingoCard, index: Int, called: Set<Int>): Boolean
    // null unless card.kind matches pattern.kind (AC-21, AC-22). A lucky Card also needs shapeOf(card) == the shape.
    fun completedShape(card: BingoCard, pattern: WinPattern, called: Set<Int>): Set<Int>?
}
```

`core/common` (moved, unchanged behavior): `PatternNameRules.problem(raw, takenNames)` and `enum PatternNameProblem`.

`feature/cards/domain`:
```kotlin
internal sealed interface SaveCardResult {
    … // existing
    /** AC-12: a new lucky shape that no regular Pattern names. Ask for a name, then save again with it. */
    data class NeedsPatternName(val shape: Set<Int>) : SaveCardResult
    data class InvalidPatternName(val problem: PatternNameProblem) : SaveCardResult
}
internal class SaveCardUseCase(…) {
    suspend operator fun invoke(gameId, existing, layout, rawLabel, kind: CardKind, asDraft, allowDuplicate,
                                patternName: String? = null, regularNames: RegularPatternNames): SaveCardResult
}
internal interface LuckyPatternSource {            // in cards, over PatternDao: built-ins + live custom, by kind
    fun observeLucky(): Flow<List<WinPattern>>
    suspend fun regular(): AppResult<List<WinPattern>>
}

internal data class CardEntry(…, val route: List<Int>?) {   // AC-7b: the chosen Pattern's Cells in entry order
    fun choose(shape: Set<Int>): CardEntry                    // focus on its first Cell
    // focus(i) with i outside the route clears it (AC-7c); moveOn follows the route while there is one
}
```

`feature/games/domain`: `enum class SetupStep { Cards, LuckyCards, Patterns, Done }`, and `SetupRules.resumeStep(regularCount, luckyCount, activePatternCount)` (AC-33).

`feature/play`: the catalog emits regular built-ins, custom regular, lucky built-ins, then custom lucky. `PatternPickerRules.open(active, known, gameLucky, firstTime)` preselects the Game's lucky Patterns the first time (AC-16). `toUi` splits options into `regular` and `lucky`, where `lucky` is only `gameLucky` (AC-15, AC-32). `PatternOptionUi` gains `isLucky`.

`feature/patterns`: `SavePatternUseCase(kind = LUCKY)`. Names are unique among lucky Patterns only. A shape held by another lucky Pattern returns `SameShape` with **no** "Save anyway" (AC-30a). Edits change only the name (AC-30b).

## Data
- **Schema v5** (`BingleDatabase` version 4 → 5):
  - `cards.isLucky INTEGER NOT NULL DEFAULT 0`
  - `custom_patterns.isLucky INTEGER NOT NULL DEFAULT 0`
  - `finished_game_patterns.isLucky INTEGER NOT NULL DEFAULT 0`
- **`Migration(4, 5)`, manual (needs your approval):**
  1. `ALTER TABLE … ADD COLUMN` for the three columns.
  2. Read every `cards` row, decode its Cells, and select the ones the **old** rule made lucky numbers: valid, and not "25 numbers, or 24 with the center FREE". The old rule is kept as a private, tested function in `core/database` (`LegacyLuckyRule`).
  3. `DELETE FROM wins WHERE cardId IN (…)`, then `DELETE FROM cards WHERE id IN (…)`, in every Game, finished ones included (AC-34). Wins are deleted explicitly rather than trusting the cascade inside a migration.
  4. Nothing else changes. Drafts and regular Cards default to `isLucky = 0`.
- **`PatternDao.saveLuckyCard(card, newPattern: CustomPatternEntity?, activate: String?)`**, one transaction (AC-11, AC-16, AC-29). In `PatternDao` rather than `CardDao` (an interface, with no transactions), so the lucky name and shape checks live in one DAO:
  - upsert the Card;
  - insert the new lucky Pattern when there is one; a taken name or shape throws, and nothing is stored;
  - insert into `active_patterns` when `activate` is set. The use case sets it only when the Game's setup is done (it has an active Pattern) and the shape is new to the Game. This keeps "no active Pattern" meaning "setup not finished" (AC-33).
- **A lucky Pattern leaving a Game (AC-13)** is decided when the Game is read, not by deleting rows: everything shows `active ∩ (regular catalog ∪ LuckyPatterns.forGame(…))`. A stale `active_patterns` row is harmless, and it is selected again if a Card returns to that shape.
- **`PatternDao`**: `observeLive()` returns both kinds. Name uniqueness in `save` is checked within the same kind (AC-30a). Lucky shape uniqueness is checked in the transaction. `delete` is unchanged (AC-31).
- **`GameDao.observeActiveWithSetup`**: adds `luckyCardCount` (Drafts included).
- **`PlayDao.finishGame`**: copies `isLucky` into `finished_game_patterns`.

## UI
- **Android (`sharedUI`):**
  - `SetupLuckyCardsRoute`, the `SetupCardsScreen` with a lucky list and its empty-state text.
  - The step indicator counts to 4.
  - `CardEditorRoute(gameId, cardId?, lucky)`, with a Pattern choice row above the grid (a bottom sheet of previews), route Cells outlined, a shape preview with a name or "New pattern", and the name dialog.
  - Game detail gets the Lucky numbers section.
  - `PatternPickerSheet` and `SetupPatternsScreen` get two sections.
  - `PatternLibraryScreen` gets a lucky section and "New lucky pattern"; `PatternEditorScreen` gets a lucky mode with the shape locked when editing.
  - Play's Cards row, Card detail, Bingo! and Finished game show the tag.
  - The regular editor loses the "Lucky numbers" tag.
- **iOS (`iosApp/Features/…`):** the same screens. `SetupCardsView` with a lucky flag, `CardEditorView` lucky mode, `GameDetailView`, `PatternPickerView`, `PatternLibraryView`, `PatternEditorView`, `PlayView`, `FinishedGameView`. String Catalog `en` + `es`.

## Test strategy
| AC | Test |
|---|---|
| AC-1, AC-2, AC-5 | `SetupFlow` nav tests (Android `BingleNavHost` test, as in spec 012); step indicator strings in `TranslationCompletenessTest` |
| AC-3, AC-4, AC-9 | `CardListViewModelTest.lucky list shows only lucky cards numbered per kind`, `…regular list numbers regular cards only` |
| AC-6 | `CardEditorViewModelTest.lucky editor opens with every cell empty`, `…title is lucky` |
| AC-7 | `CardEditorViewModelTest.shape preview names the matching lucky pattern`, `…says new pattern` |
| AC-7a | `CardEditorViewModelTest.choice lists lucky built-ins then custom lucky, never regular` |
| AC-7b | `CardEntryTest.chosen pattern routes typing through its cells in column order`, `…no focus after last route cell`, `…built-in skips the center` |
| AC-7c | `CardEntryTest.tapping outside the route clears it and keeps numbers`, `…choosing again keeps numbers` |
| AC-7d, AC-11 | `SaveCardUseCaseTest.lucky card uses library pattern of its shape`, `…makes a new one when none`, `…chosen pattern with an empty cell uses the actual shape`, `…built-in shape uses the built-in` |
| AC-8 | `SaveCardUseCaseTest.kind comes from the caller not the layout`; `WinRulesTest.regular card with free cells stays regular` |
| AC-10 | `SaveCardUseCaseTest.duplicate warning compares lucky with lucky only` |
| AC-12 | `SaveCardUseCaseTest.new shape takes the regular pattern name`, `…asks for a name otherwise`, `…name taken among lucky is refused`, `…cancel stores nothing` (VM) |
| AC-13, AC-14 | `LuckyPatternsTest.forGame drops a shape no valid lucky card has`, `…keeps a won one`, `…drafts bring none` |
| AC-15, AC-32 | `PatternPickerRulesTest.lucky section lists only the game's lucky patterns`, `…hidden with none` |
| AC-16 | `PatternPickerRulesTest.first open preselects lucky patterns only`; `SaveCardUseCaseTest.after setup a new shape is activated`, `…before setup nothing is activated` |
| AC-17, AC-18 | `PatternPickerRulesTest.lucky pattern can be unticked`, `…keep one counts both kinds`; `GamePatternsViewModelTest.done with only lucky selected` |
| AC-19 | `PatternEditorViewModelTest.new pattern from picker is regular` |
| AC-20 | `WinRulesTest.lucky free never marked`; `PlayRulesTest.marked count includes lucky cards` |
| AC-21 | `WinRulesTest.lucky wins only its exact shape`, `…lucky with a superset shape never wins`, `…regular card never wins lucky` |
| AC-22 | `WinRulesTest.lucky card never wins regular pattern` |
| AC-23 | `WinRulesTest.regular free center counts`, `…regular free off center never counts` |
| AC-24 | `PlayRulesTest.first lucky winner closes the pattern`, `…two lucky cards same call both win`, `…undo removes lucky win`; `PlayCardMapperTest.lucky win glows` |
| AC-25, AC-26 | `GameDetailViewModelTest.lucky section`, `…start enabled with only lucky cards` |
| AC-27 | `PlayCardMapperTest.regular cards first then lucky with tag` |
| AC-28 | `FinishedGameMapperTest.lucky cards and wins tagged`; `PlayDaoTest.finish copies isLucky` |
| AC-29, AC-29a | `LuckyBuiltInPatternTest.shapes match the spec table`, `…no center`; `PatternDaoTest.save lucky card stores the card the new pattern and the activation together` |
| AC-30, AC-30a, AC-30b | `PatternLibraryViewModelTest.lucky section built-in then custom`; `SavePatternUseCaseTest.lucky name unique among lucky only`, `…same lucky shape blocked`, `…edit keeps the shape` |
| AC-31 | `PatternDaoTest.delete lucky removes it from unfinished games, keeps wins` |
| AC-33 | `SetupRulesTest` (no cards → Cards, regular only → LuckyCards, any lucky → Patterns, active → Done) |
| AC-34 | `LegacyLuckyRuleTest` (the old rule, case by case); `MigrationTest.4 to 5 removes the old lucky numbers cards and their wins and keeps everything else` |
| AC-35 | `TranslationCompletenessTest` (Android); String Catalog check on iOS |
| AC-36 | No network code is added; checked in the `code-reviewer` pass |

## Risks & open questions
- **R1. Deleting user data in a migration (AC-34).** The deletion can't be undone, and it reaches finished Games too. Mitigation: the old rule is tested case by case, and so is the migration on a v4 database built in the test. This is a migration and needs your approval (stop-and-ask rule).
- **R2. A lucky Pattern named after a built-in** (AC-12) stores the name in the language shown at that moment, for example "X" or "Tabla llena". If the device language changes later, that lucky Pattern keeps the old text. Proposed: accept this. It is renamable, and the other choice (a name reference column) costs more than it is worth. Tell me if you'd rather have the reference.
- **R3. Moving `PatternNameProblem` to `core/common`** changes a public type that Swift reads (the Pattern editor). Its Swift name stays the same through the `Shared` framework, but the move is still a cross-module API change: **approval asked**.
- **R4. Stale `active_patterns` rows** for lucky Patterns that left a Game are filtered on read, not deleted. A Game whose only active Pattern was such a row behaves like spec 005 AC-25 (no active Pattern left): Play asks for a Pattern before the next Call.
- **R5. Size.** This is the biggest spec so far. The four PRs keep each one reviewable, and PR 1 is backend only.
- **R6. Spec 005 AC-29 and spec 003 AC-25** are replaced for lucky Cards. Their text gets a "replaced by spec 014" note in PR 1.

## New dependencies / ADRs
- **Migration 4 → 5** (manual, deletes the old lucky numbers Cards and their wins). Needs approval.
- ~~**Test dependency `androidx.room:room-testing`**~~ **Not needed** (2026-12-17): `core/database` already tests migrations by writing a real older file and opening it with Room, so the 4 → 5 test uses that harness (`VERSION_4_SQL`). No new dependency.
- **Moving `PatternNameRules` / `PatternNameProblem` to `core/common`**, adding `core/common → core/model`. Needs approval.
- No ADR: no new library at runtime, and no new architectural pattern.
