package com.beam.bingle.play

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.play.presentation.GamePatternsViewModel
import com.beam.bingle.feature.play.presentation.PlayEntryViewModel
import com.beam.bingle.feature.play.presentation.PlayViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf
import kotlin.reflect.KClass

/**
 * Gives a SwiftUI screen model its shared play ViewModel and clears it when the screen goes away.
 * Each Swift model owns one store and calls [clear] from `deinit`, which cancels `viewModelScope`.
 */
class PlayViewModelStore : KoinComponent {
    private val store = ViewModelStore()

    fun playEntry(gameId: String): PlayEntryViewModel =
        provide("playEntry:$gameId", PlayEntryViewModel::class) { get { parametersOf(GameId(gameId)) } }

    fun play(gameId: String): PlayViewModel =
        provide("play:$gameId", PlayViewModel::class) { get { parametersOf(GameId(gameId)) } }

    /** Spec 012: setup step 3 when [openPickerAtStart], Game detail's Patterns section otherwise. */
    fun gamePatterns(gameId: String, openPickerAtStart: Boolean): GamePatternsViewModel =
        provide("gamePatterns:$gameId:$openPickerAtStart", GamePatternsViewModel::class) {
            get { parametersOf(GameId(gameId), openPickerAtStart) }
        }

    fun clear() {
        store.clear()
    }

    private fun <T : ViewModel> provide(key: String, type: KClass<T>, create: () -> T): T {
        val factory = object : ViewModelProvider.Factory {
            override fun <VM : ViewModel> create(modelClass: KClass<VM>, extras: CreationExtras): VM {
                @Suppress("UNCHECKED_CAST")
                return create() as VM
            }
        }
        return ViewModelProvider.create(store, factory)[key, type]
    }
}
