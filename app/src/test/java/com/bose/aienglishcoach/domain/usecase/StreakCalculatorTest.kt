package com.bose.aienglishcoach.domain.usecase

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    private val today = LocalDate.of(2026, 7, 26)

    private fun daysAgo(vararg offsets: Int) = offsets.map { today.minusDays(it.toLong()) }

    @Test
    fun `no practice at all is a zero streak`() {
        assertEquals(0, StreakCalculator.compute(emptyList(), today))
    }

    @Test
    fun `practising today alone is a one day streak`() {
        assertEquals(1, StreakCalculator.compute(daysAgo(0), today))
    }

    @Test
    fun `counts consecutive days back from today`() {
        assertEquals(7, StreakCalculator.compute(daysAgo(0, 1, 2, 3, 4, 5, 6), today))
    }

    @Test
    fun `an untouched today does not break yesterdays streak`() {
        // The user has not practised yet this morning; the streak must still show.
        assertEquals(3, StreakCalculator.compute(daysAgo(1, 2, 3), today))
    }

    @Test
    fun `a missed day ends the streak`() {
        assertEquals(2, StreakCalculator.compute(daysAgo(0, 1, 3, 4, 5), today))
    }

    @Test
    fun `a gap of two days means no current streak`() {
        assertEquals(0, StreakCalculator.compute(daysAgo(2, 3, 4), today))
    }

    @Test
    fun `duplicate dates do not inflate the streak`() {
        assertEquals(2, StreakCalculator.compute(daysAgo(0, 0, 1, 1), today))
    }

    @Test
    fun `future dates are ignored`() {
        assertEquals(1, StreakCalculator.compute(daysAgo(0, -1, -2), today))
    }
}
