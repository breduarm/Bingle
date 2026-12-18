package com.beam.bingle.feature.patterns.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.patterns.domain.ObservePatternLibraryUseCase
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

/**
 * The Pattern library (spec 005 AC-3 to AC-7, spec 014 AC-30). No events: "New pattern", "New lucky pattern" and a row
 * tap are navigation.
 */
class PatternLibraryViewModel internal constructor(observeLibrary: ObservePatternLibraryUseCase) : ViewModel() {
    val uiState: StateFlow<PatternLibraryUiState> = observeLibrary()
        .map<_, PatternLibraryUiState> { library ->
            PatternLibraryUiState.Content(
                builtIns = library.builtIns.map { it.row(isBuiltIn = true) },
                custom = library.custom.map { it.row(isBuiltIn = false) },
                luckyBuiltIns = library.luckyBuiltIns.map { it.row(isBuiltIn = true) },
                lucky = library.lucky.map { it.row(isBuiltIn = false) },
            )
        }
        .catch { emit(PatternLibraryUiState.Error) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PatternLibraryUiState.Loading)

    private fun WinPattern.row(isBuiltIn: Boolean) =
        PatternRowUi(id.value, name, preview.sorted(), preview.size, isBuiltIn, isLucky = kind == PatternKind.LUCKY)
}
