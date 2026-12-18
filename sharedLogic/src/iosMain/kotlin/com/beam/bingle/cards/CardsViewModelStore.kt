package com.beam.bingle.cards

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.CardKind
import com.beam.bingle.core.model.GameId
import com.beam.bingle.feature.cards.presentation.CardEditorViewModel
import com.beam.bingle.feature.cards.presentation.CardListViewModel
import com.beam.bingle.feature.cards.presentation.RegularPatternNames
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

    /** The Game's lucky Cards (spec 014 AC-3, AC-25). */
    fun luckyCardList(gameId: String): CardListViewModel =
        provide("luckyCardList:$gameId", CardListViewModel::class) { get { parametersOf(GameId(gameId), CardKind.LUCKY_NUMBERS) } }

    /**
     * A new lucky Card (spec 014 AC-6). Not named `new…`: Objective-C would see a `new` method, and Swift would get `doNew…`. To edit one, use [cardEditor]: an edited Card keeps its kind.
     *
     * @param regularPatternNames the regular built-ins' names as the app shows them, in `BuiltInPattern` order (AC-12).
     */
    fun luckyCardEditor(gameId: String, regularPatternNames: List<String>): CardEditorViewModel =
        provide("luckyCardEditor:$gameId", CardEditorViewModel::class) {
            get { parametersOf(GameId(gameId), CardKind.LUCKY_NUMBERS, RegularPatternNames(regularPatternNames)) }
        }

    /**
     * Like [cardEditor], with the regular built-ins' names as the app shows them, in `BuiltInPattern` order: needed by any
     * editor that may hold a lucky Card, so an edit into a regular shape takes its name (spec 014 AC-12, AC-13).
     */
    fun cardEditor(gameId: String, cardId: String, regularPatternNames: List<String>): CardEditorViewModel =
        provide("cardEditor:$gameId:$cardId", CardEditorViewModel::class) {
            get { parametersOf(GameId(gameId), CardId(cardId), RegularPatternNames(regularPatternNames)) }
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
