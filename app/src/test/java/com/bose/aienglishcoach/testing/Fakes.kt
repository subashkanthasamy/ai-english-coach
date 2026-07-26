package com.bose.aienglishcoach.testing

import com.bose.aienglishcoach.domain.model.CoachCorrection
import com.bose.aienglishcoach.domain.model.CoachError
import com.bose.aienglishcoach.domain.model.CoachReply
import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.domain.model.ConversationSession
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.model.Mistake
import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.TokenUsage
import com.bose.aienglishcoach.domain.model.TokenUsageTotals
import com.bose.aienglishcoach.domain.model.TrackedMistake
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.model.VocabularyItem
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.UsageRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import java.time.LocalDate

/** In-memory doubles for the orchestration tests. Deliberately simple, no mocking framework. */

fun coachResponse(
    original: String = "I go office.",
    corrected: String = "I go to the office.",
    mistakes: List<Mistake> = listOf(
        Mistake(MistakeCategory.PREPOSITION, "go office", "go to the office", com.bose.aienglishcoach.domain.model.Severity.MEDIUM)
    ),
    vocabulary: List<VocabularyItem> = emptyList(),
    nextQuestion: String = "What time do you start?"
) = CoachResponse(
    original = original,
    hasMistake = mistakes.isNotEmpty(),
    corrected = corrected,
    natural = corrected,
    explanation = "Use 'to the office'.",
    explanationTamil = null,
    mistakes = mistakes,
    newVocabulary = vocabulary,
    nextQuestion = nextQuestion
)

class FakeCoachService(
    var response: CoachResponse = coachResponse(),
    var usage: TokenUsage? = TokenUsage("test-model", 100, 50),
    var failWith: CoachError? = null,
    var summaryText: String = "Summary of earlier turns."
) : EnglishCoachService {

    var sentMessages = mutableListOf<String>()
    var receivedContexts = mutableListOf<ConversationContext>()
    var summarizeCallCount = 0
    var summarizedTurnBatches = mutableListOf<List<ConversationTurn>>()

    override val isLive: Boolean = false

    override suspend fun sendMessage(
        message: String,
        context: ConversationContext
    ): CoachResult<CoachReply> {
        sentMessages += message
        receivedContexts += context
        failWith?.let { return CoachResult.Failure(it) }
        return CoachResult.Success(CoachReply(response, usage))
    }

    override suspend fun summarize(
        turns: List<ConversationTurn>,
        previousSummary: String?
    ): CoachResult<String> {
        summarizeCallCount++
        summarizedTurnBatches += turns
        return CoachResult.Success(summaryText)
    }

    override suspend fun buildStandupSummary(answers: List<String>): CoachResult<String> =
        CoachResult.Success(answers.joinToString(" "))
}

class FakeConversationRepository : ConversationRepository {
    private var nextSessionId = 1L
    private var nextMessageId = 1L
    val sessions = linkedMapOf<Long, ConversationSession>()
    val messages = mutableListOf<ConversationMessage>()

    override suspend fun startSession(mode: PracticeMode, targetCategory: MistakeCategory?): Long {
        val id = nextSessionId++
        sessions[id] = ConversationSession(
            id = id,
            mode = mode,
            targetCategory = targetCategory,
            startedAt = 0L,
            endedAt = null,
            durationSeconds = 0,
            summary = null,
            summarizedTurnCount = 0,
            turnCount = 0,
            mistakeCount = 0,
            standupSummary = null
        )
        return id
    }

    override suspend fun getSession(sessionId: Long): ConversationSession? = sessions[sessionId]

    override fun observeSession(sessionId: Long): Flow<ConversationSession?> = flowOf(sessions[sessionId])

    override fun observeSessions(): Flow<List<ConversationSession>> = flowOf(sessions.values.toList())

    override fun observeMessages(sessionId: Long): Flow<List<ConversationMessage>> =
        flowOf(messages.filter { true })

    override suspend fun getMessages(sessionId: Long): List<ConversationMessage> = messages.toList()

    override fun observeRecentUserMessages(since: Long): Flow<List<ConversationMessage>> =
        flowOf(messages.filter { it.speaker == Speaker.USER })

    override suspend fun appendCoachTurn(sessionId: Long, text: String): Long {
        val id = nextMessageId++
        messages += ConversationMessage(id, Speaker.COACH, text, null, emptyList(), null, 0L)
        return id
    }

    override suspend fun appendUserTurn(
        sessionId: Long,
        text: String,
        response: CoachResponse?,
        retryOfMessageId: Long?
    ): Long {
        val id = nextMessageId++
        messages += ConversationMessage(
            id = id,
            speaker = Speaker.USER,
            text = text,
            correction = response?.let {
                CoachCorrection(it.hasMistake, it.corrected, it.natural, it.explanation, it.explanationTamil)
            },
            mistakeCategories = response?.mistakes?.map { it.category }.orEmpty(),
            retryOfMessageId = retryOfMessageId,
            createdAt = 0L
        )
        return id
    }

