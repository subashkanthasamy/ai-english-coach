package com.bose.aienglishcoach.data.prompt

import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.Speaker
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Builds the request message list per plan section 13:
 *
 *     system prompt + profile + weakness summary + conversation summary
 *       + last N messages + current message
 *
 * The whole point is that cost stays flat as a session grows: old turns are replaced by a
 * one-paragraph summary instead of being resent forever.
 */
@Singleton
class ContextWindowBuilder @Inject constructor(
    private val promptBuilder: PromptBuilder
) {

    fun build(message: String, context: ConversationContext): List<PromptMessage> = buildList {
        add(PromptMessage(PromptRole.SYSTEM, promptBuilder.buildSystemPrompt(context)))

        context.conversationSummary
            ?.takeIf { it.isNotBlank() }
            ?.let {
                add(
                    PromptMessage(
                        PromptRole.SYSTEM,
                        "CONVERSATION SO FAR (summary of earlier turns)\n$it"
                    )
                )
            }

        context.recentTurns
            .takeLast(MAX_RECENT_TURNS)
            .forEach { turn ->
                val role = when (turn.speaker) {
                    Speaker.COACH -> PromptRole.ASSISTANT
                    Speaker.USER -> PromptRole.USER
                }
                add(PromptMessage(role, turn.text))
            }

        add(PromptMessage(PromptRole.USER, message))
    }

    /**
     * True when enough un-summarised turns have accumulated to be worth one compaction call.
     *
     * @param totalTurns every turn the session has ever had.
     * @param summarizedTurnCount how many leading turns are already covered by the stored summary.
     */
    fun shouldSummarize(totalTurns: Int, summarizedTurnCount: Int): Boolean =
        (totalTurns - summarizedTurnCount) >= SUMMARIZE_THRESHOLD

    /**
     * How many leading turns to fold into the summary, leaving [MAX_RECENT_TURNS] verbatim
     * so the conversation still reads continuously.
     */
    fun turnsToSummarize(totalTurns: Int): Int = (totalTurns - MAX_RECENT_TURNS).coerceAtLeast(0)

    companion object {
        /** Plan section 13 says "last 4-8 messages"; 8 keeps replies coherent. */
        const val MAX_RECENT_TURNS = 8

        /** Compact once there are this many un-summarised turns. */
        const val SUMMARIZE_THRESHOLD = 12
    }
}
