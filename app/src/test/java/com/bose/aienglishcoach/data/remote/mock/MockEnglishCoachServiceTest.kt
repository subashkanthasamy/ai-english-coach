package com.bose.aienglishcoach.data.remote.mock

import com.bose.aienglishcoach.domain.model.CoachReply
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.model.UserProfile
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockEnglishCoachServiceTest {

    private val service = MockEnglishCoachService()

    private fun context(
        mode: PracticeMode = PracticeMode.DAILY_CONVERSATION,
        language: ExplanationLanguage = ExplanationLanguage.ENGLISH,
        standupStep: StandupStep? = null
    ) = ConversationContext(
        profile = UserProfile(explanationLanguage = language),
        mode = mode,
        standupStep = standupStep
    )

    private suspend fun reply(message: String, context: ConversationContext): CoachReply {
        val result = service.sendMessage(message, context)
        assertTrue("mock service must never fail", result is CoachResult.Success)
        return (result as CoachResult.Success).data
    }

    @Test
    fun `reproduces the documented showcase sentence exactly`() = runTest {
        val response = reply("Yesterday I have fixed one issue.", context()).response

        assertEquals("Yesterday, I fixed an issue.", response.corrected)
        assertEquals("Yesterday, I fixed an issue in the SDK.", response.natural)
        assertEquals("What are you working on today?", response.nextQuestion)
        assertTrue(response.hasMistake)
        assertEquals(
            setOf(MistakeCategory.TENSE, MistakeCategory.ARTICLE),
            response.mistakes.map { it.category }.toSet()
        )
    }

    @Test
    fun `article correction agrees with the following word`() = runTest {
        // "one task" must become "a task", never "an task" — a learner would copy it.
        val consonant = reply("Yesterday I have completed one task.", context()).response
        assertTrue(consonant.corrected.contains("a task"))
        assertFalse(consonant.corrected.contains("an task"))

        val vowel = reply("I fixed one issue.", context()).response
        assertTrue(vowel.corrected.contains("an issue"))
    }

    @Test
    fun `each mistake carries its own explanation, not the whole sentence's`() = runTest {
        val response = reply("Yesterday I have completed one task.", context()).response

        assertEquals(2, response.mistakes.size)
        response.mistakes.forEach { mistake ->
            assertTrue("every mistake needs its own note", mistake.explanation.isNotBlank())
        }
        val tense = response.mistakes.single { it.category == MistakeCategory.TENSE }
        val article = response.mistakes.single { it.category == MistakeCategory.ARTICLE }
        assertTrue(tense.explanation != article.explanation)
    }

    @Test
    fun `catches subject-verb agreement`() = runTest {
        val response = reply("He don't know the answer.", context()).response

        assertTrue(response.hasMistake)
        assertTrue(response.corrected.contains("doesn't"))
        assertEquals(
            MistakeCategory.SUBJECT_VERB_AGREEMENT,
            response.mistakes.single().category
        )
    }

    @Test
    fun `catches the discuss about preposition slip`() = runTest {
        val response = reply("We will discuss about the release.", context()).response

        assertTrue(response.corrected.contains("discuss the release"))
        assertEquals(MistakeCategory.PREPOSITION, response.mistakes.single().category)
    }

    @Test
    fun `a correct sentence produces no mistakes and still moves the conversation on`() = runTest {
        val response = reply("I finished the report this morning.", context()).response

        assertTrue(response.mistakes.isEmpty())
        assertEquals(response.original, response.corrected)
        assertTrue(response.nextQuestion.isNotBlank())
    }

    @Test
    fun `Tamil explanation appears only when the profile asks for it`() = runTest {
        val english = reply("He don't know.", context()).response
        assertNull(english.explanationTamil)

        val tamil = reply(
            "He don't know.",
            context(language = ExplanationLanguage.ENGLISH_AND_TAMIL)
        ).response
        assertNotNull(tamil.explanationTamil)
        assertTrue(tamil.explanationTamil!!.isNotBlank())
    }

    @Test
    fun `standup mode follows the scripted question order`() = runTest {
        val afterYesterday = reply(
            "I worked on the login screen.",
            context(mode = PracticeMode.OFFICE_STANDUP, standupStep = StandupStep.YESTERDAY)
        ).response
        assertEquals(StandupStep.TODAY.prompt, afterYesterday.nextQuestion)

        val afterBlockers = reply(
            "No blockers.",
            context(mode = PracticeMode.OFFICE_STANDUP, standupStep = StandupStep.BLOCKERS)
        ).response
        assertEquals("", afterBlockers.nextQuestion)
    }

    @Test
    fun `stand-up wrap-up stitches whole answers into readable sentences`() = runTest {
        val result = service.buildStandupSummary(
            listOf(
                "I fixed the crash issue and found the root cause.",
                "I will implement and test the fix.",
                "No blockers."
            )
        )

        assertTrue(result is CoachResult.Success)
        val summary = (result as CoachResult.Success).data
        assertEquals(
            "Yesterday, I fixed the crash issue and found the root cause. " +
                "Today, I will implement and test the fix. " +
                "I don't have any blockers.",
            summary
        )
        assertFalse("must not glue a prefix onto a full sentence", summary.contains("worked on I "))
    }

    @Test
    fun `stand-up wrap-up keeps a time marker the user already gave`() = runTest {
        val result = service.buildStandupSummary(
            listOf("Yesterday I reviewed the pull request.", "Today I start the migration.", "The API is not ready.")
        )

        val summary = (result as CoachResult.Success).data
        assertTrue(summary.startsWith("Yesterday I reviewed the pull request."))
        assertFalse("no doubled marker", summary.contains("Yesterday, yesterday"))
        assertTrue(summary.endsWith("The API is not ready."))
    }
}
