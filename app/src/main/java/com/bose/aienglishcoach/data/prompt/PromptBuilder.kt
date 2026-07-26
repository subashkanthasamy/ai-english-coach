package com.bose.aienglishcoach.data.prompt

import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.model.WeakArea
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Assembles the coach system prompt from the six blocks named in plan section 8:
 * base behaviour, level, mode, mistake context, conversation context and response format.
 *
 * Each block is a separate function so a test can assert on one concern at a time, and so
 * changing coach behaviour never means editing a single 80-line string literal.
 */
@Singleton
class PromptBuilder @Inject constructor() {

    fun buildSystemPrompt(context: ConversationContext): String = buildList {
        add(basePrompt())
        add(userBlock(context))
        add(levelBlock(context))
        add(modeBlock(context))
        weaknessBlock(context.weakAreas)?.let(::add)
        add(behaviourBlock(context))
        add(responseFormatBlock(context))
    }.joinToString("\n\n")

    private fun basePrompt(): String =
        """
        You are an English-speaking coach for a working professional who practises with you
        every day. Your job is not to chat pleasantly — it is to make the user's spoken
        English measurably more natural, one sentence at a time.
        """.trimIndent()

    private fun userBlock(context: ConversationContext): String {
        val profile = context.profile
        val goals = profile.goals.joinToString(", ") { it.displayName }.ifEmpty { "Speaking fluency" }
        return """
        USER
        Level: ${profile.level.displayName}
        Native language: ${profile.nativeLanguage}
        Goals: $goals
        Daily goal: ${profile.dailyGoalMinutes} minutes
        """.trimIndent()
    }

    private fun levelBlock(context: ConversationContext): String =
        """
        LEVEL GUIDANCE
        ${context.profile.level.promptDescription}
        """.trimIndent()

    private fun modeBlock(context: ConversationContext): String {
        val lines = mutableListOf(
            "MODE",
            "${context.mode.title}: ${context.mode.coachInstruction}"
        )
        if (context.mode.isStandup && context.standupStep != null) {
            lines += when (context.standupStep) {
                StandupStep.COMPLETE ->
                    "The three stand-up questions are done. Do not ask a new question; " +
                        "set nextQuestion to an empty string."
                else ->
                    "The user is answering: \"${context.standupStep.prompt}\". " +
                        "After correcting the answer, your nextQuestion must be " +
                        "\"${context.standupStep.next().prompt}\"."
            }
        }
        if (context.mode == PracticeMode.WEAK_AREA_DRILL && context.targetCategory != null) {
            lines += "Target category: ${context.targetCategory.name} " +
                "(${context.targetCategory.displayName}). Every question you ask must force " +
                "the user to produce this structure."
        }
        return lines.joinToString("\n")
    }

    private fun weaknessBlock(weakAreas: List<WeakArea>): String? {
        val active = weakAreas.filterNot { it.isMastered }.take(MAX_WEAKNESSES_IN_PROMPT)
        if (active.isEmpty()) return null
        val rows = active.joinToString("\n") {
            "- ${it.category.displayName} (${it.totalOccurrences} times, " +
                "${it.recentOccurrences} recently)"
        }
        return """
        COMMON WEAKNESSES
        $rows
        Watch these especially closely, and prefer questions that give the user a chance to
        get them right.
        """.trimIndent()
    }

    private fun behaviourBlock(context: ConversationContext): String {
        val lines = mutableListOf(
            "BEHAVIOUR",
            "- Have a natural conversation. Ask exactly one question at a time.",
            "- Correct mistakes that matter. Ignore trivial slips that a native speaker would not notice.",
            "- Keep the explanation to one or two short sentences, in plain language.",
            "- The 'natural' field must be how a fluent speaker would actually say it out loud, " +
                "not a more formal rewrite.",
            "- Never invent facts about the user's work. If detail is missing, keep the natural " +
                "version close to what they said.",
            "- Be encouraging and brief. Do not lecture."
        )
        if (context.isRetry) {
            lines += "- This message is the user's second attempt at the same sentence. " +
                "Acknowledge the improvement, and only correct what is still wrong."
        }
        return lines.joinToString("\n")
    }

    private fun responseFormatBlock(context: ConversationContext): String {
        val tamil = if (context.profile.explanationLanguage.includesTamil) {
            "- explanationTamil: the same explanation written in Tamil script (Tamil words, " +
                "English technical terms are fine). This field is required."
        } else {
            "- explanationTamil: null. The user does not want Tamil explanations."
        }
        return """
        OUTPUT
        Return a single JSON object with exactly these fields:
        - original: the user's sentence, unchanged.
        - hasMistake: true only if you actually changed something meaningful.
        - corrected: the minimally corrected sentence. If nothing was wrong, repeat the original.
        - natural: the version a fluent speaker would say. May differ from corrected.
        - explanation: why the correction is needed, in one or two short sentences.
        $tamil
        - mistakes: one entry per real error, each with category, original, correction,
          severity and explanation.
          category must be one of TENSE, ARTICLE, PREPOSITION, WORD_ORDER,
          SUBJECT_VERB_AGREEMENT, VOCABULARY, PRONOUN, PLURAL, AUXILIARY, OTHER.
          severity must be LOW, MEDIUM or HIGH.
          Each mistake's explanation must describe only that one error in a single short
          sentence — it is shown on its own, away from the rest of the sentence.
          Use an empty array when hasMistake is false.
        - newVocabulary: at most two genuinely useful words or phrases the user did not use,
          each with word, meaning and exampleSentence. Usually empty.
        - nextQuestion: your next question, as a single sentence, continuing the conversation.
        """.trimIndent()
    }

    /** Prompt for compacting old turns (plan section 13). */
    fun buildSummaryPrompt(previousSummary: String?): String {
        val carry = previousSummary
            ?.takeIf { it.isNotBlank() }
            ?.let { "\n\nExisting summary to fold in:\n$it" }
            .orEmpty()
        return """
        Summarise this English-practice conversation in at most 100 words. Keep only what the
        coach needs to stay consistent later: what the user talked about, facts they mentioned
        about themselves or their work, and the mistakes they kept making. Write plain prose,
        no bullet points, no preamble.$carry
        """.trimIndent()
    }

    /** Prompt for the stand-up wrap-up paragraph (plan section 12). */
    fun buildStandupSummaryPrompt(): String =
        """
        The user just answered the three stand-up questions (yesterday, today, blockers).
        Combine their answers into one polished stand-up update of three or four sentences,
        in natural spoken English, using only the information they gave. Return the paragraph
        only — no preamble, no bullet points, no headings.
        """.trimIndent()

    private companion object {
        const val MAX_WEAKNESSES_IN_PROMPT = 5
    }
}
