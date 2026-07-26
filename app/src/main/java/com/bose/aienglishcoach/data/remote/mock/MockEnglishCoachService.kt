package com.bose.aienglishcoach.data.remote.mock

import com.bose.aienglishcoach.domain.model.CoachReply
import com.bose.aienglishcoach.domain.model.CoachResponse
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.Mistake
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.Severity
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import kotlinx.coroutines.delay
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline coach used whenever `OPENAI_API_KEY` is absent from `local.properties`.
 *
 * It is not an AI: it is a small rule engine over the mistake patterns this app is built to
 * catch. That is enough to exercise every screen, the mistake tracker and the weak-area
 * engine with realistic data — so the app is demoable and testable before a key exists, and
 * a missing key never looks like a crash.
 */
@Singleton
class MockEnglishCoachService @Inject constructor() : EnglishCoachService {

    override val isLive: Boolean = false

    override suspend fun sendMessage(
        message: String,
        context: ConversationContext
    ): CoachResult<CoachReply> {
        delay(THINKING_DELAY_MS)

        val trimmed = message.trim()
        val demo = DEMO_SENTENCES[trimmed.lowercase().trimEnd('.', '!', '?')]
        val response = when {
            // The showcase keeps its own follow-up, except in stand-up mode where the
            // scripted question order wins.
            demo != null && context.mode.isStandup -> demo.copy(nextQuestion = nextQuestion(context))
            demo != null -> demo
            else -> correct(trimmed, context)
        }

        return CoachResult.Success(CoachReply(response = response, usage = null))
    }

    override suspend fun summarize(
        turns: List<ConversationTurn>,
        previousSummary: String?
    ): CoachResult<String> {
        delay(THINKING_DELAY_MS)
        val topics = turns.filter { it.speaker == Speaker.USER }
            .take(3)
            .joinToString("; ") { it.text.take(60) }
        return CoachResult.Success(
            "The user practised speaking about: $topics. Recurring issues so far: tense and " +
                "article use. They respond well to short corrections."
        )
    }

    override suspend fun buildStandupSummary(answers: List<String>): CoachResult<String> {
        delay(THINKING_DELAY_MS)
        val yesterday = answers.getOrElse(0) { "" }
        val today = answers.getOrElse(1) { "" }
        val blockers = answers.getOrElse(2) { "" }.trim().trimEnd('.')

        return CoachResult.Success(
            buildString {
                // The answers are already whole sentences, so they are stitched together and
                // given a time marker — never wrapped in "I worked on ...", which would read
                // "Yesterday, I worked on I fixed the crash issue".
                withTimeMarker(yesterday, "yesterday").takeIf { it.isNotBlank() }?.let {
                    append(it)
                    append(" ")
                }
                withTimeMarker(today, "today").takeIf { it.isNotBlank() }?.let {
                    append(it)
                    append(" ")
                }
                append(
                    if (blockers.isBlank() || blockers.lowercase() in NO_BLOCKER_ANSWERS) {
                        "I don't have any blockers."
                    } else {
                        asSentence(blockers)
                    }
                )
            }.trim()
        )
    }

    /** Prefixes "Yesterday, " / "Today, " unless the answer already says so. */
    private fun withTimeMarker(answer: String, marker: String): String {
        val trimmed = answer.trim().trimEnd('.')
        if (trimmed.isBlank()) return ""
        return if (trimmed.contains(marker, ignoreCase = true)) {
            asSentence(trimmed)
        } else {
            val marked = marker.replaceFirstChar { it.uppercaseChar() }
            "$marked, ${decapitalise(trimmed)}."
        }
    }

    private fun asSentence(text: String): String =
        text.trim().trimEnd('.').replaceFirstChar { it.uppercaseChar() } + "."

    /** Lowercases a sentence that is being moved mid-sentence — but never the pronoun "I". */
    private fun decapitalise(text: String): String {
        val firstWord = text.substringBefore(' ')
        if (firstWord == "I" || firstWord.startsWith("I'")) return text
        return text.replaceFirstChar { it.lowercaseChar() }
    }

    private fun correct(message: String, context: ConversationContext): CoachResponse {
        var corrected = message
        val found = mutableListOf<Mistake>()
        val explanations = mutableListOf<String>()
        val tamilExplanations = mutableListOf<String>()

        RULES.forEach { rule ->
            val match = rule.pattern.find(corrected) ?: return@forEach
            val replacement = rule.pattern.replace(corrected) { rule.replacement(it) }
            val newFragment = rule.pattern.replace(match.value) { rule.replacement(it) }
            found += Mistake(
                category = rule.category,
                original = match.value,
                correction = newFragment,
                severity = rule.severity,
                explanation = rule.explanation
            )
            explanations += rule.explanation
            tamilExplanations += rule.explanationTamil
            corrected = replacement
        }

        corrected = corrected.polish()
        val hasMistake = found.isNotEmpty()

        return CoachResponse(
            original = message,
            hasMistake = hasMistake,
            corrected = corrected,
            natural = corrected,
            explanation = if (hasMistake) {
                explanations.joinToString(" ")
            } else {
                "That sentence is correct and sounds natural. Keep going."
            },
            explanationTamil = if (context.profile.explanationLanguage.includesTamil) {
                if (hasMistake) tamilExplanations.joinToString(" ") else TAMIL_ALL_GOOD
            } else {
                null
            },
            mistakes = found,
            newVocabulary = emptyList(),
            nextQuestion = nextQuestion(context)
        )
    }

