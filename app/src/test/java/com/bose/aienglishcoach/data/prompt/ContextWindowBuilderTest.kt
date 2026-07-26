package com.bose.aienglishcoach.data.prompt

import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.UserProfile
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContextWindowBuilderTest {

    private val builder = ContextWindowBuilder(PromptBuilder())

    private fun turns(count: Int): List<ConversationTurn> = (1..count).map { index ->
        ConversationTurn(
            speaker = if (index % 2 == 0) Speaker.USER else Speaker.COACH,
            text = "turn $index"
        )
    }

    private fun context(
        turns: List<ConversationTurn> = emptyList(),
        summary: String? = null
    ) = ConversationContext(
        profile = UserProfile(),
        mode = PracticeMode.DAILY_CONVERSATION,
        conversationSummary = summary,
        recentTurns = turns
    )

    @Test
    fun `a first message is just the system prompt plus the message`() {
        val messages = builder.build("Hello.", context())

        assertEquals(2, messages.size)
        assertEquals(PromptRole.SYSTEM, messages.first().role)
        assertEquals(PromptRole.USER, messages.last().role)
        assertEquals("Hello.", messages.last().content)
    }

    @Test
    fun `never sends more than MAX_RECENT_TURNS history messages`() {
        val messages = builder.build("Current message.", context(turns = turns(40)))

        val historyCount = messages.count { it.role != PromptRole.SYSTEM } - 1
        assertEquals(ContextWindowBuilder.MAX_RECENT_TURNS, historyCount)
    }

    @Test
    fun `keeps the most recent turns, not the oldest`() {
        val messages = builder.build("Current message.", context(turns = turns(40)))
        val history = messages.filter { it.role != PromptRole.SYSTEM }.dropLast(1)

        assertEquals("turn 33", history.first().content)
        assertEquals("turn 40", history.last().content)
        assertFalse(history.any { it.content == "turn 1" })
    }

    @Test
    fun `maps speakers onto assistant and user roles`() {
        val messages = builder.build(
            "Current.",
            context(
                turns = listOf(
                    ConversationTurn(Speaker.COACH, "What did you do?"),
                    ConversationTurn(Speaker.USER, "I go to office.")
                )
            )
        )

        val history = messages.filter { it.role != PromptRole.SYSTEM }
        assertEquals(PromptRole.ASSISTANT, history[0].role)
        assertEquals(PromptRole.USER, history[1].role)
    }

    @Test
    fun `includes the stored summary as its own system block`() {
        val messages = builder.build(
            "Current.",
            context(turns = turns(20), summary = "The user is a QA engineer in Chennai.")
        )

        val systemBlocks = messages.filter { it.role == PromptRole.SYSTEM }
        assertEquals(2, systemBlocks.size)
        assertTrue(systemBlocks[1].content.contains("The user is a QA engineer in Chennai."))
    }

    @Test
    fun `blank summary does not add an empty block`() {
        val messages = builder.build("Current.", context(summary = "   "))
        assertEquals(1, messages.count { it.role == PromptRole.SYSTEM })
    }

    @Test
    fun `summarisation triggers only once the threshold of new turns accumulates`() {
        assertFalse(builder.shouldSummarize(totalTurns = 11, summarizedTurnCount = 0))
        assertTrue(builder.shouldSummarize(totalTurns = 12, summarizedTurnCount = 0))

        // After compacting, the counter resets: 20 turns with 12 already summarised is only
        // 8 new ones, so it must not summarise again immediately.
        assertFalse(builder.shouldSummarize(totalTurns = 20, summarizedTurnCount = 12))
        assertTrue(builder.shouldSummarize(totalTurns = 24, summarizedTurnCount = 12))
    }

    @Test
    fun `summarisation leaves the most recent turns verbatim`() {
        assertEquals(
            12 - ContextWindowBuilder.MAX_RECENT_TURNS,
            builder.turnsToSummarize(totalTurns = 12)
        )
        assertEquals(0, builder.turnsToSummarize(totalTurns = 3))
    }
}
