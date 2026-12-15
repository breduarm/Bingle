package com.beam.bingle.games

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.games.presentation.CreateGameViewModel
import com.beam.bingle.feature.games.presentation.DeleteAllGamesViewModel
import com.beam.bingle.feature.games.presentation.EditGameViewModel
import com.beam.bingle.feature.games.presentation.GameDetailViewModel
import com.beam.bingle.feature.games.presentation.HomeViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf
import kotlin.reflect.KClass

/**
 * Gives a SwiftUI screen model its shared ViewModel and clears it when the screen goes away.
 * Each Swift model owns one store and calls [clear] from `deinit`, which cancels `viewModelScope`.
 */
class GamesViewModelStore : KoinComponent {
    private val store = ViewModelStore()

    fun home(): HomeViewModel = provide("home", HomeViewModel::class) { get() }

    fun createGame(): CreateGameViewModel = provide("createGame", CreateGameViewModel::class) { get() }

    /** "Edit game" for an active or finished Game (spec 008). */
    fun editGame(gameId: String): EditGameViewModel =
        provide("editGame:$gameId", EditGameViewModel::class) { get { parametersOf(GameId(gameId)) } }

    fun gameDetail(gameId: String): GameDetailViewModel =
        provide("gameDetail:$gameId", GameDetailViewModel::class) { get { parametersOf(GameId(gameId)) } }

    /** Settings' "Delete all games" (spec 009 AC-11 to AC-17). */
    fun deleteAllGames(): DeleteAllGamesViewModel = provide("deleteAllGames", DeleteAllGamesViewModel::class) { get() }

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