    /** Capitalises the first letter and adds the comma after a leading time adverb. */
    private fun String.polish(): String {
        var result = trim()
        LEADING_ADVERBS.forEach { adverb ->
            if (result.startsWith("$adverb ", ignoreCase = true)) {
                result = result.replaceFirst(Regex("^$adverb\\s+", RegexOption.IGNORE_CASE), "$adverb, ")
            }
        }
        return result.replaceFirstChar { it.uppercaseChar() }
    }

    private fun nextQuestion(context: ConversationContext): String {
        if (context.mode.isStandup) {
            return when (context.standupStep) {
                null, StandupStep.COMPLETE -> ""
                else -> context.standupStep.next().takeIf { it != StandupStep.COMPLETE }?.prompt ?: ""
            }
        }
        val pool = FOLLOW_UPS[context.mode] ?: FOLLOW_UPS.getValue(PracticeMode.DAILY_CONVERSATION)
        val userTurns = context.recentTurns.count { it.speaker == Speaker.USER }
        return pool[userTurns % pool.size]
    }

    private data class Rule(
        val pattern: Regex,
        /** Computed from the match so replacements can agree with the words around them. */
        val replacement: (MatchResult) -> String,
        val category: MistakeCategory,
        val severity: Severity,
        val explanation: String,
        val explanationTamil: String
    )

