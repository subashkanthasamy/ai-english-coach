package com.bose.aienglishcoach.domain.model

enum class Severity(val displayName: String) {
    LOW("Minor"),
    MEDIUM("Worth fixing"),
    HIGH("Important");

    companion object {
        fun fromWireValue(value: String?): Severity =
            entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) } ?: MEDIUM
    }
}

/**
 * One specific error inside a single user sentence.
 *
 * [explanation] is per-mistake, not per-sentence: the My Mistakes screen lists individual
 * slips, and showing the whole sentence's explanation against each one pairs "one task ->
 * a task" with a note about verb tense.
 */
data class Mistake(
    val category: MistakeCategory,
    val original: String,
    val correction: String,
    val severity: Severity,
    val explanation: String = ""
)

data class VocabularyItem(
    val word: String,
    val meaning: String,
    val exampleSentence: String
)

/**
 * The structured coach turn (plan section 7). Every field the UI renders is a first-class
 * property rather than free text, which is what makes the correction card, mistake
 * tracking and Tamil toggle possible.
 */
data class CoachResponse(
    val original: String,
    val hasMistake: Boolean,
    val corrected: String,
    val natural: String,
    val explanation: String,
    val explanationTamil: String?,
    val mistakes: List<Mistake>,
    val newVocabulary: List<VocabularyItem>,
    val nextQuestion: String
)

data class TokenUsage(
    val model: String,
    val inputTokens: Int,
    val outputTokens: Int
) {
    val totalTokens: Int get() = inputTokens + outputTokens
}

/** A coach turn plus the usage metadata needed for plan section 13 token tracking. */
data class CoachReply(
    val response: CoachResponse,
    val usage: TokenUsage?
)
