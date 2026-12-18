package com.beam.bingle.feature.patterns.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.common.PatternNameProblem
import com.beam.bingle.core.common.PatternNameRules
import com.beam.bingle.core.model.CardLayout
import com.beam.bingle.core.model.Column
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.patterns.domain.CountActiveGamesUseCase
import com.beam.bingle.feature.patterns.domain.DeletePatternUseCase
import com.beam.bingle.feature.patterns.domain.LoadPatternUseCase
import com.beam.bingle.feature.patterns.domain.ObservePatternLibraryUseCase
import com.beam.bingle.feature.patterns.domain.PatternCheck
import com.beam.bingle.feature.patterns.domain.SavePatternResult
import com.beam.bingle.feature.patterns.domain.SavePatternUseCase
import com.beam.bingle.feature.patterns.domain.customName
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
 * The Pattern editor (spec 005 AC-8 to AC-24): drawing, naming, Save, the same-shape notice, the leave
 * prompts and Delete.
 *
 * @param patternId the custom Pattern to edit, or null for a new, empty one.
 * @param kind the kind of a new Pattern (spec 014 AC-30a); an edited one keeps its own, and a lucky one's shape is locked
 *   (AC-30b).
 */
class PatternEditorViewModel internal constructor(
    private val patternId: PatternId?,
    private val builtInNames: BuiltInPatternNames,
    kind: PatternKind,
    private val observeLibrary: ObservePatternLibraryUseCase,
    private val loadPattern: LoadPatternUseCase,
    private val savePattern: SavePatternUseCase,
    private val countActiveGames: CountActiveGamesUseCase,
    private val deletePattern: DeletePatternUseCase,
) : ViewModel() {
    private data class Snapshot(val shape: Set<Int>, val name: String)

    private data class Editor(
        /** Null while loading, or when the Pattern can't be opened. */
        val shape: Set<Int>?,
        /** What the editor opened with, to detect unsaved changes (AC-21). */
        val original: Snapshot?,
        val name: String = "",
        val isLoading: Boolean = false,
        val nameProblem: PatternNameProblem? = null,
        val needsCell: Boolean = false,
        val dialog: PatternEditorDialog? = null,
        val error: PatternEditorError? = null,
        /** The live custom Patterns, for the leave prompt's check (AC-18, AC-19); null until read, or if the read failed. */
        val custom: List<WinPattern>? = null,
        val isSaving: Boolean = false,
        /** An effect was sent: every later event is ignored, so it is sent once. */
        val isClosing: Boolean = false,
        /** A new Pattern's kind, or the edited Pattern's once loaded. */
        val kind: PatternKind = PatternKind.REGULAR,
    )

    private val editor = MutableStateFlow(
        if (patternId == null) {
            Editor(shape = emptySet(), original = Snapshot(emptySet(), ""), kind = kind)
        } else {
            Editor(null, null, isLoading = true)
        },
    )
    private val state = MutableStateFlow(render(editor.value))
    val uiState: StateFlow<PatternEditorUiState> = state.asStateFlow()

    private val effectChannel = Channel<PatternEditorEffect>(Channel.BUFFERED)
    val effects: Flow<PatternEditorEffect> = effectChannel.receiveAsFlow()

    init {
        if (patternId != null) viewModelScope.launch { open(patternId) }
        viewModelScope.launch {
            // A failed read leaves `custom` null: the leave prompt then offers Save, which reports its own error.
            observeLibrary().catch { }.collect { library -> update { it.copy(custom = library.allCustom) } }
        }
    }

    fun onEvent(event: PatternEditorEvent) {
        if (editor.value.isSaving || editor.value.isClosing) return
        when (event) {
            is PatternEditorEvent.ToggleCell -> if (event.index in 0 until CardLayout.CELL_COUNT) {
                draw { if (event.index in it) it - event.index else it + event.index }
            }
            PatternEditorEvent.Clear -> draw { emptySet() }
            is PatternEditorEvent.NameChanged -> update {
                if (it.shape == null || it.dialog != null) it else it.copy(name = event.name, nameProblem = null, error = null)
            }
            PatternEditorEvent.Save -> {
                val dialog = editor.value.dialog
                if (dialog == null || dialog == PatternEditorDialog.LeaveSavable) save(allowSameShape = false)
            }
            PatternEditorEvent.SaveAnyway -> if (editor.value.dialog is PatternEditorDialog.SameShape) save(allowSameShape = true)
            PatternEditorEvent.Leave -> leave()
            PatternEditorEvent.Discard -> if (editor.value.dialog.isLeavePrompt()) close(PatternEditorEffect.Closed)
            PatternEditorEvent.KeepEditing -> update { it.copy(dialog = null) }
            PatternEditorEvent.Delete -> askDelete()
            PatternEditorEvent.ConfirmDelete -> delete()
        }
    }

    private suspend fun open(id: PatternId) {
        val pattern = when (val result = loadPattern(id)) {
            is AppResult.Success -> result.value
            is AppResult.Failure -> {
                update { it.copy(isLoading = false, error = PatternEditorError.LOAD_FAILED) }
                return
            }
        }
        update {
            if (pattern == null) {
                it.copy(isLoading = false, error = PatternEditorError.NOT_FOUND)
            } else {
                // A custom Pattern has one shape (AC-7, Q1).
                val shape = pattern.preview
                it.copy(
                    shape = shape,
                    original = Snapshot(shape, pattern.customName),
                    name = pattern.customName,
                    isLoading = false,
                    kind = pattern.kind,
                )
            }
        }
    }

    /** Grid input. Ignored while loading, while a dialog is open, or when the shape is locked (spec 014 AC-30b). */
    private fun draw(change: (Set<Int>) -> Set<Int>) = update {
        val shape = it.shape
        if (shape == null || it.dialog != null || !it.canEditShape()) it else it.copy(shape = change(shape), needsCell = false, error = null)
    }

    /** A saved lucky Pattern's shape can't change (spec 014 AC-30b). */
    private fun Editor.canEditShape(): Boolean = !(kind == PatternKind.LUCKY && patternId != null)

    private fun save(allowSameShape: Boolean) {
        // Claimed atomically before the coroutine starts, so a second tap is ignored (AC-17).
        val before = editor.getAndUpdate { if (it.isSaving || it.shape == null) it else it.copy(isSaving = true, dialog = null, error = null) }
        val shape = before.shape
        if (before.isSaving || shape == null) return
        render()
        viewModelScope.launch {
            when (val result = savePattern(patternId, before.name, shape, builtInNames.names, allowSameShape, before.kind)) {
                // Stay in "saving" so nothing changes before the screen closes.
                is SavePatternResult.Saved -> close(PatternEditorEffect.Saved(result.id.value))
                is SavePatternResult.Invalid -> update {
                    it.copy(isSaving = false, nameProblem = result.check.nameProblem, needsCell = result.check.needsCell)
                }
                is SavePatternResult.SameShape -> update { it.copy(isSaving = false, dialog = PatternEditorDialog.SameShape(result.pattern.name)) }
                is SavePatternResult.ShapeTaken -> update { it.copy(isSaving = false, dialog = PatternEditorDialog.ShapeTaken(result.pattern.name)) }
                // The edited Pattern was deleted meanwhile: nothing was saved, as with a storage failure (as in the Card editor).
                SavePatternResult.NotFound, is SavePatternResult.Failed -> update {
                    it.copy(isSaving = false, error = PatternEditorError.SAVE_FAILED)
                }
            }
        }
    }

    private fun leave() {
        val current = editor.value
        val shape = current.shape
        when {
            // Back while a dialog is open closes the dialog, like "Keep editing".
            current.dialog != null -> update { it.copy(dialog = null) }
            // Loading, or the Pattern can't be opened: nothing to lose.
            shape == null -> close(PatternEditorEffect.Closed)
            Snapshot(shape, current.name.trim()) == current.original -> close(PatternEditorEffect.Closed) // AC-21
            else -> {
                // Decided now, on the input as it is, like the Card editor. Without the custom Patterns, Save is
                // offered: it reports its own error.
                val custom = current.custom
                val savable = custom == null || PatternCheck.of(patternId, current.name, shape, builtInNames.names, custom, current.kind).isValid
                update { it.copy(dialog = if (savable) PatternEditorDialog.LeaveSavable else PatternEditorDialog.LeaveUnsavable) }
            }
        }
    }

    /** Asks at once; the number of Games using it fills in when read, or stays unknown if that fails (AC-24). */
    private fun askDelete() {
        val id = patternId ?: return
        val current = editor.value
        if (current.shape == null || current.dialog != null) return
        update { it.copy(dialog = PatternEditorDialog.ConfirmDelete(activeGameCount = null), error = null) }
        viewModelScope.launch {
            val count = (countActiveGames(id) as? AppResult.Success)?.value ?: return@launch
            update { if (it.dialog == PatternEditorDialog.ConfirmDelete(null)) it.copy(dialog = PatternEditorDialog.ConfirmDelete(count)) else it }
        }
    }

    private fun delete() {
        val id = patternId ?: return
        val before = editor.getAndUpdate {
            if (it.isSaving || it.dialog !is PatternEditorDialog.ConfirmDelete) it else it.copy(isSaving = true, dialog = null)
        }
        if (before.isSaving || before.dialog !is PatternEditorDialog.ConfirmDelete) return
        render()
        viewModelScope.launch {
            when (deletePattern(id)) {
                is AppResult.Success -> close(PatternEditorEffect.Closed)
                is AppResult.Failure -> update { it.copy(isSaving = false, error = PatternEditorError.DELETE_FAILED) }
            }
        }
    }

    private fun close(effect: PatternEditorEffect) {
        update { it.copy(isClosing = true, dialog = null) }
        effectChannel.trySend(effect)
    }

    private fun update(change: (Editor) -> Editor) {
        editor.update(change)
        render()
    }

    private fun render() {
        state.value = render(editor.value)
    }

    private fun render(editor: Editor): PatternEditorUiState {
        val shape = editor.shape
        return PatternEditorUiState(
            isNew = patternId == null,
            isLoading = editor.isLoading,
            cells = shape?.let { selected ->
                (0 until CardLayout.CELL_COUNT).map { i ->
                    // A lucky shape's center is a Cell like any other (spec 014 AC-30a), so it is not drawn as FREE.
                    val isFree = i == CardLayout.CENTER && editor.kind != PatternKind.LUCKY
                    PatternCellUi(i, Column.of(i), i / CardLayout.SIZE_PER_SIDE + 1, isFree, i in selected)
                }
            }.orEmpty(),
            cellCount = shape?.size ?: 0,
            name = editor.name,
            nameLength = PatternNameRules.length(editor.name),
            nameProblem = editor.nameProblem,
            needsCell = editor.needsCell,
            dialog = editor.dialog,
            error = editor.error,
            isSaving = editor.isSaving,
            isLucky = editor.kind == PatternKind.LUCKY,
            canEditShape = editor.canEditShape(),
        )
    }

    private companion object {
        fun PatternEditorDialog?.isLeavePrompt(): Boolean =
            this == PatternEditorDialog.LeaveSavable || this == PatternEditorDialog.LeaveUnsavable
    }
}
