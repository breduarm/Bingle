package com.beam.bingle.feature.cards.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.CardRules
import com.beam.bingle.core.model.Cell
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.GameId
import com.beam.bingle.core.model.LuckyPatterns
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.cards.domain.CardEntry
import com.beam.bingle.feature.cards.domain.CardLabel
import com.beam.bingle.feature.cards.domain.DeleteCardUseCase
import com.beam.bingle.feature.cards.domain.LoadCardUseCase
import com.beam.bingle.feature.cards.domain.ObserveLuckyPatternsUseCase
import com.beam.bingle.feature.cards.domain.SaveCardResult
import com.beam.bingle.feature.cards.domain.SaveCardUseCase
import com.beam.bingle.feature.cards.importing.domain.ImportReview
import com.beam.bingle.feature.cards.importing.domain.ImportedCard
import com.beam.bingle.feature.cards.importing.domain.LuckyMove
import com.beam.bingle.feature.cards.importing.domain.ReadFlag
import com.beam.bingle.feature.cards.importing.presentation.ImportFlag
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The Card editor (spec 002 AC-9 to AC-42): typing through [CardEntry], live validation, Save, the
 * leave prompts, the duplicate-Card warning and Delete.
 *
 * A lucky Card's editor (spec 014 AC-6 to AC-7d, AC-12) also offers the lucky Patterns to route typing through, shows the
 * shape being made, and asks for a name when Save makes a lucky Pattern no regular Pattern names.
 *
 * Opened from an import's review ([importing], spec 006 AC-28 to AC-30), it edits that Card of the import instead: Save
 * ("Done") writes into the import and stores nothing, Delete is "Remove from import", and a lucky Card whose shape
 * changes takes the lucky Pattern of its new shape, or a new one.
 *
 * @param cardId the Card or Draft to edit, or null for a new, blank Card.
 * @param kind the kind of a new Card, from where it is added (spec 014 AC-8). An edited Card keeps its own.
 */
