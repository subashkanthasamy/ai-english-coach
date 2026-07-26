package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.data.prompt.ContextWindowBuilder
import com.bose.aienglishcoach.di.ApplicationScope
import com.bose.aienglishcoach.domain.model.CoachError
import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.UsageRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * One user sentence, end to end: build the trimmed context, ask the coach, then persist the
 * turn, its mistakes, any new vocabulary, the token cost and today's progress.
 *
 * Nothing is written until the call succeeds — a failed turn leaves no orphan row and the
 * user simply retries the same sentence.
 */
class SendMessageUseCase @Inject constructor(
    private val service: EnglishCoachService,
    private val conversationRepository: ConversationRepository,
    private val mistakeRepository: MistakeRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val usageRepository: UsageRepository,
    private val progressRepository: ProgressRepository,
    private val profileRepository: ProfileRepository,
    private val getWeakAreas: GetWeakAreasUseCase,
    private val contextWindowBuilder: ContextWindowBuilder,
    @ApplicationScope private val applicationScope: CoroutineScope
) {

    data class Params(
        val sessionId: Long,
        val message: String,
        val isRetry: Boolean = false,
        val retryOfMessageId: Long? = null,
        val standupStep: StandupStep? = null
    )

    suspend operator fun invoke(params: Params): CoachResult<CoachResponse> {
        val session = conversationRepository.getSession(params.sessionId)
            ?: return CoachResult.Failure(CoachError(CoachError.Kind.UNKNOWN, "session not found"))

        val context = ConversationContext(
            profile = profileRepository.getProfileOrDefault(),
            mode = session.mode,
            weakAreas = getWeakAreas(),
            conversationSummary = session.summary,
            recentTurns = conversationRepository.recentTurns(
                sessionId = params.sessionId,
                limit = ContextWindowBuilder.MAX_RECENT_TURNS
            ),
            targetCategory = session.targetCategory,
            standupStep = params.standupStep,
            isRetry = params.isRetry
        )

        return when (val result = service.sendMessage(params.message, context)) {
            is CoachResult.Failure -> result
            is CoachResult.Success -> {
                val response = result.data.response

                val messageId = conversationRepository.appendUserTurn(
                    sessionId = params.sessionId,
                    text = params.message,
                    response = response,
                    retryOfMessageId = params.retryOfMessageId
                )

                mistakeRepository.record(
                    sessionId = params.sessionId,
                    messageId = messageId,
                    mistakes = response.mistakes,
                    explanation = response.explanation
                )
                vocabularyRepository.record(response.newVocabulary)
                result.data.usage?.let { usageRepository.record(params.sessionId, it) }

                progressRepository.recordSentence(
                    wordCount = params.message.trim().split(WHITESPACE).count { it.isNotBlank() },
                    hadMistake = response.hasMistake,
                    mistakeCount = response.mistakes.size
                )

                if (response.nextQuestion.isNotBlank()) {
                    conversationRepository.appendCoachTurn(params.sessionId, response.nextQuestion)
                }

                compactHistoryIfNeeded(params.sessionId)

                CoachResult.Success(response)
            }
        }
    }

    /**
     * Plan section 13: once enough turns pile up, fold the older ones into a stored summary
     * and stop sending them. Runs on the application scope because the reply has already
     * been handed to the UI — the user should never wait on housekeeping.
     */
    private fun compactHistoryIfNeeded(sessionId: Long) {
        applicationScope.launch {
            val session = conversationRepository.getSession(sessionId) ?: return@launch
            val totalTurns = conversationRepository.turnCount(sessionId)
            if (!contextWindowBuilder.shouldSummarize(totalTurns, session.summarizedTurnCount)) {
                return@launch
            }

            val upTo = contextWindowBuilder.turnsToSummarize(totalTurns)
            if (upTo <= session.summarizedTurnCount) return@launch

            val messages = conversationRepository.getMessages(sessionId)
            if (upTo > messages.size) return@launch

            val turns = messages
                .subList(session.summarizedTurnCount, upTo)
                .map { ConversationTurn(it.speaker, it.correction?.corrected ?: it.text) }
            if (turns.isEmpty()) return@launch

            val summary = service.summarize(turns, session.summary)
            if (summary is CoachResult.Success) {
                conversationRepository.storeSummary(sessionId, summary.data, upTo)
            }
        }
    }

    private companion object {
        val WHITESPACE = Regex("""\s+""")
    }
}
