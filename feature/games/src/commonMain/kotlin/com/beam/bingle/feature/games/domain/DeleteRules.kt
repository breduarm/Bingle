package com.beam.bingle.feature.games.domain

/** When deleting asks first, and when "Delete all games" is offered (spec 009). The swipe's "Delete" button never asks (AC-5b). */
internal object DeleteRules {
    /**
     * "Delete game" from the Game's own screen asks to confirm when there's something to lose: any Card, Draft or Call,
     * or a finished Game (AC-5). An empty active Game is deleted at once (AC-5a).
     */
    fun needsConfirm(isFinished: Boolean, contents: GameContents): Boolean =
        isFinished || contents.cardCount > 0 || contents.callCount > 0

    /** "Delete all games" from two Games in total, active and finished; one Game is deleted with "Delete game" (AC-11). */
    fun showsDeleteAll(counts: GameCounts): Boolean = counts.active + counts.finished >= 2
}
