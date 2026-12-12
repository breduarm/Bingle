package com.beam.bingle.ui.designsystem

import androidx.compose.ui.unit.dp

/** Spacing tokens. Screens use these instead of raw dp values. */
object BingleSpacing {
    val small = 8.dp
    val medium = 16.dp
    val large = 24.dp
    val extraLarge = 32.dp

    /** Room below a list so the floating action button never covers the last row. */
    val fabClearance = 88.dp
}
