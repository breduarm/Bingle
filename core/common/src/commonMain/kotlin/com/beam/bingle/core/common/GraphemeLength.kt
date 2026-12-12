package com.beam.bingle.core.common

/**
 * The number of user-visible characters (extended grapheme clusters): an emoji, a flag, or a
 * letter with a combining accent each count as one. Android and iOS must agree; see
 * `GraphemeLengthTest`, which runs on both.
 */
public expect fun String.graphemeLength(): Int