    override suspend fun recentTurns(sessionId: Long, limit: Int): List<ConversationTurn> =
        messages.takeLast(limit).map { ConversationTurn(it.speaker, it.correction?.corrected ?: it.text) }

    override suspend fun turnCount(sessionId: Long): Int = messages.size

    override suspend fun storeSummary(sessionId: Long, summary: String, summarizedTurnCount: Int) {
        sessions[sessionId] = sessions.getValue(sessionId)
            .copy(summary = summary, summarizedTurnCount = summarizedTurnCount)
    }

    override suspend fun storeStandupSummary(sessionId: Long, summary: String) {
        sessions[sessionId] = sessions.getValue(sessionId).copy(standupSummary = summary)
    }

    override suspend fun endSession(sessionId: Long, durationSeconds: Int) {
        sessions[sessionId] = sessions.getValue(sessionId)
            .copy(endedAt = 1L, durationSeconds = durationSeconds)
    }

    override suspend fun clearAll() {
        sessions.clear()
        messages.clear()
    }
}

class FakeMistakeRepository(
    private val aggregates: List<MistakeAggregate> = emptyList()
) : MistakeRepository {
    val recorded = mutableListOf<Mistake>()
    var refreshMasteryCalls = 0

    override suspend fun record(
        sessionId: Long,
        messageId: Long,
        mistakes: List<Mistake>,
        explanation: String
    ): Int {
        recorded += mistakes
        return mistakes.size
    }

    override fun observeAll(): Flow<List<TrackedMistake>> = flowOf(emptyList())
    override fun observeByCategory(category: MistakeCategory): Flow<List<TrackedMistake>> = flowOf(emptyList())
    override fun observeAggregates(since: Long): Flow<List<MistakeAggregate>> = flowOf(aggregates)
    override suspend fun getAggregates(since: Long): List<MistakeAggregate> = aggregates
    override suspend fun getForSession(sessionId: Long): List<TrackedMistake> = emptyList()
    override fun observeMasteredCount(): Flow<Int> = flowOf(0)
    override suspend fun refreshMastery() { refreshMasteryCalls++ }
    override suspend fun setMastered(id: Long, mastered: Boolean) = Unit
    override suspend fun clearAll() = Unit
}

class FakeVocabularyRepository : VocabularyRepository {
    val recorded = mutableListOf<VocabularyItem>()
    override suspend fun record(items: List<VocabularyItem>) { recorded += items }
    override fun observeAll(): Flow<List<VocabularyItem>> = flowOf(recorded)
    override fun observeCount(): Flow<Int> = flowOf(recorded.size)
    override suspend fun clearAll() { recorded.clear() }
}

class FakeUsageRepository : UsageRepository {
    val recorded = mutableListOf<TokenUsage>()
    override suspend fun record(sessionId: Long?, usage: TokenUsage) { recorded += usage }
    override fun observeTotals(): Flow<TokenUsageTotals> = flowOf(TokenUsageTotals.EMPTY)
    override suspend fun clearAll() { recorded.clear() }
}

class FakeProgressRepository : ProgressRepository {
    data class Sentence(val wordCount: Int, val hadMistake: Boolean, val mistakeCount: Int)

    val sentences = mutableListOf<Sentence>()
    var sessionsStarted = 0
    var practiceSeconds = 0

    override suspend fun recordSessionStarted() { sessionsStarted++ }

    override suspend fun recordSentence(wordCount: Int, hadMistake: Boolean, mistakeCount: Int) {
        sentences += Sentence(wordCount, hadMistake, mistakeCount)
    }

    override suspend fun addPracticeSeconds(seconds: Int) { practiceSeconds += seconds }

    override fun observeToday(): Flow<DailyProgress> = flowOf(
        DailyProgress(LocalDate.of(2026, 7, 26), practiceSeconds, sessionsStarted, sentences.size, 0, 0, 0)
    )

    override fun observeSince(date: LocalDate): Flow<List<DailyProgress>> = observeToday().map { listOf(it) }
    override suspend fun getSince(date: LocalDate): List<DailyProgress> = emptyList()
    override fun observeStreak(): Flow<Int> = flowOf(0)
    override suspend fun clearAll() { sentences.clear() }
}

class FakeProfileRepository(profile: UserProfile? = UserProfile()) : ProfileRepository {
    private val state = MutableStateFlow(profile)
    override fun observeProfile(): Flow<UserProfile?> = state
    override suspend fun getProfile(): UserProfile? = state.value
    override suspend fun getProfileOrDefault(): UserProfile = state.value ?: UserProfile()
    override suspend fun save(profile: UserProfile) { state.value = profile }
    override suspend fun updateTtsSpeechRate(rate: Float) = Unit
    override suspend fun getTtsSpeechRate(): Float = 1.0f
}
