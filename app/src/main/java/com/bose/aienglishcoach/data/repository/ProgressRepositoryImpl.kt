package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.DailyProgressDao
import com.bose.aienglishcoach.data.local.entity.DailyProgressEntity
import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.usecase.StreakCalculator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProgressRepositoryImpl @Inject constructor(
    private val dao: DailyProgressDao,
    private val clock: Clock
) : ProgressRepository {

    override suspend fun recordSessionStarted() = mutateToday { it.copy(sessionCount = it.sessionCount + 1) }

    override suspend fun recordSentence(wordCount: Int, hadMistake: Boolean, mistakeCount: Int) =
        mutateToday {
            it.copy(
                sentenceCount = it.sentenceCount + 1,
                cleanSentenceCount = it.cleanSentenceCount + if (hadMistake) 0 else 1,
                mistakeCount = it.mistakeCount + mistakeCount,
                wordCount = it.wordCount + wordCount
            )
        }

    override suspend fun addPracticeSeconds(seconds: Int) {
        if (seconds <= 0) return
        mutateToday { it.copy(practiceSeconds = it.practiceSeconds + seconds) }
    }

    override fun observeToday(): Flow<DailyProgress> {
        val today = today()
        return dao.observe(today.toString()).map { it?.toDomain() ?: emptyProgress(today) }
    }

    override fun observeSince(date: LocalDate): Flow<List<DailyProgress>> =
        dao.observeSince(date.toString()).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getSince(date: LocalDate): List<DailyProgress> =
        dao.getSince(date.toString()).map { it.toDomain() }

    override fun observeStreak(): Flow<Int> = dao.observePractisedDates().map { dates ->
        StreakCalculator.compute(dates.mapNotNull { it.toLocalDateOrNull() }, today())
    }

    override suspend fun clearAll() = dao.clear()

    private suspend fun mutateToday(transform: (DailyProgressEntity) -> DailyProgressEntity) {
        val date = today().toString()
        val current = dao.get(date) ?: DailyProgressEntity(date = date)
        dao.upsert(transform(current))
    }

    private fun today(): LocalDate = LocalDate.now(clock)

    private fun String.toLocalDateOrNull(): LocalDate? = runCatching { LocalDate.parse(this) }.getOrNull()

    private fun emptyProgress(date: LocalDate) = DailyProgress(
        date = date,
        practiceSeconds = 0,
        sessionCount = 0,
        sentenceCount = 0,
        cleanSentenceCount = 0,
        mistakeCount = 0,
        wordCount = 0
    )

    private fun DailyProgressEntity.toDomain() = DailyProgress(
        date = LocalDate.parse(date),
        practiceSeconds = practiceSeconds,
        sessionCount = sessionCount,
        sentenceCount = sentenceCount,
        cleanSentenceCount = cleanSentenceCount,
        mistakeCount = mistakeCount,
        wordCount = wordCount
    )
}
