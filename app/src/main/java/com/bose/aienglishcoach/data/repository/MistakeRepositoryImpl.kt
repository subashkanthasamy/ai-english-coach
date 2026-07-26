package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.MistakeCategoryAggregate
import com.bose.aienglishcoach.data.local.dao.MistakeDao
import com.bose.aienglishcoach.data.local.entity.MistakeEntity
import com.bose.aienglishcoach.domain.model.Mistake
import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.Severity
import com.bose.aienglishcoach.domain.model.TrackedMistake
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MistakeRepositoryImpl @Inject constructor(
    private val dao: MistakeDao,
    private val clock: Clock
) : MistakeRepository {

    override suspend fun record(
        sessionId: Long,
        messageId: Long,
        mistakes: List<Mistake>,
        explanation: String
    ): Int {
        val now = clock.millis()
        var newCount = 0
        mistakes.forEach { mistake ->
            val key = normalizedKey(mistake)
            // Prefer the per-mistake note; the sentence-level explanation is only a fallback
            // for older rows and models that omit it.
            val text = mistake.explanation.ifBlank { explanation }
            if (dao.findByKey(key) == null) {
                dao.insert(
                    MistakeEntity(
                        normalizedKey = key,
                        sessionId = sessionId,
                        messageId = messageId,
                        category = mistake.category.name,
                        originalText = mistake.original,
                        correctedText = mistake.correction,
                        explanation = text,
                        severity = mistake.severity.name,
                        occurrenceCount = 1,
                        createdAt = now,
                        lastOccurredAt = now
                    )
                )
                newCount++
            } else {
                dao.bumpOccurrence(
                    key = key,
                    occurredAt = now,
                    correctedText = mistake.correction,
                    explanation = text
                )
            }
        }
        return newCount
    }

    override fun observeAll(): Flow<List<TrackedMistake>> =
        dao.observeAll().map { rows -> rows.map { it.toDomain() } }

    override fun observeByCategory(category: MistakeCategory): Flow<List<TrackedMistake>> =
        dao.observeByCategory(category.name).map { rows -> rows.map { it.toDomain() } }

    override fun observeAggregates(since: Long): Flow<List<MistakeAggregate>> =
        dao.observeAggregates(since).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getAggregates(since: Long): List<MistakeAggregate> =
        dao.getAggregates(since).map { it.toDomain() }

    override suspend fun getForSession(sessionId: Long): List<TrackedMistake> =
        dao.getForSession(sessionId).map { it.toDomain() }

    override fun observeMasteredCount(): Flow<Int> = dao.observeMasteredCount()

    override suspend fun refreshMastery() {
        val cutoff = clock.instant()
            .minus(MASTERY_WINDOW_DAYS.toLong(), ChronoUnit.DAYS)
            .toEpochMilli()
        dao.markStaleAsMastered(cutoff, MASTERY_MIN_OCCURRENCES)
    }

    override suspend fun setMastered(id: Long, mastered: Boolean) = dao.setMastered(id, mastered)

    override suspend fun clearAll() = dao.clear()

    /**
     * Case- and punctuation-insensitive identity for a mistake. "Have fixed" and "have fixed"
     * are the same slip, and counting them separately would defeat the whole frequency table.
     */
    private fun normalizedKey(mistake: Mistake): String {
        val normalized = mistake.original
            .lowercase()
            .replace(PUNCTUATION, "")
            .replace(WHITESPACE, " ")
            .trim()
        return "${mistake.category.name}|$normalized"
    }

    private fun MistakeEntity.toDomain() = TrackedMistake(
        id = id,
        category = MistakeCategory.fromWireValue(category),
        original = originalText,
        corrected = correctedText,
        explanation = explanation,
        severity = Severity.fromWireValue(severity),
        occurrenceCount = occurrenceCount,
        lastOccurredAt = lastOccurredAt,
        isMastered = isMastered
    )

    private fun MistakeCategoryAggregate.toDomain() = MistakeAggregate(
        category = MistakeCategory.fromWireValue(category),
        totalOccurrences = total,
        recentOccurrences = recent,
        distinctMistakes = distinctMistakes,
        unmasteredCount = unmasteredCount
    )

    companion object {
        /** No recurrence inside this window counts as mastered. */
        const val MASTERY_WINDOW_DAYS = 14

        /** Seen fewer times than this and it was luck, not mastery. */
        const val MASTERY_MIN_OCCURRENCES = 2

        private val PUNCTUATION = Regex("""[.,!?;:"']""")
        private val WHITESPACE = Regex("""\s+""")
    }
}
