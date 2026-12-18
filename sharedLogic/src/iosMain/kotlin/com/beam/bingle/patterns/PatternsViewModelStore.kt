package com.beam.bingle.patterns

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.CreationExtras
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternKind
import com.beam.bingle.feature.patterns.presentation.BuiltInPatternNames
import com.beam.bingle.feature.patterns.presentation.PatternEditorViewModel
import com.beam.bingle.feature.patterns.presentation.PatternLibraryViewModel
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.parameter.parametersOf
import kotlin.reflect.KClass

/**
 * Gives a SwiftUI screen model its shared patterns ViewModel and clears it when the screen goes away.
 * Each Swift model owns one store and calls [clear] from `deinit`, which cancels `viewModelScope`.
 */
class PatternsViewModelStore : KoinComponent {
    private val store = ViewModelStore()

    fun library(): PatternLibraryViewModel = provide("library", PatternLibraryViewModel::class) { get() }

    /**
     * @param patternId the custom Pattern to edit, or null for a new one.
     * @param builtInNames the built-ins' names as the app shows them (spec 005 AC-14).
     */
    fun editor(patternId: String?, builtInNames: List<String>): PatternEditorViewModel =
        provide("editor:${patternId.orEmpty()}", PatternEditorViewModel::class) {
            val names = BuiltInPatternNames(builtInNames)
            if (patternId == null) get { parametersOf(names) } else get { parametersOf(names, PatternId(patternId)) }
        }

    /** A new lucky Pattern (spec 014 AC-30a). Not named `new…`: Objective-C would see a `new` method, and Swift would get `doNew…`. To edit one, use [editor]: an edited Pattern keeps its kind. */
    fun luckyPatternEditor(builtInNames: List<String>): PatternEditorViewModel =
        provide("luckyEditor", PatternEditorViewModel::class) {
            get { parametersOf(BuiltInPatternNames(builtInNames), PatternKind.LUCKY) }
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
