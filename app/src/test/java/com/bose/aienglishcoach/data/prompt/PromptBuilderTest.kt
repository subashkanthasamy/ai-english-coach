package com.bose.aienglishcoach.data.prompt

import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.EnglishLevel
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.model.WeakArea
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PromptBuilderTest {

    private val builder = PromptBuilder()

    private fun context(
        level: EnglishLevel = EnglishLevel.INTERMEDIATE,
        language: ExplanationLanguage = ExplanationLanguage.ENGLISH,
        mode: PracticeMode = PracticeMode.DAILY_CONVERSATION,
        weakAreas: List<WeakArea> = emptyList(),
        targetCategory: MistakeCategory? = null,
        standupStep: StandupStep? = null,
        isRetry: Boolean = false
    ) = ConversationContext(
        profile = UserProfile(level = level, explanationLanguage = language),
        mode = mode,
        weakAreas = weakAreas,
        targetCategory = targetCategory,
        standupStep = standupStep,
        isRetry = isRetry
    )

    @Test
    fun `includes level, native language and mode`() {
        val prompt = builder.buildSystemPrompt(context(level = EnglishLevel.BEGINNER))

        assertTrue(prompt.contains("Level: Beginner"))
        assertTrue(prompt.contains("Native language: Tamil"))
        assertTrue(prompt.contains(PracticeMode.DAILY_CONVERSATION.title))
        assertTrue(prompt.contains(EnglishLevel.BEGINNER.promptDescription))
    }

    @Test
    fun `requires Tamil only when the user asked for it`() {
        val english = builder.buildSystemPrompt(context(language = ExplanationLanguage.ENGLISH))
        assertTrue(english.contains("explanationTamil: null"))

        val tamil = builder.buildSystemPrompt(
            context(language = ExplanationLanguage.ENGLISH_AND_TAMIL)
        )
        assertTrue(tamil.contains("Tamil script"))
        assertFalse(tamil.contains("explanationTamil: null"))
    }

    @Test
    fun `lists unmastered weaknesses and omits mastered ones`() {
        val prompt = builder.buildSystemPrompt(
            context(
                weakAreas = listOf(
                    WeakArea(MistakeCategory.TENSE, totalOccurrences = 37, recentOccurrences = 12, isMastered = false),
                    WeakArea(MistakeCategory.PLURAL, totalOccurrences = 4, recentOccurrences = 0, isMastered = true)
                )
            )
        )

        assertTrue(prompt.contains("COMMON WEAKNESSES"))
        assertTrue(prompt.contains(MistakeCategory.TENSE.displayName))
        assertTrue(prompt.contains("37 times"))
        assertFalse(
            "mastered categories must not be re-injected as weaknesses",
            prompt.contains(MistakeCategory.PLURAL.displayName)
        )
    }

    @Test
    fun `omits the weakness block entirely for a brand new user`() {
        val prompt = builder.buildSystemPrompt(context())
        assertFalse(prompt.contains("COMMON WEAKNESSES"))
    }

    @Test
    fun `standup mode pins the next question to the next scripted step`() {
        val prompt = builder.buildSystemPrompt(
            context(mode = PracticeMode.OFFICE_STANDUP, standupStep = StandupStep.YESTERDAY)
        )

        assertTrue(prompt.contains(StandupStep.YESTERDAY.prompt))
        assertTrue(prompt.contains(StandupStep.TODAY.prompt))
    }

    @Test
    fun `standup completion stops the coach asking another question`() {
        val prompt = builder.buildSystemPrompt(
            context(mode = PracticeMode.OFFICE_STANDUP, standupStep = StandupStep.COMPLETE)
        )

        assertTrue(prompt.contains("Do not ask a new question"))
    }

    @Test
    fun `weak area drill names the target category`() {
        val prompt = builder.buildSystemPrompt(
            context(
                mode = PracticeMode.WEAK_AREA_DRILL,
                targetCategory = MistakeCategory.PREPOSITION
            )
        )

        assertTrue(prompt.contains("Target category: PREPOSITION"))
    }

    @Test
    fun `retry attempt asks the coach to acknowledge the improvement`() {
        assertTrue(builder.buildSystemPrompt(context(isRetry = true)).contains("second attempt"))
        assertFalse(builder.buildSystemPrompt(context(isRetry = false)).contains("second attempt"))
    }

    @Test
    fun `output block always names every field the UI renders`() {
        val prompt = builder.buildSystemPrompt(context())

        listOf(
            "original", "hasMistake", "corrected", "natural", "explanation",
            "explanationTamil", "mistakes", "newVocabulary", "nextQuestion"
        ).forEach { field ->
            assertTrue("prompt must document '$field'", prompt.contains(field))
        }
    }

    @Test
    fun `summary prompt folds in an existing summary`() {
        assertTrue(builder.buildSummaryPrompt("Earlier: talked about testing.").contains("Earlier: talked about testing."))
        assertFalse(builder.buildSummaryPrompt(null).contains("Existing summary"))
        assertFalse(builder.buildSummaryPrompt("   ").contains("Existing summary"))
    }
}
