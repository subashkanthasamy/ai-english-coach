package com.bose.aienglishcoach.data.remote.openai

import com.bose.aienglishcoach.data.remote.dto.ChatCompletionRequest
import com.bose.aienglishcoach.data.remote.dto.ChatCompletionResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin transport over the OpenAI chat-completions endpoint. Errors are surfaced as Ktor
 * exceptions and translated into [com.bose.aienglishcoach.domain.model.CoachError] by
 * [OpenAIEnglishCoachService], keeping HTTP concerns out of the domain.
 */
@Singleton
class OpenAIApi @Inject constructor(
    private val client: HttpClient
) {
    suspend fun createChatCompletion(request: ChatCompletionRequest): ChatCompletionResponse =
        client.post(CHAT_COMPLETIONS_URL) { setBody(request) }.body()

    private companion object {
        const val CHAT_COMPLETIONS_URL = "https://api.openai.com/v1/chat/completions"
    }
}
