# Plan 013: Play round polish

- **Status:** Approved (owner, 2026-12-16)
- **Spec:** [spec.md](spec.md)

## Approach
All three parts live in `feature/play` and its two screens' UI. No new module, no new dependency, no schema change, no migration.

1. **Save on each tap.** In the picker opened from Play and from Game detail's "Change", a toggle no longer only changes a local selection: it queues a `SetActivePatternsUseCase` write behind the ViewModel's existing write `Mutex`, on a snapshot read fresh inside it, as Play's board taps do (spec 010). The selection shown is the latest tap, so fast taps always end on what is shown (AC-7). A failed write puts the selection back to what is stored (edge case). Unticking the last Pattern is refused by `PatternPickerRules` and shows a hint (AC-3). Setup step 3 keeps its confirm (`GamePatternsViewModel` with `openPickerAtStart = true`).
2. **Card detail is a part of Play's state, not a new ViewModel.** `PlayViewModel` gets `OpenCard(cardId)` / `CloseCard` and `PlayUiState.cardDetail`. This keeps one owner for wins: Play already reconciles wins on every snapshot (spec 003 AC-31, AC-32), so a win made by an edit, or a Pattern reopened by a delete, is announced by the same code and shows its Bingo! dialog over Card detail (AC-13). When the Card leaves the playable list (deleted in the editor, or turned into a Draft), `cardDetail` becomes null and the screen closes (AC-15, edge case). Delete from Card detail goes through a new `DeleteCardUseCase` in `feature/play` (the cards feature's own one can't be used: `feature → feature` is forbidden); the database cascade removes its wins, and the next reconcile reopens and re-awards Patterns (AC-14).
3. **The glow is UI, the won Cells are state.** Each `PlayCardUi` gains `wonCells`: the union of the completed shapes of the Card's stored wins (AC-17, AC-18, AC-19), computed in `PlayCardMapper` with `WinRules.completedShape`. `PlayCellUi` gains `isWon` for screen readers (AC-21). Android and iOS each draw one gold-glow style, used by the Bingo! dialog, the Cards row and Card detail, and fall back to a still glow when the system asks for reduced motion (AC-20). The finished-game view keeps its outline (Non-goals).

## Modules touched
| Module | Change |
|---|---|
| `feature/play` | `PatternPickerRules` (refuse unticking the last Pattern, `savesOnTap` in UI); `PlayViewModel` and `GamePatternsViewModel` save on each toggle; Card detail state, events and delete in `PlayViewModel`; `DeleteCardUseCase` + `PlayRepository.deleteCard`; `wonCells`/`isWon` in `PlayCardMapper`. |
| `sharedLogic` | Koin wiring for `DeleteCardUseCase` (inside `PlayModule`; no new store). |
| `sharedUI` | Picker sheet without confirm, with close and hint; Card detail overlay in `PlayRoute`; Play → CardEditor navigation; `WinGlow` in `designsystem`, used by `ReadOnlyCardGrid` when asked; strings in `values` and `values-es`. |
| `iosApp` | The same in SwiftUI: `PatternPickerView`, new `CardDetailView` pushed from `PlayView`, a `WinGlow` view modifier in `DesignSystem`, String Catalog `en` + `es`. New Swift files only (synchronized folders): **no `pbxproj` edit**. |
| `docs` | Spec status; [screen flow](../../references/ui/screen-flow.md) (Play → Card detail → Card editor); GLOSSARY ("Card detail"). |

`core/*` is not touched: `CardDao.delete` already exists, and `WinEntity`'s foreign key already cascades on Card delete.

## Domain model & interfaces
`feature/play/domain`:
```kotlin
internal interface PlayRepository {
    …
    /** Removes a Card of [gameId]; its wins go with it (FK cascade). Success(false) when it was not there. */
    suspend fun deleteCard(gameId: GameId, cardId: CardId): AppResult<Boolean>
}

/** Spec 013 AC-14: no undo. Wins reopened by the delete are re-awarded by Play's reconcile (spec 010 AC-7). */
internal class DeleteCardUseCase(private val repository: PlayRepository) {
    suspend operator fun invoke(gameId: GameId, cardId: CardId): AppResult<Boolean>
}
```

