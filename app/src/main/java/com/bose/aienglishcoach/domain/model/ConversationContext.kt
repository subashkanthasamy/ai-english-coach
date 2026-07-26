package com.bose.aienglishcoach.domain.model

enum class Speaker { COACH, USER }

data class ConversationTurn(
    val speaker: Speaker,
    val text: String
)

/** A recurring mistake category, ranked by [GetWeakAreasUseCase]. */
data class WeakArea(
    val category: MistakeCategory,
    val totalOccurrences: Int,
    val recentOccurrences: Int,
    val isMastered: Boolean
)

/**
 * Everything the coach needs to know for one turn. Deliberately does *not* hold the whole
 * conversation: [recentTurns] is already trimmed and [conversationSummary] stands in for
 * everything older (plan section 13).
 */
data class ConversationContext(
    val profile: UserProfile,
    val mode: PracticeMode,
    val weakAreas: List<WeakArea> = emptyList(),
    val conversationSummary: String? = null,
    val recentTurns: List<ConversationTurn> = emptyList(),
    val targetCategory: MistakeCategory? = null,
    val standupStep: StandupStep? = null,
    val isRetry: Boolean = false
)
