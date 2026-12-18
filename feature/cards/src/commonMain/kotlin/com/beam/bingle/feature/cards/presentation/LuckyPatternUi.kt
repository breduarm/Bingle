package com.beam.bingle.feature.cards.presentation

/**
 * A lucky Pattern the lucky Card editor offers (spec 014 AC-7a). [id] is a plain String so Swift can read it.
 *
 * @property shape its Cells, for the 5×5 preview.
 * @property isBuiltIn one of "1", "4", "7", "=", "+" (AC-29a).
 */
data class LuckyPatternUi(val id: String, val name: String, val shape: Set<Int>, val isBuiltIn: Boolean)
