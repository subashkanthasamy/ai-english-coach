package com.bose.aienglishcoach.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Room schema for the personal build (plan section 10).
 *
 * Enums are stored as their `name` strings and mapped in the repositories rather than via
 * TypeConverters: it keeps the database readable from `sqlite3` during debugging and means an
 * unknown value degrades gracefully instead of throwing inside Room.
 * Timestamps are epoch millis; dates are ISO-8601 `yyyy-MM-dd` strings so they sort lexically.
 */

/** Single row, always id = [UserProfileEntity.SINGLETON_ID]. Its existence means onboarding is done. */
@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = SINGLETON_ID,
    val level: String,
    val goals: String,
    val explanationLanguage: String,
    val dailyGoalMinutes: Int,
    val nativeLanguage: String,
    val ttsSpeechRate: Float = 1.0f,
    val createdAt: Long,
    val updatedAt: Long
) {
    companion object {
        const val SINGLETON_ID = 1
    }
}

@Entity(
    tableName = "conversation_sessions",
    indices = [Index("startedAt")]
)
data class ConversationSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val mode: String,
    val targetCategory: String? = null,
    val startedAt: Long,
    val endedAt: Long? = null,
    val durationSeconds: Int = 0,
    /** Running compaction of the turns before [summarizedTurnCount] (plan section 13). */
    val summary: String? = null,
    val summarizedTurnCount: Int = 0,
    val turnCount: Int = 0,
    val mistakeCount: Int = 0,
    /** Stand-up wrap-up paragraph, only set for OFFICE_STANDUP sessions. */
    val standupSummary: String? = null
)

@Entity(
    tableName = "messages",
    foreignKeys = [
        ForeignKey(
            entity = ConversationSessionEntity::class,
            parentColumns = ["id"],
            childColumns = ["sessionId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("sessionId")]
)
data class MessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val speaker: String,
    val text: String,
    val hasMistake: Boolean = false,
    val corrected: String? = null,
    val natural: String? = null,
    val explanation: String? = null,
    val explanationTamil: String? = null,
    /**
     * Comma-separated category names, one entry per mistake *occurrence* in this sentence.
     *
     * The `mistakes` table is deduplicated (see [MistakeEntity]), so it cannot answer
     * "which categories came up in this session / on this day". This column keeps that
     * history without a second occurrence table.
     */
    val mistakeCategories: String? = null,
    /** Set when this message is a second attempt at an earlier one (Try Again). */
    val retryOfMessageId: Long? = null,
    val createdAt: Long
)

/**
 * One row per *distinct* mistake, not per utterance.
 *
 * [normalizedKey] is `CATEGORY|lowercased original`, uniquely indexed, so recording the same
 * slip again bumps [occurrenceCount] instead of inserting a duplicate. Without that, the
 * frequency table in plan section 11 would just count sentences, and "you made this mistake
 * 37 times" would be meaningless. [sessionId] and [messageId] point at the *first* sighting.
 */
@Entity(
    tableName = "mistakes",
    indices = [
        Index(value = ["normalizedKey"], unique = true),
        Index("category"),
        Index("lastOccurredAt")
    ]
)
data class MistakeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val normalizedKey: String,
    val sessionId: Long,
    val messageId: Long,
    val category: String,
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val severity: String,
    val occurrenceCount: Int = 1,
    val createdAt: Long,
    val lastOccurredAt: Long,
    val isMastered: Boolean = false
)

@Entity(
    tableName = "vocabulary",
    indices = [Index(value = ["word"], unique = true)]
)
data class VocabularyEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val meaning: String,
    val exampleSentence: String,
    val timesSeen: Int = 1,
    val createdAt: Long,
    val lastSeenAt: Long
)

/** One row per calendar day the user practised. [date] is ISO `yyyy-MM-dd`. */
@Entity(tableName = "daily_progress")
data class DailyProgressEntity(
    @PrimaryKey val date: String,
    val practiceSeconds: Int = 0,
    val sessionCount: Int = 0,
    val sentenceCount: Int = 0,
    val cleanSentenceCount: Int = 0,
    val mistakeCount: Int = 0,
    val wordCount: Int = 0
)

/** Token ledger (plan section 13). Written for every live model call. */
@Entity(
    tableName = "ai_usage",
    indices = [Index("createdAt")]
)
data class AiUsageEntity(
    @PrimaryKey val requestId: String,
    val sessionId: Long?,
    val model: String,
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int,
    val createdAt: Long
)
