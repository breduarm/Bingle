package com.beam.bingle.feature.play.domain


/** What a tap on a board number does (spec 010 AC-4, AC-5). */
internal sealed interface TapOutcome {
    /** The number isn't called: entered as any Call is (spec 003 AC-12 to AC-17, AC-24). */
    data class Call(val outcome: CallOutcome) : TapOutcome

    /** The number is called: remove that Call, and store [changes] with the removal in one transaction (AC-5 to AC-7). */
    data class Removed(val number: Int, val changes: WinChanges) : TapOutcome
}

