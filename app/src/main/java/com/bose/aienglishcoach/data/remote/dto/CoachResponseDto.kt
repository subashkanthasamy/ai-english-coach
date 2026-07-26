package com.bose.aienglishcoach.data.remote.dto

import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.Mistake
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.Severity
import com.bose.aienglishcoach.domain.model.VocabularyItem
import kotlinx.serialization.Serializable

/**
 * Wire shape of the coach turn (plan section 7).
 *
 * Every field has a default so that a model that omits one still yields a usable
 * correction instead of a parse failure, and enums arrive as strings so an unexpected
 * category degrades to OTHER rather than crashing the session.
 */
@Serializable
data class CoachResponseDto(
    val original: String = "",
    val hasMistake: Boolean = false,
    val corrected: String = "",
    val natural: String = "",
    val explanation: String = "",
    val explanationTamil: String? = null,
    val mistakes: List<MistakeDto> = emptyList(),
    val newVocabulary: List<VocabularyDto> = emptyList(),
    val nextQuestion: String = ""
) {
    fun toDomain(userMessage: String): CoachResponse {
        val originalText = original.ifBlank { userMessage }
        val correctedText = corrected.ifBlank { originalText }
        return CoachResponse(
            original = originalText,
            // Trust the sentences over the flag: a model that rewrites the sentence but
            // forgets to set hasMistake would otherwise hide the correction from the UI.
            hasMistake = hasMistake ||
                (correctedText.trim() != originalText.trim()) ||
                mistakes.isNotEmpty(),
            corrected = correctedText,
            natural = natural.ifBlank { correctedText },
            explanation = explanation.trim(),
            explanationTamil = explanationTamil?.takeIf { it.isNotBlank() },
            mistakes = mistakes.mapNotNull { it.toDomain() },
            newVocabulary = newVocabulary.mapNotNull { it.toDomain() },
            nextQuestion = nextQuestion.trim()
        )
    }
}

@Serializable
data class MistakeDto(
    val category: String = "",
    val original: String = "",
    val correction: String = "",
    val severity: String = "",
    val explanation: String = ""
) {
    fun toDomain(): Mistake? {
        if (original.isBlank() && correction.isBlank()) return null
        return Mistake(
            category = MistakeCategory.fromWireValue(category),
            original = original.trim(),
            correction = correction.trim(),
            severity = Severity.fromWireValue(severity),
            explanation = explanation.trim()
        )
    }
}

@Serializable
data class VocabularyDto(
    val word: String = "",
    val meaning: String = "",
    val exampleSentence: String = ""
) {
    fun toDomain(): VocabularyItem? {
        if (word.isBlank()) return null
        return VocabularyItem(
            word = word.trim(),
            meaning = meaning.trim(),
            exampleSentence = exampleSentence.trim()
        )
    }
}