class CardEditorViewModel internal constructor(
    private val gameId: GameId,
    private val cardId: CardId?,
    kind: CardKind,
    private val regularNames: RegularPatternNames,
    private val loadCard: LoadCardUseCase,
    private val saveCard: SaveCardUseCase,
    private val deleteCard: DeleteCardUseCase,
    private val observeLuckyPatterns: ObserveLuckyPatternsUseCase,
    private val importing: ImportEditing? = null,
) : ViewModel() {
    /** What the editor holds. The UI state is rendered from it after every change. */
    private data class Editor(
        /** Null while loading, or when the Card could not be opened. */
        val entry: CardEntry?,
        /** The Cells and trimmed label the editor opened with, to detect unsaved changes (AC-36). */
        val original: Snapshot?,
        val label: String = "",
        val isLoading: Boolean = false,
        val dialog: EditorDialog? = null,
        val error: EditorError? = null,
        val isSaving: Boolean = false,
        /** Close was sent: every later event is ignored, so Close is sent once. */
        val isClosing: Boolean = false,
        /** A new Card's kind, or the edited Card's once loaded. */
        val kind: CardKind = CardKind.REGULAR,
        /** The lucky Patterns to choose from; empty in a regular Card's editor. */
        val luckyPatterns: List<WinPattern> = emptyList(),
        val chosen: PatternId? = null,
        /** How the save that asked for a Pattern name was made, to repeat it with the name. */
        val pendingSave: PendingSave? = null,
        /** In import mode, the Card as opened: its read flags show until their Cells change (spec 006 AC-28). */
        val imported: ImportedCard? = null,
    )

    private data class PendingSave(val asDraft: Boolean, val allowDuplicate: Boolean)

    private data class Snapshot(val layout: CardLayout, val label: String?)

    private val editor = MutableStateFlow(
        if (importing != null) {
            openImported(importing)
        } else if (cardId == null) {
            // A lucky Card starts with every Cell empty, the center included (spec 014 AC-6).
            val blank = if (kind == CardKind.LUCKY_NUMBERS) LUCKY_BLANK else CardLayout.blank()
            Editor(entry = CardEntry.open(blank), original = Snapshot(blank, null), kind = kind)
        } else {
            Editor(entry = null, original = null, isLoading = true)
        },
    )
    private val state = MutableStateFlow(render(editor.value))
    val uiState: StateFlow<CardEditorUiState> = state.asStateFlow()

    private val effectChannel = Channel<CardEditorEffect>(Channel.BUFFERED)
    val effects: Flow<CardEditorEffect> = effectChannel.receiveAsFlow()

    private var luckyPatternsJob: Job? = null

    init {
        when {
            importing != null -> if (editor.value.kind == CardKind.LUCKY_NUMBERS) watchLuckyPatterns()
            cardId != null -> viewModelScope.launch { open(cardId) }
            kind == CardKind.LUCKY_NUMBERS -> watchLuckyPatterns()
        }
    }

    /** Spec 006 AC-28: the Card exactly as the review holds it; gone from the import, it can't be opened. */
    private fun openImported(target: ImportEditing): Editor {
        val card = target.session.card(target.key) ?: return Editor(entry = null, original = null, error = EditorError.LoadFailed)
        return Editor(
            entry = CardEntry.open(card.layout),
            original = Snapshot(card.layout, card.label),
            label = card.label.orEmpty(),
            kind = card.kind,
            imported = card,
        )
    }

    /** Keeps the lucky Pattern choice current; a read failure leaves it empty, and typing still works. */
    private fun watchLuckyPatterns() {
        if (luckyPatternsJob != null) return
        luckyPatternsJob = viewModelScope.launch {
            observeLuckyPatterns()
                // Not logged: there is no logger yet (tech debt #7). Typing and Save still work without the choice.
                .catch { emit(emptyList()) }
                .collect { patterns -> update { it.copy(luckyPatterns = patterns) } }
        }
    }

    fun onEvent(event: CardEditorEvent) {
        // A save or delete is running, or has succeeded, or the editor is closing (AC-31).
        if (editor.value.isSaving || editor.value.isClosing) return
        when (event) {
            // Indices come from Swift and Compose as plain Ints: one outside the grid is ignored.
            is CardEditorEvent.CellTapped -> if (event.index.isCell()) edit { it.focus(event.index) }
            is CardEditorEvent.ChoosePattern -> choose(event.id)
            is CardEditorEvent.PatternNameChanged -> update {
                val dialog = it.dialog
                if (dialog is EditorDialog.NameLuckyPattern) it.copy(dialog = dialog.copy(name = event.name)) else it
            }
            CardEditorEvent.ConfirmPatternName -> if (importing != null) confirmImportedName() else confirmPatternName()
            is CardEditorEvent.Digit -> if (event.value in 0..9) edit { it.typeDigit('0' + event.value) }
            CardEditorEvent.Backspace -> edit { it.backspace() }
            CardEditorEvent.Next -> edit { it.next() }
            is CardEditorEvent.MakeFree -> if (event.index.isCell()) edit { it.makeFree(event.index) }
            is CardEditorEvent.MakeNumber -> if (event.index.isCell()) edit { it.makeNumber(event.index) }
            is CardEditorEvent.LabelChanged -> changeLabel(event.label)
            // In import mode every way to save writes into the import: drafts and duplicates are decided on "Save all".
            CardEditorEvent.Save, CardEditorEvent.SaveAsDraft, CardEditorEvent.SaveAnyway -> when {
                importing != null -> saveImported(importing, patternName = null)
                event == CardEditorEvent.Save -> save(asDraft = false, allowDuplicate = false)
                event == CardEditorEvent.SaveAsDraft -> save(asDraft = true, allowDuplicate = false)
                else -> save(asDraft = false, allowDuplicate = true)
            }
            CardEditorEvent.Leave -> leave()
            CardEditorEvent.Discard -> if (editor.value.dialog.isLeavePrompt()) close()
            CardEditorEvent.KeepEditing -> update { it.copy(dialog = null, pendingSave = null) }
            // "Remove from import" (spec 006 AC-32): no prompt, as in the review list.
            CardEditorEvent.Delete -> if (importing != null) removeImported(importing) else update {
                val canAsk = cardId != null && it.entry != null && it.dialog == null
                if (canAsk) it.copy(dialog = EditorDialog.ConfirmDelete, error = null) else it
            }
            CardEditorEvent.ConfirmDelete -> delete()
        }
    }

    private suspend fun open(id: CardId) {
        val card = when (val loaded = loadCard(id)) {
            is AppResult.Success -> loaded.value?.takeIf { it.gameId == gameId }
            is AppResult.Failure -> null
        }
        update {
            if (card == null) {
                it.copy(isLoading = false, error = EditorError.LoadFailed)
            } else {
                // Exactly as saved: numbers, FREE, empty, and the same flags (AC-14, AC-37).
                it.copy(
                    entry = CardEntry.open(card.layout),
                    original = Snapshot(card.layout, card.label),
                    label = card.label.orEmpty(),
                    isLoading = false,
                    kind = card.kind,
                )
            }
        }
        if (card?.kind == CardKind.LUCKY_NUMBERS) watchLuckyPatterns()
    }

    /** Spec 014 AC-7a to AC-7c: route typing through a lucky Pattern's Cells, or through every Cell again. */
    private fun choose(id: String?) = update {
        val entry = it.entry
        val pattern = id?.let { chosen -> it.luckyPatterns.firstOrNull { p -> p.id.value == chosen } }
        when {
            entry == null || it.dialog != null || it.kind != CardKind.LUCKY_NUMBERS -> it
            pattern == null -> it.copy(entry = entry.unchoose(), chosen = null)
            else -> it.copy(entry = entry.choose(pattern.shapes.first()), chosen = pattern.id, error = null)
        }
    }

    private fun confirmPatternName() {
        val current = editor.value
        val dialog = current.dialog as? EditorDialog.NameLuckyPattern ?: return
        val pending = current.pendingSave ?: return
        save(pending.asDraft, pending.allowDuplicate, patternName = dialog.name)
    }

    /** Grid input. Ignored while loading or while a dialog is open. Tapping a Cell outside the route unchooses (AC-7c). */
    private fun edit(change: (CardEntry) -> CardEntry) = update {
        val entry = it.entry
        if (entry == null || it.dialog != null) {
            it
        } else {
            val changed = change(entry)
            it.copy(entry = changed, error = null, chosen = it.chosen?.takeIf { changed.route != null })
        }
    }

    /** A label over the limit can't be entered (AC-15): the change is ignored and the counter stays at the limit. */
    private fun changeLabel(label: String) = update {
        if (it.entry == null || it.dialog != null || CardLabel.length(label) > CardLabel.MAX_LENGTH) {
            it
        } else {
            it.copy(label = label, error = null)
        }
    }

    private fun save(asDraft: Boolean, allowDuplicate: Boolean, patternName: String? = null) {
        // Atomically claim the save before the coroutine starts, so a second tap is ignored (AC-31). The name prompt
        // stays open while its name is being saved, so a refused name shows in it.
        val before = editor.getAndUpdate {
            val entry = it.entry
            val dialog = it.dialog.takeIf { patternName != null }
            if (it.isSaving || entry == null) it else it.copy(entry = entry.commit(), isSaving = true, dialog = dialog, error = null)
        }
        val entry = before.entry
        if (before.isSaving || entry == null) return
        val layout = entry.commit().layout
        render()
        viewModelScope.launch {
            val result = saveCard(
                gameId, cardId, layout, before.label, asDraft, allowDuplicate,
                kind = before.kind, patternName = patternName, builtInPatternNames = regularNames.builtIns,
            )
            when (result) {
                // Stay in "saving" so nothing more can change before the editor closes (AC-30, AC-33).
                is SaveCardResult.Saved -> effectChannel.send(CardEditorEffect.Close)
                is SaveCardResult.Invalid -> update {
                    // Empty Cells never block Save (spec 008 AC-15): it's a flagged Cell, a Missing one (spec 006 AC-37),
                    // or no number at all.
                    val error = when {
                        result.validation.fullyJudgedFlagCount > 0 -> EditorError.FlaggedCells
                        result.validation.missingCells.isNotEmpty() -> EditorError.MissingCells
                        else -> EditorError.NeedsANumber
                    }
                    it.copy(isSaving = false, error = error)
                }
                SaveCardResult.DuplicateCard -> update { it.copy(isSaving = false, dialog = EditorDialog.DuplicateCard) }
                // Spec 014 AC-12: nothing was saved; ask for a name, then save the same way with it.
                is SaveCardResult.NeedsPatternName -> update {
                    it.copy(
                        isSaving = false,
                        dialog = EditorDialog.NameLuckyPattern(name = "", problem = null),
                        pendingSave = PendingSave(asDraft, allowDuplicate),
                    )
                }
                is SaveCardResult.InvalidPatternName -> update {
                    it.copy(
                        isSaving = false,
                        // A name the player gave is shown with its problem; an automatic one taken meanwhile just asks.
                        dialog = EditorDialog.NameLuckyPattern(name = patternName.orEmpty(), problem = result.problem.takeIf { patternName != null }),
                        pendingSave = PendingSave(asDraft, allowDuplicate),
                    )
                }
                SaveCardResult.InvalidLabel -> update { it.copy(isSaving = false, error = EditorError.LabelTooLong) }
                // The edited Card vanished meanwhile: nothing was saved, as with a storage failure.
                SaveCardResult.CardNotFound, is SaveCardResult.Failed -> update {
                    it.copy(isSaving = false, dialog = null, pendingSave = null, error = EditorError.SaveFailed)
                }
            }
        }
    }

    private fun confirmImportedName() {
        val target = importing ?: return
        val dialog = editor.value.dialog as? EditorDialog.NameLuckyPattern ?: return
        saveImported(target, patternName = dialog.name)
    }

    /**
     * Spec 006 AC-28 to AC-30: the edits go into the import as [ImportReview.withLayout] keeps them. A lucky Card takes
     * the lucky Pattern of its shape, from the library or the import, else a new one named after its regular Pattern,
     * else by the user.
     */
    private fun saveImported(target: ImportEditing, patternName: String?) {
        val before = editor.getAndUpdate {
            val entry = it.entry
            val dialog = it.dialog.takeIf { patternName != null }
            if (it.isSaving || entry == null) it else it.copy(entry = entry.commit(), isSaving = true, dialog = dialog, error = null)
        }
        val entry = before.entry
        if (before.isSaving || entry == null) return
        render()
        viewModelScope.launch {
            val card = target.session.card(target.key)
            if (card == null) {
                update { it.copy(isSaving = false, dialog = null, error = EditorError.SaveFailed) }
                return@launch
            }
            val edited = ImportReview.withLayout(card, entry.commit().layout).copy(label = trimmedLabel(before.label))
            if (edited.kind != CardKind.LUCKY_NUMBERS) {
                target.session.replace(edited)
                finishSaving()
                return@launch
            }
            val custom = (target.repository.customPatterns() as? AppResult.Success)?.value.orEmpty()
            val pending = target.session.contents.value.pending
            when (val move = ImportReview.asLucky(edited, custom, pending, regularNames.builtIns, patternName, target.ids)) {
                is LuckyMove.Moved -> {
                    target.session.replace(move.card, move.newPattern)
                    finishSaving()
                }
                is LuckyMove.NeedsName -> update {
                    it.copy(isSaving = false, dialog = EditorDialog.NameLuckyPattern(name = "", problem = null), pendingSave = PendingSave(false, false))
                }
                is LuckyMove.InvalidName -> update {
                    it.copy(
                        isSaving = false,
                        dialog = EditorDialog.NameLuckyPattern(name = patternName.orEmpty(), problem = move.problem),
                        pendingSave = PendingSave(false, false),
                    )
                }
                // A lucky Card has no unreadable Cell: it came in regular (AC-20). Kept to be safe.
                is LuckyMove.Unreadable -> update { it.copy(isSaving = false, error = EditorError.FlaggedCells) }
            }
        }
    }

    private suspend fun finishSaving() {
        update { it.copy(isClosing = true, dialog = null) }
        effectChannel.send(CardEditorEffect.Close)
    }

    private fun removeImported(target: ImportEditing) {
        if (editor.value.entry == null || editor.value.dialog != null) return
        target.session.remove(target.key)
        close()
    }

    private fun leave() {
        val current = editor.value
        val entry = current.entry
        when {
            // Back while a dialog is open closes the dialog, like "Keep editing".
            current.dialog != null -> update { it.copy(dialog = null, pendingSave = null) }
            // Loading, or the Card could not be opened: there is nothing to lose.
            entry == null -> close()
            else -> {
                // The layout is judged as if committed, but the entry is left alone: "Keep editing"
                // must keep a Cell still being typed, unjudged and able to take its next digit (AC-35).
                val layout = entry.commit().layout
                // Compared as Save would store them: empty Cells as FREE, so emptying a FREE Cell is no change (spec 008);
                // in an import as the import keeps them, where an emptied regular Cell is Missing (spec 006 AC-29).
                val imported = current.imported
                val unchanged = current.original?.let { original ->
                    val sameCells = if (imported != null) {
                        ImportReview.withLayout(imported, layout).layout == ImportReview.withLayout(imported, original.layout).layout
                    } else {
                        CardRules.withEmptyAsFree(layout) == CardRules.withEmptyAsFree(original.layout)
                    }
                    sameCells && trimmedLabel(current.label) == original.label
                } ?: false
                if (unchanged) {
                    close() // AC-36
                } else {
                    // Judged as Save would judge it, empty Cells as FREE (spec 008 AC-16).
                    val valid = CardRules.validate(CardRules.withEmptyAsFree(layout)).isValid
                    val dialog = when {
                        importing != null -> EditorDialog.LeaveImport
                        valid -> EditorDialog.LeaveValid
                        else -> EditorDialog.LeaveInvalid
                    }
                    update { it.copy(dialog = dialog) }
                }
            }
        }
    }

    private fun delete() {
        val id = cardId ?: return
        val before = editor.getAndUpdate {
            if (it.isSaving || it.dialog != EditorDialog.ConfirmDelete) it else it.copy(isSaving = true, dialog = null)
        }
        if (before.isSaving || before.dialog != EditorDialog.ConfirmDelete) return
        render()
        viewModelScope.launch {
            when (deleteCard(id)) {
                is AppResult.Success -> effectChannel.send(CardEditorEffect.Close)
                is AppResult.Failure -> update { it.copy(isSaving = false, error = EditorError.DeleteFailed) }
            }
        }
    }

    private fun close() {
        update { it.copy(isClosing = true, dialog = null) }
        effectChannel.trySend(CardEditorEffect.Close)
    }

    private fun update(change: (Editor) -> Editor) {
        editor.update(change)
        render()
    }

    private fun render() {
        state.value = render(editor.value)
    }

    private fun render(editor: Editor): CardEditorUiState {
        val entry = editor.entry
        val base = CardEditorUiState(
            isNew = cardId == null && importing == null,
            isImport = importing != null,
            isLoading = editor.isLoading,
            label = editor.label,
            labelLength = CardLabel.length(editor.label),
            dialog = editor.dialog,
            error = editor.error,
            isSaving = editor.isSaving,
        )
        if (entry == null) return base
        val cells = entry.layout.cells
        val flags = CardRules.validate(entry.layout, ignoring = entry.unjudged).flags
        val route = entry.route.orEmpty().toSet()
        val isLucky = editor.kind == CardKind.LUCKY_NUMBERS
        val shape = LuckyPatterns.shapeOf(entry.layout)
        return base.copy(
            cells = cells.mapIndexed { index, cell ->
                val column = Column.of(index)
                CellUi(
                    column = column,
                    row = index / CardLayout.SIZE_PER_SIDE + 1,
                    rangeStart = column.range.first,
                    rangeEnd = column.range.last,
                    text = (cell as? Cell.Number)?.value?.toString().orEmpty(),
                    isFree = cell == Cell.Free,
                    isEmpty = cell == Cell.Empty,
                    flags = flags[index].orEmpty(),
                    isFocused = index == entry.focus,
                    isInRoute = index in route,
                    isMissing = cell == Cell.Missing,
                    readFlag = editor.imported?.takeIf { it.layout.cells[index] == cell }?.flags?.get(index)?.toUi(),
                )
            },
            focusedIndex = entry.focus,
            keypad = entry.focus?.let { if (cells[it] == Cell.Free) KeypadMode.FREE else KeypadMode.NUMBER },
            // The kind is chosen by where the Card is added, never by its layout (spec 014 AC-8).
            isLuckyNumbers = isLucky,
            luckyPatterns = editor.luckyPatterns.map { it.toUi() },
            chosenPatternId = editor.chosen?.value,
            luckyShape = if (isLucky) shape else emptySet(),
            luckyShapeName = if (isLucky) LuckyPatterns.findByShape(shape, editor.luckyPatterns)?.text else null,
            emptyCount = cells.count { it == Cell.Empty },
            missingCount = cells.count { it == Cell.Missing },
        )
    }

    private companion object {
        val LUCKY_BLANK = CardLayout(List(CardLayout.CELL_COUNT) { Cell.Empty })

        val WinPattern.text: String get() = (name as? PatternName.Custom)?.text.orEmpty()

        fun WinPattern.toUi(): LuckyPatternUi = LuckyPatternUi(id.value, text, shapes.first(), isBuiltIn)

        fun trimmedLabel(raw: String): String? = raw.trim().ifEmpty { null }

        fun Int.isCell(): Boolean = this in 0 until CardLayout.CELL_COUNT

        fun EditorDialog?.isLeavePrompt(): Boolean =
            this == EditorDialog.LeaveInvalid || this == EditorDialog.LeaveValid || this == EditorDialog.LeaveImport

        fun ReadFlag.toUi(): ImportFlag = when (this) {
            ReadFlag.CHECK -> ImportFlag.CHECK
            ReadFlag.UNREADABLE -> ImportFlag.UNREADABLE
            ReadFlag.MISSING -> ImportFlag.MISSING
        }
    }
}
