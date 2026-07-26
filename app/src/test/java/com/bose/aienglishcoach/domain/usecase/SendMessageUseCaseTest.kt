package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.data.prompt.ContextWindowBuilder
import com.bose.aienglishcoach.data.prompt.PromptBuilder
import com.bose.aienglishcoach.domain.model.CoachError
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.VocabularyItem
import com.bose.aienglishcoach.testing.FakeCoachService
import com.bose.aienglishcoach.testing.FakeConversationRepository
import com.bose.aienglishcoach.testing.FakeMistakeRepository
import com.bose.aienglishcoach.testing.FakeProfileRepository
import com.bose.aienglishcoach.testing.FakeProgressRepository
import com.bose.aienglishcoach.testing.FakeUsageRepository
import com.bose.aienglishcoach.testing.FakeVocabularyRepository
import com.bose.aienglishcoach.testing.coachResponse
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class SendMessageUseCaseTest {

    private val clock = Clock.fixed(Instant.parse("2026-07-26T10:00:00Z"), ZoneOffset.UTC)

    private class Harness(
        aggregates: List<MistakeAggregate> = emptyList(),
        clock: Clock,
        val scope: TestScope
    ) {
        val service = FakeCoachService()
        val conversation = FakeConversationRepository()
        val mistakes = FakeMistakeRepository(aggregates)
        val vocabulary = FakeVocabularyRepository()
        val usage = FakeUsageRepository()
        val progress = FakeProgressRepository()
        val profile = FakeProfileRepository()
        val contextWindowBuilder = ContextWindowBuilder(PromptBuilder())

        val useCase = SendMessageUseCase(
            service = service,
            conversationRepository = conversation,
            mistakeRepository = mistakes,
            vocabularyRepository = vocabulary,
            usageRepository = usage,
            progressRepository = progress,
            profileRepository = profile,
            getWeakAreas = GetWeakAreasUseCase(mistakes, clock),
            contextWindowBuilder = contextWindowBuilder,
            applicationScope = scope
        )

        suspend fun newSession(mode: PracticeMode = PracticeMode.DAILY_CONVERSATION): Long =
            conversation.startSession(mode, null)
    }

    @Test
    fun `a successful turn persists the sentence, mistakes, vocabulary, usage and progress`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()
        harness.service.response = coachResponse(
            vocabulary = listOf(VocabularyItem("root cause", "the underlying reason", "We found the root cause."))
        )

        val result = harness.useCase(
            SendMessageUseCase.Params(sessionId = sessionId, message = "I go office.")
        )

        assertTrue(result is CoachResult.Success)
        assertEquals(1, harness.mistakes.recorded.size)
        assertEquals(1, harness.vocabulary.recorded.size)
        assertEquals(1, harness.usage.recorded.size)
        assertEquals(1, harness.progress.sentences.size)
        assertEquals(3, harness.progress.sentences.single().wordCount)
        assertTrue(harness.progress.sentences.single().hadMistake)
    }

    @Test
    fun `the coach follow-up question is stored as its own turn`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()

        harness.useCase(SendMessageUseCase.Params(sessionId, "I go office."))

        assertEquals(
            listOf(Speaker.USER, Speaker.COACH),
            harness.conversation.messages.map { it.speaker }
        )
        assertEquals("What time do you start?", harness.conversation.messages.last().text)
    }

    @Test
    fun `a blank follow-up question does not create an empty coach turn`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()
        harness.service.response = coachResponse(nextQuestion = "")

        harness.useCase(SendMessageUseCase.Params(sessionId, "I go office."))

        assertEquals(listOf(Speaker.USER), harness.conversation.messages.map { it.speaker })
    }

    @Test
    fun `a failed call writes nothing at all`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()
        harness.service.failWith = CoachError(CoachError.Kind.NETWORK)

        val result = harness.useCase(SendMessageUseCase.Params(sessionId, "I go office."))

        assertTrue(result is CoachResult.Failure)
        assertTrue("no orphan message rows", harness.conversation.messages.isEmpty())
        assertTrue(harness.mistakes.recorded.isEmpty())
        assertTrue(harness.progress.sentences.isEmpty())
        assertTrue(harness.usage.recorded.isEmpty())
    }

    @Test
    fun `an unknown session fails without calling the coach`() = runTest {
        val harness = Harness(clock = clock, scope = this)

        val result = harness.useCase(SendMessageUseCase.Params(sessionId = 999L, message = "Hello."))

        assertTrue(result is CoachResult.Failure)
        assertTrue(harness.service.sentMessages.isEmpty())
    }

    @Test
    fun `the coach receives the user's weak areas so corrections stay personalised`() = runTest {
        val harness = Harness(
            aggregates = listOf(
                MistakeAggregate(MistakeCategory.TENSE, 37, 12, 5, 5),
                MistakeAggregate(MistakeCategory.ARTICLE, 28, 9, 4, 4)
            ),
            clock = clock,
            scope = this
        )
        val sessionId = harness.newSession()

        harness.useCase(SendMessageUseCase.Params(sessionId, "I go office."))

        val context = harness.service.receivedContexts.single()
        assertEquals(
            listOf(MistakeCategory.TENSE, MistakeCategory.ARTICLE),
            context.weakAreas.map { it.category }
        )
    }

    @Test
    fun `history is not compacted while the conversation is short`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()

        repeat(3) { harness.useCase(SendMessageUseCase.Params(sessionId, "I go office.")) }
        runCurrent()

        assertEquals(0, harness.service.summarizeCallCount)
    }

    @Test
    fun `history is compacted once the turn threshold is crossed, keeping recent turns verbatim`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()

        // Each call adds two turns (user + coach follow-up), so six calls make twelve turns.
        repeat(6) { harness.useCase(SendMessageUseCase.Params(sessionId, "I go office.")) }
        runCurrent()

        assertEquals(1, harness.service.summarizeCallCount)
        assertEquals(
            "must summarise everything except the recent window",
            12 - ContextWindowBuilder.MAX_RECENT_TURNS,
            harness.service.summarizedTurnBatches.single().size
        )
        assertEquals("Summary of earlier turns.", harness.conversation.sessions.getValue(sessionId).summary)
    }

    @Test
    fun `the stored summary is sent on the next turn instead of the old messages`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()

        repeat(6) { harness.useCase(SendMessageUseCase.Params(sessionId, "I go office.")) }
        runCurrent()
        harness.useCase(SendMessageUseCase.Params(sessionId, "One more sentence."))

        val lastContext = harness.service.receivedContexts.last()
        assertEquals("Summary of earlier turns.", lastContext.conversationSummary)
        assertTrue(lastContext.recentTurns.size <= ContextWindowBuilder.MAX_RECENT_TURNS)
    }

    @Test
    fun `a retry is flagged to the coach and linked to the original message`() = runTest {
        val harness = Harness(clock = clock, scope = this)
        val sessionId = harness.newSession()
        harness.useCase(SendMessageUseCase.Params(sessionId, "I go office."))
        val originalId = harness.conversation.messages.first { it.speaker == Speaker.USER }.id

        harness.useCase(
            SendMessageUseCase.Params(
                sessionId = sessionId,
                message = "I go to the office.",
                isRetry = true,
                retryOfMessageId = originalId
            )
        )

        assertTrue(harness.service.receivedContexts.last().isRetry)
        assertEquals(
            originalId,
            harness.conversation.messages.last { it.speaker == Speaker.USER }.retryOfMessageId
        )
    }
}