`feature/play/presentation`:
```kotlin
internal object PatternPickerRules {
    sealed interface Toggle {
        data class Changed(val selection: Set<PatternId>) : Toggle
        data object Unchanged : Toggle          // unknown id
        data object NeedsOne : Toggle           // AC-3: unticking the only selected Pattern, when keepOne
    }
    fun toggle(selection: Set<PatternId>, id: PatternId, known: List<WinPattern>, keepOne: Boolean): Toggle
    fun toUi(…, savesOnTap: Boolean, needsOneHint: Boolean): PatternPickerUi
}

/** savesOnTap: no confirm button, a close action instead (AC-1). needsOneHint: AC-3's message. */
data class PatternPickerUi(…, val savesOnTap: Boolean = false, val needsOneHint: Boolean = false)

sealed interface PlayEvent {
    …                                         // ConfirmPicker is removed: Play's picker saves on toggle (Risks R3)
    data class OpenCard(val cardId: String) : PlayEvent      // AC-9
    data object CloseCard : PlayEvent                        // AC-11
    data object OpenDeleteCard : PlayEvent                   // AC-14
    data object CancelDeleteCard : PlayEvent
    data object ConfirmDeleteCard : PlayEvent
}

data class PlayUiState(…, val cardDetail: CardDetailUi? = null)

/** AC-10. wins in the order they were won. */
data class CardDetailUi(
    val card: PlayCardUi,
    val wins: List<CardWinUi>,
    val deletePromptOpen: Boolean,
    val isDeleting: Boolean,
)
data class CardWinUi(val patternName: PatternName, val call: CallUi)

data class PlayCardUi(…, val wonCells: List<Int> = emptyList())          // AC-17 to AC-19
data class PlayCellUi(…, val isWon: Boolean = false)                      // AC-21
```
- `GamePatternsEvent.ConfirmPicker` stays for step 3 only; Game detail's sheet uses `TogglePattern` (which saves) and `DismissPicker` (which only closes).
- While `cardDetail` is set, the board is disabled and "Finish game" is not offered (as with the picker today).
- `cardDetail` is derived from the snapshot each time, so it always shows the current Card, marks and wins (AC-12, AC-16), and becomes null when the Card is no longer playable (AC-15).

## Data
- `DefaultPlayRepository.deleteCard`: `cardDao.getById` to check the Card belongs to the Game, then `cardDao.delete`. Wins are removed by the existing cascade.
- No entity, DAO signature or schema change. **No migration.**

## UI
- **Android (`sharedUI`)**
  - `PatternPickerSheet`: when `savesOnTap`, no confirm button; a close action in its top row; the `needsOneHint` text under the list. Step 3 (`SetupPatternsScreen`) unchanged.
  - `PlayScreen`: each Card of the row is clickable (`Role.Button`, label "Card 3, open", "won" when `wonCells` is not empty) → `OpenCard`. `CardDetailScreen` (new file, `ui/play/CardDetailScreen.kt`) is drawn full-screen over Play while `cardDetail != null`, with its own `BackHandler` → `CloseCard`; "Edit" calls a new `onEditCard(cardId)` that `BingleNavHost` routes to `CardEditor(gameId, cardId)`; the delete prompt is an `AlertDialog`. The Bingo! dialog is drawn last, so it shows over Card detail.
  - `designsystem/WinGlow.kt`: a `Modifier.winGlow(phase)` that draws a gold blurred border and a few sparkles in `drawBehind`. One `rememberInfiniteTransition` per screen feeds every Cell through a `CompositionLocal`, so animating draws but never recomposes (AC-22). Reduced motion: `androidMain` reads `Settings.Global.ANIMATOR_DURATION_SCALE == 0f` (an `expect`/`actual` in `sharedUI`); the phase is then fixed.
  - `ReadOnlyCardGrid` gets `winStyle: WinStyle = WinStyle.Outline`; Play, Bingo! and Card detail pass `WinStyle.Glow`. Finished game keeps `Outline`.
  - Strings: `values/strings.xml` and `values-es/strings.xml`.
- **iOS (`iosApp/Features/Play`)**
  - `PatternPickerView`: same as Android, driven by `savesOnTap` / `needsOneHint`.
  - `PlayView`: Cards in the row become `Button`s → `OpenCard`; `.navigationDestination(isPresented:)` bound to `state.cardDetail != nil` pushes `CardDetailView` (new), whose back sends `CloseCard`. "Edit" opens the existing `CardEditorView` as a full-screen cover from Play (changed during PR 3: iOS has no Card editor route; the editor is a cover everywhere, so no swipe skips its leave prompt). Play's state is observed for the model's lifetime, so the pushed Card detail keeps updating (see `docs/standards/swift.md`).
  - `DesignSystem/WinGlow.swift`: a `ViewModifier` drawing the halo rings and the sparkle in `Canvas`es under a `TimelineView(.animation)` capped at 30 fps, paused with `@Environment(\.accessibilityReduceMotion)`. Every Cell reads the same clock (the system time), so they pulse together.
  - String Catalog `en` + `es`.

