package com.beam.bingle.feature.patterns.domain

import com.beam.bingle.core.common.AppResult
import com.beam.bingle.core.model.PatternId
import com.beam.bingle.core.model.PatternName
import com.beam.bingle.core.model.WinPattern
import kotlinx.coroutines.flow.Flow
import kotlin.time.Instant

/** Custom Patterns (spec 005). Built-ins are code: see `BuiltInPattern`. */
internal interface PatternRepository {
    /** Live custom Patterns, by name in the device locale (AC-3). Collectors must catch failures. */
    fun observeCustom(): Flow<List<WinPattern>>

    suspend fun customPatterns(): AppResult<List<WinPattern>>

    /** A live custom Pattern, or null (unknown, deleted, or a built-in). */
    suspend fun getCustom(id: PatternId): AppResult<WinPattern?>

    suspend fun save(id: PatternId, name: String, shape: Set<Int>, createdAt: Instant): PatternSaveOutcome

    /** Unfinished Games where it is active (AC-24). */
    suspend fun activeGameCount(id: PatternId): AppResult<Int>

    /** Soft delete; false when no live Pattern has [id]. */
    suspend fun delete(id: PatternId, at: Instant): AppResult<Boolean>
}

internal enum class PatternSaveOutcome {
    SAVED,

    /** Another live Pattern took the name meanwhile (AC-14). */
    NAME_TAKEN,

    /** The Pattern was deleted meanwhile: nothing was saved. */
    DELETED,
    FAILED,
}

/** A custom Pattern's name as typed. */
internal val WinPattern.customName: String get() = (name as? PatternName.Custom)?.text.orEmpty()
