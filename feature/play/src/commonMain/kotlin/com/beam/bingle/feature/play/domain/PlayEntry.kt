package com.beam.bingle.feature.play.domain

/** What Game detail needs for its Play entry point (spec 003 AC-1 to AC-3; hidden once finished, spec 004 AC-7). */
internal data class PlayEntry(val completeCards: Int, val callCount: Int, val isFinished: Boolean = false)
