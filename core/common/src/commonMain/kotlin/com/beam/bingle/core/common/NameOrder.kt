package com.beam.bingle.core.common

/**
 * Orders names the way the user reads a list: alphabetical in the device locale, ignoring case
 * (spec 005 AC-3). Android and iOS must agree; see `NameOrderTest`, which runs on both.
 */
public object NameOrder : Comparator<String> {
    override fun compare(a: String, b: String): Int = compareNames(a, b).coerceIn(-1, 1)
}

/** Negative, zero or positive, as in [Comparator.compare]. */
internal expect fun compareNames(a: String, b: String): Int
