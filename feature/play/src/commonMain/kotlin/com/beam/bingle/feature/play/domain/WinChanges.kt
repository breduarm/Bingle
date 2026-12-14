package com.beam.bingle.feature.play.domain

import com.beam.bingle.core.model.Win

/** Wins to store and to delete after a Pattern or Card change. [add] is announced; [remove] is not. */
internal data class WinChanges(val add: List<Win>, val remove: List<Win>) {
    val isEmpty: Boolean get() = add.isEmpty() && remove.isEmpty()

    companion object {
        val NONE: WinChanges = WinChanges(emptyList(), emptyList())
    }
}
