package com.beam.bingle.ui.designsystem

import androidx.compose.ui.unit.dp

/** Size tokens. Screens use these instead of raw dp values. */
object BingleSizes {
    /** The smallest touch target on any control (compose standards). */
    val minTouchTarget = 48.dp

    /** Card editor keys: a little taller than the minimum, for fast entry at the table. */
    val keypadKey = 52.dp

    val cellBorder = 1.dp
    val cellBorderEmphasized = 3.dp
    val cellGap = 4.dp

    /** The corner of a Card's Cell, as `MaterialTheme.shapes.small`; the win glow follows it (spec 013). */
    val cellCornerRadius = 8.dp
    val compactCellGap = 2.dp

    /** An import's compact Card preview and its source region, side by side on a 360dp phone (spec 006 AC-25a). */
    val importPreview = 150.dp

    /** The source region above the grid in the editor's review mode: room is kept for the Card. */
    val importRegionMaxHeight = 240.dp

    /** The numbers in a compact Card's Cells, which do not scale with the font (spec 010 AC-14). */
    val compactCellText = 11.dp
    val keypadElevation = 3.dp
    val keyHorizontalPadding = 4.dp
    val tagVerticalPadding = 2.dp

    /** A full-width primary action, such as Play, Start playing and Keep playing. */
    val primaryButton = 52.dp

    /** A pattern preview cell in the Pattern picker. */
    val previewCell = 10.dp

    /**
     * A Card in Play's Cards row (spec 010 AC-14): the same on every device, so 4 fit across a 440-wide
     * phone with the row's padding and gaps; a narrower phone shows fewer, at least one.
     */
    val playCardWidth = 96.dp

    /** The "Delete" a swipe reveals on a list row: room for the icon and the word, well over [minTouchTarget]. */
    val swipeActionWidth = 96.dp
}
