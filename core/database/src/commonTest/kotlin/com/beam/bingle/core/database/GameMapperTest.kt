package com.beam.bingle.core.database

import com.beam.bingle.core.model.Game
import com.beam.bingle.core.model.GameId
import kotlinx.datetime.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class GameMapperTest {
    private val active = Game(GameId("g1"), "Friday at St. Mary's", LocalDate(2026, 12, 12), Instant.fromEpochMilliseconds(100))

    @Test
    fun `an active game round trips with no finish time`() {
        val entity = active.toEntity()

        assertEquals(GameEntity("g1", "Friday at St. Mary's", "2026-12-12", 100, finishedAtEpochMs = null), entity)
        assertEquals(active, entity.toGame())
    }

    @Test
    fun `a finished game round trips with its finish time`() {
        val finished = active.copy(finishedAt = Instant.fromEpochMilliseconds(900))

        assertEquals(900, finished.toEntity().finishedAtEpochMs)
        assertEquals(finished, finished.toEntity().toGame())
    }
}