## Test strategy
| AC | Test |
|---|---|
| AC-1 | `PatternPickerRulesTest.savesOnTap when not setup`; `PlayViewModelTest.picker from Play has no confirm`; `GamePatternsViewModelTest.change sheet saves on tap, step 3 does not` |
| AC-2 | `PlayViewModelTest.toggling a Pattern saves it at once`; `PlayViewModelTest.dismissing after a toggle keeps the change`; `GamePatternsViewModelTest.toggle on Game detail saves at once` |
| AC-3 | `PatternPickerRulesTest.unticking the only Pattern needs one`; `PlayViewModelTest.last Pattern stays selected with hint` |
| AC-4 | `PlayViewModelTest.ticking a completed Pattern announces the win and keeps the picker open`; `GamePatternsViewModelTest` same |
| AC-5 | `PlayViewModelTest.unticking a won Pattern keeps its wins` (spec 003 tests kept) |
| AC-6 | `PlayViewModelTest.created Pattern is selected and saved`; `GamePatternsViewModelTest` same |
| AC-7 | `PlayViewModelTest.fast toggles end on the shown selection and announce once` |
| AC-8 | `GamePatternsViewModelTest.step 3 saves only on confirm` (existing, kept) |
| AC-9, AC-11 | `PlayViewModelTest.OpenCard shows card detail; CloseCard hides it` |
| AC-10 | `PlayViewModelTest.card detail lists the Card's wins with Pattern and Call` |
| AC-12, AC-16 | `PlayViewModelTest.card detail follows an edited Card` |
| AC-13 | `PlayViewModelTest.edit that completes a Pattern announces while card detail is open`; `…edit that breaks a win removes it` |
| AC-14 | `DeleteCardUseCaseTest`; `DefaultPlayRepositoryTest.deleteCard removes the Card and its wins`; `PlayViewModelTest.delete asks, then removes the Card and closes detail`; `…cancel keeps it`; `…double confirm deletes once` |
| AC-15 | `PlayViewModelTest.card detail closes when the Card is deleted elsewhere or becomes a Draft` |
| AC-17, AC-18 | `PlayCardMapperTest.wonCells is the union of the Card's won shapes` |
| AC-19 | `PlayCardMapperTest.wonCells drops a removed win` |
| AC-20, AC-22 | Manual on emulator and simulator: Reduce Motion on/off; 36 Cards with wins (as spec 010 AC-18) |
| AC-21 | `PlayCardMapperTest.won cells are flagged isWon`; manual TalkBack and VoiceOver; contrast checked against the theme's colors in light and dark |
| AC-23 | Manual in Spanish on both platforms; every new key has an `es` value (checked in the `/verify` review) |
| AC-24 | Covered: nothing here touches the network |
| Edge: save failure | `PlayViewModelTest.failed toggle reverts to the stored selection and shows an error` |
| Edge: only Card deleted | `PlayViewModelTest.deleting the last Card leaves an empty row` |
| Edge: reopened Pattern | `PlayViewModelTest.deleting the only winner re-awards another completing Card` |

## Risks & open questions
- **R1. Two writers for active Patterns.** Game detail's `GamePatternsViewModel` and Play's `PlayViewModel` are not open at once (Play is pushed over Game detail and Game detail's sheet is not shown under it), so their separate locks never race. Same as spec 012.
- **R2. Glow performance with 36 Cards (AC-22).** Mitigated by drawing in the draw phase from one shared animation clock, and by animating only Cells that are won. Checked on a low-end emulator profile before the PR.
- **R3. `PlayEvent.ConfirmPicker`** has no use left in Play. It is removed with its tests rewritten to the new behaviour (save on toggle), not weakened: every confirm test becomes a toggle test with the same expectations.
- **R4. Gold on the light theme.** Bright gold on white can fall below 4.5:1 for the number. The glow sits around the Cell, inside the gap between Cells. A won Cell's dauber turns gold with a near-black number (over 10:1), and its border is a thick dark gold (about 4:1 on white), so a won Cell differs from a marked one by more than colour and AC-21 holds. The sparkle shows only while animated and only on full-size Cards; it is decoration, not the cue. (Changed during PR 2: the gold dauber reads better on the client's phones than a star mark.)
- **R5. Reduced motion on Android** has no Compose API; reading the animator scale in `androidMain` is the usual way. If the owner prefers, the Compose default (animations jump to their end when the scale is 0) is enough on its own.

## New dependencies / ADRs
None. No new library, no new module, no migration, no `pbxproj` edit.
