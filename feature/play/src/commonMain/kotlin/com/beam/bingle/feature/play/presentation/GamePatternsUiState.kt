package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.PatternName

/**
 * A Game's active Patterns outside Play (spec 012): setup step 3 (AC-10 to AC-12), and Game detail's Patterns
 * section with its "Change" picker (AC-18, AC-20).
 *
 * @property active the active Patterns the catalog knows, in catalog order (AC-18).
 * @property picker the picker while it is open; step 3 shows it as a full screen, Game detail as a sheet.
 * @property saveFailed the last save failed and nothing changed; show it once, then send [GamePatternsEvent.SaveErrorShown].
 * @property bingo wins a "Change" on Game detail just made, to announce at once (plan R1); null otherwise.
 */
data class GamePatternsUiState(
    val isLoading: Boolean = true,
    val loadFailed: Boolean = false,
    val active: List<ActivePatternUi> = emptyList(),
    val picker: PatternPickerUi? = null,
    val saveFailed: Boolean = false,
    val bingo: BingoUi? = null,
) {
    /** The regular active Patterns, drawn first (spec 014 AC-25). */
    val activeRegular: List<ActivePatternUi> get() = active.filterNot { it.isLucky }

    /** The lucky active Patterns, the "Lucky numbers" group after the regular ones (spec 014 AC-25). */
    val activeLucky: List<ActivePatternUi> get() = active.filter { it.isLucky }
}

/**
 * @property preview the cell indices of the shape to draw on a 5×5 grid, row-major.
 * @property isLucky a lucky Pattern: Game detail groups these under "Lucky numbers" (spec 014 AC-25).
 */
data class ActivePatternUi(val id: String, val name: PatternName, val preview: List<Int>, val isWon: Boolean, val isLucky: Boolean = false)
