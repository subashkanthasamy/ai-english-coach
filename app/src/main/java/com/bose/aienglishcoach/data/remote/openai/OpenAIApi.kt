package com.bose.aienglishcoach.data.remote.openai

import com.bose.aienglishcoach.data.remote.dto.ChatCompletionRequest
import com.bose.aienglishcoach.data.remote.dto.ChatCompletionResponse
import com.bose.aienglishcoach.di.OpenAiBaseUrl
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Thin transport over an OpenAI-compatible chat-completions endpoint. The base URL comes
 * from `OPENAI_BASE_URL` in local.properties, so the same client talks to api.openai.com
 * or to a local Ollama server (`http://host:11434/v1`) without any code change.
 *
 * Errors are surfaced as Ktor exceptions and translated into
 * [com.bose.aienglishcoach.domain.model.CoachError] by [OpenAIEnglishCoachService],
 * keeping HTTP concerns out of the domain.
 */
@Singleton
class OpenAIApi @Inject constructor(
    private val client: HttpClient,
    @OpenAiBaseUrl baseUrl: String
) {
    private val chatCompletionsUrl = "${baseUrl.trimEnd('/')}/chat/completions"

    suspend fun createChatCompletion(request: ChatCompletionRequest): ChatCompletionResponse =
        client.post(chatCompletionsUrl) { setBody(request) }.body()
}
