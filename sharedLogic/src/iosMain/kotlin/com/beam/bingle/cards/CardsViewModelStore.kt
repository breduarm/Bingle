package com.beam.bingle.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf
import kotlin.reflect.KClass

/**
 * Gives a SwiftUI screen model its shared cards ViewModel and clears it when the screen goes away.
 * Each Swift model owns one store and calls [clear] from `deinit`, which cancels `viewModelScope`.
 */
class CardsViewModelStore : KoinComponent {
    private val store = ViewModelStore()

    fun cardList(gameId: String): CardListViewModel =
        provide("cardList:$gameId", CardListViewModel::class) { get { parametersOf(GameId(gameId)) } }

    /** [cardId] is null for a new, blank Card. */
    fun cardEditor(gameId: String, cardId: String?): CardEditorViewModel =
        provide("cardEditor:$gameId:${cardId.orEmpty()}", CardEditorViewModel::class) {
            val params = if (cardId == null) parametersOf(GameId(gameId)) else parametersOf(GameId(gameId), CardId(cardId))
            get { params }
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
