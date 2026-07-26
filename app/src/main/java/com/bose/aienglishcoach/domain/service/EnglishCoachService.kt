package com.bose.aienglishcoach.domain.service

import com.bose.aienglishcoach.domain.model.CoachReply
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationTurn

/**
 * The single seam between the app and whatever produces coaching.
 *
 * Today it is backed by OpenAI directly (personal build) or by a canned mock when no API
 * key is configured. When the public version moves the key server-side, only the binding in
 * `ServiceModule` changes — no ViewModel, screen or use case is aware of the difference.
 */
interface EnglishCoachService {

    suspend fun sendMessage(
        message: String,
        context: ConversationContext
    ): CoachResult<CoachReply>

    /**
     * Compresses old turns into a paragraph so they can stop being sent on every request
     * (plan section 13). Returns the summary text.
     */
    suspend fun summarize(
        turns: List<ConversationTurn>,
        previousSummary: String?
    ): CoachResult<String>

    /**
     * Combines a stand-up's three answers into one polished paragraph (plan section 12).
     */
    suspend fun buildStandupSummary(
        answers: List<String>
    ): CoachResult<String>

    /** True when this implementation is talking to a real model rather than canned data. */
    val isLive: Boolean
}
