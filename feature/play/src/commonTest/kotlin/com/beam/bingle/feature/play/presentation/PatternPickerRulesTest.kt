package com.beam.bingle.feature.play.presentation

import com.beam.bingle.core.model.BuiltInPattern
import com.beam.bingle.core.model.BuiltInPattern.FOUR_CORNERS
import com.beam.bingle.core.model.BuiltInPattern.SINGLE_LINE
import com.beam.bingle.core.model.BuiltInPattern.X
import com.beam.bingle.core.model.CardId
import com.beam.bingle.core.model.LuckyBuiltInPattern
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.Win
import com.beam.bingle.core.model.WinPattern
import com.beam.bingle.feature.play.presentation.PatternPickerRules.Toggle
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/** The picker's selection rules, shared by Play (spec 003, 005) and spec 012's step 3 and Game detail. */
class PatternPickerRulesTest {
    private val custom = WinPattern(PatternId("custom-1"), PatternName.Custom("Kite"), listOf(setOf(0, 6, 12)))
    private val known = BuiltInPattern.entries.map { it.pattern } + custom

    // Spec 003 Q2, spec 012 AC-10: nothing preselected the first time.
    @Test
    fun `opens with nothing selected when no pattern is active`() {
        assertEquals(emptySet(), PatternPickerRules.open(active = emptySet(), known = known))
    }

    // Spec 003 AC-6, spec 012 AC-20
    @Test
    fun `opens with the active patterns selected`() {
        assertEquals(setOf(X.id, custom.id), PatternPickerRules.open(active = setOf(X.id, custom.id), known = known))
    }

    // Edge case: a deleted custom Pattern
    @Test
    fun `open drops ids the catalog no longer has`() {
        assertEquals(setOf(X.id), PatternPickerRules.open(active = setOf(X.id, PatternId("gone")), known = known))
    }

    @Test
    fun `toggle adds and removes a known pattern`() {
        assertEquals(Toggle.Changed(setOf(X.id, SINGLE_LINE.id)), PatternPickerRules.toggle(setOf(X.id), SINGLE_LINE.id, known))
        assertEquals(Toggle.Changed(emptySet()), PatternPickerRules.toggle(setOf(X.id), X.id, known))
    }

    @Test
    fun `toggle of an unknown pattern changes nothing`() {
        assertEquals(Toggle.Unchanged, PatternPickerRules.toggle(setOf(X.id), PatternId("gone"), known))
    }

    // Spec 013 AC-3: a picker that saves on each tap keeps at least one Pattern.
    @Test
    fun `unticking the only selected pattern needs one when keeping one`() {
        assertEquals(Toggle.NeedsOne, PatternPickerRules.toggle(setOf(X.id), X.id, known, keepOne = true))
    }

    // Spec 013 AC-2: other taps work as usual when keeping one.
    @Test
    fun `other toggles still change the selection when keeping one`() {
        assertEquals(Toggle.Changed(setOf(X.id)), PatternPickerRules.toggle(setOf(X.id, SINGLE_LINE.id), SINGLE_LINE.id, known, keepOne = true))
        assertEquals(Toggle.Changed(setOf(X.id)), PatternPickerRules.toggle(emptySet(), X.id, known, keepOne = true))
    }

    // Spec 005 AC-28: a new Pattern comes back selected, other selections kept.
    @Test
    fun `a created pattern is added to the selection once the catalog has it`() {
        assertEquals(setOf(X.id, custom.id), PatternPickerRules.withCreated(setOf(X.id), custom.id, known))
        assertNull(PatternPickerRules.withCreated(setOf(X.id), PatternId("not-yet"), known))
    }

    // Spec 003 AC-5, AC-6; spec 005 AC-27; spec 012 AC-10, AC-11
    @Test
    fun `ui lists every pattern in catalog order with selection and won marks`() {
        val wins = listOf(Win(CardId("a"), FOUR_CORNERS.id, callNumber = 7))

        val ui = PatternPickerRules.toUi(selection = setOf(FOUR_CORNERS.id), known = known, wins = wins, isSaving = false)

        assertEquals(known.map { it.id.value }, ui.options.map { it.id })
        assertEquals(listOf(FOUR_CORNERS.id.value), ui.options.filter { it.isSelected }.map { it.id })
        assertEquals(listOf(FOUR_CORNERS.id.value), ui.options.filter { it.isWon }.map { it.id })
        assertEquals(custom.preview.sorted(), ui.options.last().preview)
        assertTrue(ui.canConfirm)
        assertTrue(ui.canCreate)
    }

    @Test
    fun `ui cannot confirm with nothing selected or while saving`() {
        assertFalse(PatternPickerRules.toUi(emptySet(), known, emptyList(), isSaving = false).canConfirm)

        val saving = PatternPickerRules.toUi(setOf(X.id), known, emptyList(), isSaving = true)
        assertFalse(saving.canConfirm)
        assertFalse(saving.canCreate)
    }

    // Spec 013 AC-1, AC-3: the sheet from Play or Game detail has no confirm, and shows the hint when asked.
    @Test
    fun `ui carries saves on tap and the needs one hint`() {
        val ui = PatternPickerRules.toUi(setOf(X.id), known, emptyList(), isSaving = false, savesOnTap = true, needsOneHint = true)
        assertTrue(ui.savesOnTap)
        assertTrue(ui.needsOneHint)

        val step3 = PatternPickerRules.toUi(setOf(X.id), known, emptyList(), isSaving = false)
        assertFalse(step3.savesOnTap)
        assertFalse(step3.needsOneHint)
    }

    // Spec 014: the Game's lucky Patterns.

    private val plus = LuckyBuiltInPattern.PLUS.pattern
    private val withLucky = known + plus

    // AC-16
    @Test
    fun `the first time the game's lucky patterns are selected and the regular ones are not`() {
        assertEquals(setOf(plus.id), PatternPickerRules.open(active = emptySet(), known = withLucky, firstTime = true))
    }

    // Spec 003 Q2: after setup, no active Pattern (e.g. its last one was deleted) opens empty.
    @Test
    fun `after setup nothing is preselected even with lucky patterns`() {
        assertEquals(emptySet(), PatternPickerRules.open(active = emptySet(), known = withLucky))
    }

    // AC-17: once the selection is saved, an unticked lucky Pattern stays unticked.
    @Test
    fun `after the first time the active patterns are selected as they are`() {
        assertEquals(setOf(X.id), PatternPickerRules.open(active = setOf(X.id), known = withLucky))
    }

    // AC-15, AC-19
    @Test
    fun `lucky patterns form their own section after the regular ones`() {
        val ui = PatternPickerRules.toUi(setOf(plus.id), withLucky, wins = listOf(Win(CardId("c"), plus.id, 7)), isSaving = false)

        assertEquals(known.map { it.id.value }, ui.options.map { it.id })
        assertTrue(ui.options.none { it.isLucky })
        assertEquals(listOf(plus.id.value), ui.luckyOptions.map { it.id })
        assertTrue(ui.luckyOptions.single().isLucky)
        assertTrue(ui.luckyOptions.single().isSelected)
        assertTrue(ui.luckyOptions.single().isWon)
    }

    // AC-17: a lucky Pattern can be the only one kept.
    @Test
    fun `a lucky pattern alone is enough to confirm`() {
        assertTrue(PatternPickerRules.toUi(setOf(plus.id), withLucky, wins = emptyList(), isSaving = false).canConfirm)
        assertEquals(Toggle.NeedsOne, PatternPickerRules.toggle(setOf(plus.id), plus.id, withLucky, keepOne = true))
    }
}

