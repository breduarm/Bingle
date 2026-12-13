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
}
