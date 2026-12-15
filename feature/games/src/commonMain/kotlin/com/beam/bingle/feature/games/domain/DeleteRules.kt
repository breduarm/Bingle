package com.beam.bingle.feature.games.domain

/** When deleting a Game asks first (spec 009). The swipe's "Delete" button never asks (AC-5b), so it doesn't use this. */
internal object DeleteRules {
    /**
     * "Delete game" from the Game's own screen asks to confirm when there's something to lose: any Card, Draft or Call,
     * or a finished Game (AC-5). An empty active Game is deleted at once (AC-5a).
     */
    fun needsConfirm(isFinished: Boolean, contents: GameContents): Boolean =
        isFinished || contents.cardCount > 0 || contents.callCount > 0
}
