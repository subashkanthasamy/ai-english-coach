package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.CategoryCount
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.SessionOutcome
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import java.time.Clock
import javax.inject.Inject
import kotlin.math.max
import kotlin.math.min

class StartSessionUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val progressRepository: ProgressRepository
) {
    /**
     * Seeds the session with the mode's opening question so the first screen is never empty
     * and the first model call is spent on a correction rather than a greeting.
     */
    suspend operator fun invoke(mode: PracticeMode, targetCategory: MistakeCategory? = null): Long {
        val sessionId = conversationRepository.startSession(mode, targetCategory)
        progressRepository.recordSessionStarted()
        conversationRepository.appendCoachTurn(sessionId, mode.openingQuestion)
        return sessionId
    }
}

class EndSessionUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val progressRepository: ProgressRepository,
    private val mistakeRepository: MistakeRepository,
    private val clock: Clock
) {
    suspend operator fun invoke(sessionId: Long): SessionOutcome? {
        val session = conversationRepository.getSession(sessionId) ?: return null
        val messages = conversationRepository.getMessages(sessionId)

        val durationSeconds = if (session.isFinished) {
            session.durationSeconds
        } else {
            // Clamped: a session left open in the background must not credit hours of
            // "practice" the user never did.
            val elapsed = ((clock.millis() - session.startedAt) / 1000L).toInt()
            min(max(elapsed, 0), MAX_CREDITED_SECONDS).also { credited ->
                conversationRepository.endSession(sessionId, credited)
                progressRepository.addPracticeSeconds(credited)
                mistakeRepository.refreshMastery()
            }
        }

        val userMessages = messages.filter { it.speaker == Speaker.USER }
        val categoryCounts = userMessages
            .flatMap { it.mistakeCategories }
            .groupingBy { it }
            .eachCount()
            .map { (category, count) -> CategoryCount(category, count) }
            .sortedByDescending { it.count }

        return SessionOutcome(
            session = session.copy(endedAt = session.endedAt ?: clock.millis(), durationSeconds = durationSeconds),
            minutes = durationSeconds / 60,
            sentenceCount = userMessages.size,
            cleanSentenceCount = userMessages.count { it.correction?.hasMistake == false },
            mistakesByCategory = categoryCounts,
            standupSummary = session.standupSummary
        )
    }

    companion object {
        /** 90 minutes; anything longer is a forgotten screen, not a practice session. */
        const val MAX_CREDITED_SECONDS = 90 * 60
    }
}