    private companion object {
        const val THINKING_DELAY_MS = 650L
        const val TAMIL_ALL_GOOD = "நல்லது! இந்த வாக்கியம் சரியாக உள்ளது."

        val NO_BLOCKER_ANSWERS = setOf("no", "none", "nothing", "no blockers", "nope")

        val LEADING_ADVERBS = listOf("yesterday", "today", "tomorrow", "currently", "recently")

        /** "a" or "an" to match the following word, so corrections never read "an task". */
        fun articleFor(word: String): String =
            if (word.firstOrNull()?.lowercaseChar() in listOf('a', 'e', 'i', 'o', 'u')) "an" else "a"

        val RULES = listOf(
            Rule(
                pattern = Regex("""\bhave\s+(fixed|worked|completed|done|started|checked|tested)\b""", RegexOption.IGNORE_CASE),
                replacement = { it.groupValues[1] },
                category = MistakeCategory.TENSE,
                severity = Severity.MEDIUM,
                explanation = "Use the simple past for an action that finished at a known time.",
                explanationTamil = "முடிந்த நேரத்தைச் சொல்லும்போது simple past பயன்படுத்த வேண்டும்."
            ),
            Rule(
                pattern = Regex("""\bone\s+(issue|bug|problem|question|task|meeting|email)\b""", RegexOption.IGNORE_CASE),
                replacement = { "${articleFor(it.groupValues[1])} ${it.groupValues[1]}" },
                category = MistakeCategory.ARTICLE,
                severity = Severity.MEDIUM,
                explanation = "Use \"a\" or \"an\" rather than \"one\" unless the exact count matters.",
                explanationTamil = "எண்ணிக்கை முக்கியமில்லாதபோது 'one' அல்ல, 'a'/'an' பயன்படுத்துங்கள்."
            ),
            Rule(
                pattern = Regex("""\bdiscuss\s+about\b""", RegexOption.IGNORE_CASE),
                replacement = { "discuss" },
                category = MistakeCategory.PREPOSITION,
                severity = Severity.MEDIUM,
                explanation = "\"Discuss\" already means \"talk about\", so drop \"about\".",
                explanationTamil = "'discuss' என்ற சொல்லுக்குப் பின் 'about' தேவையில்லை."
            ),
            Rule(
                pattern = Regex("""\bdidn't\s+went\b""", RegexOption.IGNORE_CASE),
                replacement = { "didn't go" },
                category = MistakeCategory.AUXILIARY,
                severity = Severity.HIGH,
                explanation = "After \"didn't\" the verb stays in its base form.",
                explanationTamil = "\"didn't\" க்குப் பிறகு வினைச்சொல் அடிப்படை வடிவத்தில் இருக்க வேண்டும்."
            ),
            Rule(
                pattern = Regex("""\b(he|she|it)\s+don't\b""", RegexOption.IGNORE_CASE),
                replacement = { "${it.groupValues[1]} doesn't" },
                category = MistakeCategory.SUBJECT_VERB_AGREEMENT,
                severity = Severity.HIGH,
                explanation = "He, she and it take \"doesn't\", not \"don't\".",
                explanationTamil = "He/She/It உடன் 'doesn't' பயன்படுத்த வேண்டும், 'don't' அல்ல."
            ),
            Rule(
                pattern = Regex("""\binformations\b""", RegexOption.IGNORE_CASE),
                replacement = { "information" },
                category = MistakeCategory.PLURAL,
                severity = Severity.MEDIUM,
                explanation = "\"Information\" is uncountable, so it has no plural form.",
                explanationTamil = "'information' எண்ண முடியாத சொல்; அதற்குப் பன்மை இல்லை."
            ),
            Rule(
                pattern = Regex("""\bdoubts?\b""", RegexOption.IGNORE_CASE),
                replacement = { "question" },
                category = MistakeCategory.VOCABULARY,
                severity = Severity.LOW,
                explanation = "In workplace English you ask a \"question\", not a \"doubt\".",
                explanationTamil = "வேலையிடத்தில் 'doubt' அல்ல, 'question' என்பதே இயல்பான சொல்."
            ),
            Rule(
                pattern = Regex("""\brevert\s+back\b""", RegexOption.IGNORE_CASE),
                replacement = { "reply" },
                category = MistakeCategory.VOCABULARY,
                severity = Severity.LOW,
                explanation = "\"Revert\" means to undo; use \"reply\" or \"get back to you\".",
                explanationTamil = "'revert' என்பது மாற்றுவது; பதில் சொல்ல 'reply' பயன்படுத்துங்கள்."
            ),
            Rule(
                pattern = Regex("""\bI\s+am\s+having\s+(a|an|some)?\s*(question|doubt|issue|problem|idea)\b""", RegexOption.IGNORE_CASE),
                replacement = { "I have ${articleFor(it.groupValues[2])} ${it.groupValues[2]}" },
                category = MistakeCategory.TENSE,
                severity = Severity.MEDIUM,
                explanation = "\"Have\" for possession does not take the continuous form.",
                explanationTamil = "உடைமையைக் குறிக்கும் 'have' continuous வடிவத்தில் வராது."
            ),
            Rule(
                pattern = Regex("""\bmyself\s+(\w+)\b""", RegexOption.IGNORE_CASE),
                replacement = { "I'm ${it.groupValues[1]}" },
                category = MistakeCategory.PRONOUN,
                severity = Severity.MEDIUM,
                explanation = "Introduce yourself with \"I'm ...\", not \"Myself ...\".",
                explanationTamil = "அறிமுகம் செய்யும்போது 'Myself' அல்ல, 'I'm' பயன்படுத்துங்கள்."
            )
        )

        /**
         * Verbatim showcase for the sentence used throughout the plan (sections 6.4 and 20),
         * so the documented first-run experience matches exactly.
         */
        val DEMO_SENTENCES = mapOf(
            "yesterday i have fixed one issue" to CoachResponse(
                original = "Yesterday I have fixed one issue.",
                hasMistake = true,
                corrected = "Yesterday, I fixed an issue.",
                natural = "Yesterday, I fixed an issue in the SDK.",
                explanation = "Use the simple past when you talk about a completed action yesterday.",
                explanationTamil = "நேற்று முடிந்த செயலைப் பற்றி பேசும்போது simple past பயன்படுத்த வேண்டும்.",
                mistakes = listOf(
                    Mistake(
                        category = MistakeCategory.TENSE,
                        original = "have fixed",
                        correction = "fixed",
                        severity = Severity.MEDIUM,
                        explanation = "\"Yesterday\" needs the simple past, not the present perfect."
                    ),
                    Mistake(
                        category = MistakeCategory.ARTICLE,
                        original = "one issue",
                        correction = "an issue",
                        severity = Severity.MEDIUM,
                        explanation = "Use \"an issue\" unless the exact count matters."
                    )
                ),
                newVocabulary = emptyList(),
                nextQuestion = "What are you working on today?"
            )
        )

        val FOLLOW_UPS = mapOf(
            PracticeMode.DAILY_CONVERSATION to listOf(
                "What did you do after work yesterday?",
                "Tell me about something you enjoyed this week.",
                "What are your plans for the weekend?",
                "Who did you speak to today, and about what?"
            ),
            PracticeMode.OFFICE_EXPLAIN_WORK to listOf(
                "What problem does that feature solve for the user?",
                "Which part of it was the hardest to build?",
                "How will you test it before release?"
            ),
            PracticeMode.OFFICE_EXPLAIN_BUG to listOf(
                "What was the root cause?",
                "How did you verify the fix?",
                "How could that bug have been caught earlier?"
            ),
            PracticeMode.OFFICE_TALK_TO_MANAGER to listOf(
                "Do you need any help from me on that?",
                "How confident are you about the deadline?",
                "Is there anything you would like to change about the process?"
            ),
            PracticeMode.OFFICE_MEETING to listOf(
                "Do you agree with that approach, or would you do it differently?",
                "What risk worries you the most?",
                "Can you summarise what we decided?"
            ),
            PracticeMode.OFFICE_PROJECT_UPDATE to listOf(
                "What percentage of the project is complete?",
                "What are the biggest risks right now?",
                "What are the next steps after this?"
            ),
            PracticeMode.WEAK_AREA_DRILL to listOf(
                "Tell me one thing you finished last week.",
                "What did you do before this meeting?",
                "Describe a task you completed yesterday."
            )
        )
    }
}
