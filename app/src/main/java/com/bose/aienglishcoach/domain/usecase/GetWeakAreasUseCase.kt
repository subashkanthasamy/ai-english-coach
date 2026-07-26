package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.WeakArea
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.temporal.ChronoUnit
import javax.inject.Inject

class GetWeakAreasUseCase @Inject constructor(
    private val mistakeRepository: MistakeRepository,
    private val clock: Clock
) {
    fun observe(): Flow<List<WeakArea>> =
        mistakeRepository.observeAggregates(recentCutoff()).map(WeaknessRanking::rank)

    suspend operator fun invoke(): List<WeakArea> =
        WeaknessRanking.rank(mistakeRepository.getAggregates(recentCutoff()))

    private fun recentCutoff(): Long =
        clock.instant().minus(RECENT_WINDOW_DAYS.toLong(), ChronoUnit.DAYS).toEpochMilli()

    companion object {
        /** "Recently" for weakness ranking. */
        const val RECENT_WINDOW_DAYS = 7
    }
}
