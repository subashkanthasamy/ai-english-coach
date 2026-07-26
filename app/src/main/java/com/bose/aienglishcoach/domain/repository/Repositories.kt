package com.bose.aienglishcoach.domain.repository

import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.domain.model.ConversationSession
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.model.Mistake
import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.TokenUsage
import com.bose.aienglishcoach.domain.model.TokenUsageTotals
import com.bose.aienglishcoach.domain.model.TrackedMistake
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.model.VocabularyItem
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ProfileRepository {
    /** Null until onboarding completes — that absence is the onboarding flag. */
    fun observeProfile(): Flow<UserProfile?>
    suspend fun getProfile(): UserProfile?
    suspend fun getProfileOrDefault(): UserProfile
    suspend fun save(profile: UserProfile)
    suspend fun updateTtsSpeechRate(rate: Float)
    suspend fun getTtsSpeechRate(): Float
}

interface ConversationRepository {
    suspend fun startSession(mode: PracticeMode, targetCategory: MistakeCategory?): Long
    suspend fun getSession(sessionId: Long): ConversationSession?
    fun observeSession(sessionId: Long): Flow<ConversationSession?>
    fun observeSessions(): Flow<List<ConversationSession>>
    fun observeMessages(sessionId: Long): Flow<List<ConversationMessage>>
    suspend fun getMessages(sessionId: Long): List<ConversationMessage>

    /** User turns since [since], for the mistakes-over-time chart. */
    fun observeRecentUserMessages(since: Long): Flow<List<ConversationMessage>>

    suspend fun appendCoachTurn(sessionId: Long, text: String): Long
    suspend fun appendUserTurn(
        sessionId: Long,
        text: String,
        response: CoachResponse?,
        retryOfMessageId: Long?
    ): Long

    /** Oldest-first window used to build the prompt context. */
    suspend fun recentTurns(sessionId: Long, limit: Int): List<ConversationTurn>
    suspend fun turnCount(sessionId: Long): Int
    suspend fun storeSummary(sessionId: Long, summary: String, summarizedTurnCount: Int)
    suspend fun storeStandupSummary(sessionId: Long, summary: String)
    suspend fun endSession(sessionId: Long, durationSeconds: Int)
    suspend fun clearAll()
}

interface MistakeRepository {
    /** Upserts by (category, normalised original); returns how many were new. */
    suspend fun record(
        sessionId: Long,
        messageId: Long,
        mistakes: List<Mistake>,
        explanation: String
    ): Int

    fun observeAll(): Flow<List<TrackedMistake>>
    fun observeByCategory(category: MistakeCategory): Flow<List<TrackedMistake>>
    fun observeAggregates(since: Long): Flow<List<MistakeAggregate>>
    suspend fun getAggregates(since: Long): List<MistakeAggregate>
    suspend fun getForSession(sessionId: Long): List<TrackedMistake>
    fun observeMasteredCount(): Flow<Int>
    suspend fun refreshMastery()
    suspend fun setMastered(id: Long, mastered: Boolean)
    suspend fun clearAll()
}

interface VocabularyRepository {
    suspend fun record(items: List<VocabularyItem>)
    fun observeAll(): Flow<List<VocabularyItem>>
    fun observeCount(): Flow<Int>
    suspend fun clearAll()
}

interface ProgressRepository {
    suspend fun recordSessionStarted()
    suspend fun recordSentence(wordCount: Int, hadMistake: Boolean, mistakeCount: Int)
    suspend fun addPracticeSeconds(seconds: Int)
    fun observeToday(): Flow<DailyProgress>
    fun observeSince(date: LocalDate): Flow<List<DailyProgress>>
    suspend fun getSince(date: LocalDate): List<DailyProgress>
    fun observeStreak(): Flow<Int>
    suspend fun clearAll()
}

interface UsageRepository {
    suspend fun record(sessionId: Long?, usage: TokenUsage)
    fun observeTotals(): Flow<TokenUsageTotals>
    suspend fun clearAll()
}
