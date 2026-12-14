package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.Win

/** What entering one number does (spec 003 AC-13 to AC-17, AC-24). */
internal sealed interface CallOutcome {
    /** 0, or above 75: nothing is recorded (AC-13). */
    data object OutOfRange : CallOutcome

    /** Already a Call of this Game: nothing is recorded again (AC-14). */
    data class AlreadyCalled(val number: Int) : CallOutcome

    /** All 75 numbers are called (AC-15). */
    data object AllCalled : CallOutcome

    /**
     * Record [number] with [newWins] in one transaction.
     *
     * @property markedCards how many valid Cards hold [number]; 0 means "not on any card" (AC-17).
     */
    data class Recorded(val number: Int, val markedCards: Int, val newWins: List<Win>) : CallOutcome
}
