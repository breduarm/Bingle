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
    val keypadElevation = 3.dp
    val keyHorizontalPadding = 4.dp
    val tagVerticalPadding = 2.dp

    /** A full-width primary action, such as Play, Start playing and Keep playing. */
    val primaryButton = 52.dp

    /** A pattern preview cell in the Pattern picker. */
    val previewCell = 10.dp

    /** The latest Call on the Play screen: large enough to read at arm's length in a dim hall. */
    val latestCallMinHeight = 72.dp

    /** The "Delete" a swipe reveals on a list row: room for the icon and the word, well over [minTouchTarget]. */
    val swipeActionWidth = 96.dp
}
