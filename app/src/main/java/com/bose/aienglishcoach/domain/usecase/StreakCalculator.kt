package com.bose.aienglishcoach.domain.usecase

import java.time.LocalDate

object StreakCalculator {

    /**
     * Consecutive days of practice ending today.
     *
     * A day the user has not yet used does not break the streak: the walk starts at
     * yesterday when today is still empty, otherwise every streak would read zero each
     * morning until the first session.
     */
    fun compute(practisedDates: Collection<LocalDate>, today: LocalDate): Int {
        if (practisedDates.isEmpty()) return 0
        val practised = practisedDates.toHashSet()

        var cursor = if (today in practised) today else today.minusDays(1)
        if (cursor !in practised) return 0

        var streak = 0
        while (cursor in practised) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
