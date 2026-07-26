package com.bose.aienglishcoach.domain.model

/** The correction attached to a user turn, or null for an uncorrected/coach turn. */
data class CoachCorrection(
    val hasMistake: Boolean,
    val corrected: String,
    val natural: String,
    val explanation: String,
    val explanationTamil: String?
)

data class ConversationMessage(
    val id: Long,
    val speaker: Speaker,
    val text: String,
    val correction: CoachCorrection?,
    /** One entry per mistake occurrence in this sentence; may repeat a category. */
    val mistakeCategories: List<MistakeCategory>,
    val retryOfMessageId: Long?,
    val createdAt: Long
) {
    val isCorrectedUserTurn: Boolean get() = speaker == Speaker.USER && correction != null
}

data class ConversationSession(
    val id: Long,
    val mode: PracticeMode,
    val targetCategory: MistakeCategory?,
    val startedAt: Long,
    val endedAt: Long?,
    val durationSeconds: Int,
    val summary: String?,
    val summarizedTurnCount: Int,
    val turnCount: Int,
    val mistakeCount: Int,
    val standupSummary: String?
) {
    val isFinished: Boolean get() = endedAt != null
}

/** A distinct mistake as stored by the tracker, with its running occurrence count. */
data class TrackedMistake(
    val id: Long,
    val category: MistakeCategory,
    val original: String,
    val corrected: String,
    val explanation: String,
    val severity: Severity,
    val occurrenceCount: Int,
    val lastOccurredAt: Long,
    val isMastered: Boolean
)

/** What the user sees when a session ends. */
data class SessionOutcome(
    val session: ConversationSession,
    val minutes: Int,
    val sentenceCount: Int,
    val cleanSentenceCount: Int,
    val mistakesByCategory: List<CategoryCount>,
    val standupSummary: String?
) {
    val accuracyPercent: Int
        get() = if (sentenceCount == 0) 0 else (cleanSentenceCount * 100) / sentenceCount
}

data class CategoryCount(
    val category: MistakeCategory,
    val count: Int
)
