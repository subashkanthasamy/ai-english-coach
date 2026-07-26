package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.ConversationDao
import com.bose.aienglishcoach.data.local.entity.ConversationSessionEntity
import com.bose.aienglishcoach.data.local.entity.MessageEntity
import com.bose.aienglishcoach.domain.model.CoachCorrection
import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.domain.model.ConversationSession
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConversationRepositoryImpl @Inject constructor(
    private val dao: ConversationDao,
    private val clock: Clock
) : ConversationRepository {

    override suspend fun startSession(mode: PracticeMode, targetCategory: MistakeCategory?): Long =
        dao.insertSession(
            ConversationSessionEntity(
                mode = mode.name,
                targetCategory = targetCategory?.name,
                startedAt = clock.millis()
            )
        )

    override suspend fun getSession(sessionId: Long): ConversationSession? =
        dao.getSession(sessionId)?.toDomain()

    override fun observeSession(sessionId: Long): Flow<ConversationSession?> =
        dao.observeSession(sessionId).map { it?.toDomain() }

    override fun observeSessions(): Flow<List<ConversationSession>> =
        dao.observeSessions().map { sessions -> sessions.map { it.toDomain() } }

    override fun observeMessages(sessionId: Long): Flow<List<ConversationMessage>> =
        dao.observeMessages(sessionId).map { messages -> messages.map { it.toDomain() } }

    override suspend fun getMessages(sessionId: Long): List<ConversationMessage> =
        dao.getMessages(sessionId).map { it.toDomain() }

    override fun observeRecentUserMessages(since: Long): Flow<List<ConversationMessage>> =
        dao.observeUserMessagesSince(since).map { messages -> messages.map { it.toDomain() } }

    override suspend fun appendCoachTurn(sessionId: Long, text: String): Long {
        val id = dao.insertMessage(
            MessageEntity(
                sessionId = sessionId,
                speaker = Speaker.COACH.name,
                text = text,
                createdAt = clock.millis()
            )
        )
        dao.addCounts(sessionId, turns = 1, mistakes = 0)
        return id
    }

    override suspend fun appendUserTurn(
        sessionId: Long,
        text: String,
        response: CoachResponse?,
        retryOfMessageId: Long?
    ): Long {
        val id = dao.insertMessage(
            MessageEntity(
                sessionId = sessionId,
                speaker = Speaker.USER.name,
                text = text,
                hasMistake = response?.hasMistake ?: false,
                corrected = response?.corrected,
                natural = response?.natural,
                explanation = response?.explanation,
                explanationTamil = response?.explanationTamil,
                mistakeCategories = response?.mistakes
                    ?.takeIf { it.isNotEmpty() }
                    ?.joinToString(",") { it.category.name },
                retryOfMessageId = retryOfMessageId,
                createdAt = clock.millis()
            )
        )
        dao.addCounts(
            sessionId = sessionId,
            turns = 1,
            mistakes = response?.mistakes?.size ?: 0
        )
        return id
    }

    override suspend fun recentTurns(sessionId: Long, limit: Int): List<ConversationTurn> =
        dao.getRecentMessages(sessionId, limit)
            .reversed()
            .map { message ->
                ConversationTurn(
                    speaker = message.speakerEnum(),
                    // Sending the corrected sentence back as history, not the raw one, stops
                    // the model treating the user's own error as established usage.
                    text = if (message.speakerEnum() == Speaker.USER) {
                        message.corrected ?: message.text
                    } else {
                        message.text
                    }
                )
            }

    override suspend fun turnCount(sessionId: Long): Int = dao.countMessages(sessionId)

    override suspend fun storeSummary(sessionId: Long, summary: String, summarizedTurnCount: Int) =
        dao.updateSummary(sessionId, summary, summarizedTurnCount)

    override suspend fun storeStandupSummary(sessionId: Long, summary: String) =
        dao.updateStandupSummary(sessionId, summary)

    override suspend fun endSession(sessionId: Long, durationSeconds: Int) =
        dao.finishSession(sessionId, clock.millis(), durationSeconds)

    override suspend fun clearAll() = dao.clearSessions()

    private fun MessageEntity.speakerEnum(): Speaker =
        Speaker.entries.firstOrNull { it.name == speaker } ?: Speaker.USER

    private fun MessageEntity.toDomain() = ConversationMessage(
        id = id,
        speaker = speakerEnum(),
        text = text,
        correction = corrected?.let {
            CoachCorrection(
                hasMistake = hasMistake,
                corrected = it,
                natural = natural ?: it,
                explanation = explanation.orEmpty(),
                explanationTamil = explanationTamil
            )
        },
        mistakeCategories = mistakeCategories
            ?.split(",")
            ?.filter { it.isNotBlank() }
            ?.map { MistakeCategory.fromWireValue(it) }
            .orEmpty(),
        retryOfMessageId = retryOfMessageId,
        createdAt = createdAt
    )

    private fun ConversationSessionEntity.toDomain() = ConversationSession(
        id = id,
        mode = PracticeMode.fromId(mode),
        targetCategory = targetCategory?.let { MistakeCategory.fromWireValue(it) },
        startedAt = startedAt,
        endedAt = endedAt,
        durationSeconds = durationSeconds,
        summary = summary,
        summarizedTurnCount = summarizedTurnCount,
        turnCount = turnCount,
        mistakeCount = mistakeCount,
        standupSummary = standupSummary
    )
}
