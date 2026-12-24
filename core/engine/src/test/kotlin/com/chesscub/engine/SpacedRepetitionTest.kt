package com.chesscub.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class SpacedRepetitionTest {
    private val now = 1_700_000_000_000L

    @Test
    fun `failure is due soon and increments lapses`() {
        val result = SpacedRepetition.next(
            state = RepetitionState(intervalDays = 7, lapses = 1, successfulReviews = 2),
            succeeded = false,
            stars = 0,
            nowEpochMs = now,
        )

        assertEquals(0, result.intervalDays)
        assertEquals(2, result.lapses)
        assertEquals(now + 10L * 60L * 1000L, result.dueAtEpochMs)
    }

    @Test
    fun `success extends interval deterministically`() {
        val first = SpacedRepetition.next(RepetitionState(), true, 3, now)
        val second = SpacedRepetition.next(
            RepetitionState(intervalDays = first.intervalDays, lapses = 0, successfulReviews = 1),
            true,
            3,
            now,
        )

        assertEquals(1, first.intervalDays)
        assertEquals(now + 24L * 60L * 60L * 1000L, first.dueAtEpochMs)
        assertEquals(3, second.intervalDays)
    }

    @Test
    fun `one star success uses a short interval`() {
        val result = SpacedRepetition.next(RepetitionState(), true, 1, now)
        assertEquals(1, result.intervalDays)
        assertEquals(1, result.successfulReviews)
    }
}
