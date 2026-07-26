package com.bose.aienglishcoach.data.remote.openai

import com.bose.aienglishcoach.data.prompt.ContextWindowBuilder
import com.bose.aienglishcoach.data.prompt.PromptBuilder
import com.bose.aienglishcoach.data.prompt.PromptMessage
import com.bose.aienglishcoach.data.prompt.PromptRole
import com.bose.aienglishcoach.data.remote.dto.ChatCompletionRequest
import com.bose.aienglishcoach.data.remote.dto.ChatCompletionResponse
import com.bose.aienglishcoach.data.remote.dto.ChatMessageDto
import com.bose.aienglishcoach.data.remote.dto.CoachResponseDto
import com.bose.aienglishcoach.data.remote.dto.JsonSchemaDto
import com.bose.aienglishcoach.data.remote.dto.ResponseFormatDto
import com.bose.aienglishcoach.di.OpenAiModelName
import com.bose.aienglishcoach.domain.model.CoachError
import com.bose.aienglishcoach.domain.model.CoachReply
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationContext
import com.bose.aienglishcoach.domain.model.ConversationTurn
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.TokenUsage
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import io.ktor.client.plugins.ClientRequestException
import io.ktor.client.plugins.HttpRequestTimeoutException
import io.ktor.client.plugins.ServerResponseException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OpenAIEnglishCoachService @Inject constructor(
    private val api: OpenAIApi,
    private val promptBuilder: PromptBuilder,
    private val contextWindowBuilder: ContextWindowBuilder,
    private val json: Json,
    @OpenAiModelName private val model: String
) : EnglishCoachService {

    override val isLive: Boolean = true

    override suspend fun sendMessage(
        message: String,
        context: ConversationContext
    ): CoachResult<CoachReply> = safeCall {
        val response = api.createChatCompletion(
            ChatCompletionRequest(
                model = model,
                messages = contextWindowBuilder.build(message, context).toWire(),
                temperature = CORRECTION_TEMPERATURE,
                maxCompletionTokens = MAX_COMPLETION_TOKENS,
                responseFormat = ResponseFormatDto(
                    type = "json_schema",
                    jsonSchema = JsonSchemaDto(
                        name = CoachResponseSchema.NAME,
                        strict = true,
                        schema = CoachResponseSchema.schema
                    )
                )
            )
        )

        val content = response.firstContent
            ?: return CoachResult.Failure(CoachError(CoachError.Kind.MALFORMED_RESPONSE, "empty choices"))

        val dto = json.decodeFromString<CoachResponseDto>(content)
        CoachResult.Success(
            CoachReply(
                response = dto.toDomain(userMessage = message),
                usage = response.toTokenUsage()
            )
        )
    }

    override suspend fun summarize(
        turns: List<ConversationTurn>,
        previousSummary: String?
    ): CoachResult<String> = safeCall {
        val transcript = turns.joinToString("\n") { turn ->
            val who = if (turn.speaker == Speaker.COACH) "Coach" else "User"
            "$who: ${turn.text}"
        }
        val response = api.createChatCompletion(
            ChatCompletionRequest(
                model = model,
                messages = listOf(
                    ChatMessageDto("system", promptBuilder.buildSummaryPrompt(previousSummary)),
                    ChatMessageDto("user", transcript)
                ),
                temperature = SUMMARY_TEMPERATURE,
                maxCompletionTokens = MAX_SUMMARY_TOKENS
            )
        )
        val text = response.firstContent?.trim()
        if (text.isNullOrBlank()) {
            CoachResult.Failure(CoachError(CoachError.Kind.MALFORMED_RESPONSE, "empty summary"))
        } else {
            CoachResult.Success(text)
        }
    }

    override suspend fun buildStandupSummary(answers: List<String>): CoachResult<String> = safeCall {
        val response = api.createChatCompletion(
            ChatCompletionRequest(
                model = model,
                messages = listOf(
                    ChatMessageDto("system", promptBuilder.buildStandupSummaryPrompt()),
                    ChatMessageDto(
                        "user",
                        answers.mapIndexed { index, answer ->
                            "${STANDUP_LABELS.getOrElse(index) { "Answer" }}: $answer"
                        }.joinToString("\n")
                    )
                ),
                temperature = SUMMARY_TEMPERATURE,
                maxCompletionTokens = MAX_SUMMARY_TOKENS
            )
        )
        val text = response.firstContent?.trim()
        if (text.isNullOrBlank()) {
            CoachResult.Failure(CoachError(CoachError.Kind.MALFORMED_RESPONSE, "empty stand-up summary"))
        } else {
            CoachResult.Success(text)
        }
    }

    private fun List<PromptMessage>.toWire(): List<ChatMessageDto> = map {
        ChatMessageDto(role = it.role.wireValue, content = it.content)
    }

    private fun ChatCompletionResponse.toTokenUsage(): TokenUsage? = usage?.let {
        TokenUsage(
            model = model ?: this@OpenAIEnglishCoachService.model,
            inputTokens = it.promptTokens,
            outputTokens = it.completionTokens
        )
    }

    /**
     * Maps transport failures onto the domain error taxonomy. A 401 means the key is wrong,
     * which is a very different user-facing message from "you're offline", so they are
     * distinguished rather than collapsed into a generic failure.
     */
    private inline fun <T> safeCall(block: () -> CoachResult<T>): CoachResult<T> = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (e: ClientRequestException) {
        val kind = when (e.response.status) {
            HttpStatusCode.Unauthorized, HttpStatusCode.Forbidden -> CoachError.Kind.AUTH
            HttpStatusCode.TooManyRequests -> CoachError.Kind.RATE_LIMIT
            else -> CoachError.Kind.UNKNOWN
        }
        CoachResult.Failure(CoachError(kind, "${e.response.status}"))
    } catch (e: ServerResponseException) {
        CoachResult.Failure(CoachError(CoachError.Kind.NETWORK, "${e.response.status}"))
    } catch (e: HttpRequestTimeoutException) {
        CoachResult.Failure(CoachError(CoachError.Kind.NETWORK, e.message))
    } catch (e: IOException) {
        CoachResult.Failure(CoachError(CoachError.Kind.NETWORK, e.message))
    } catch (e: SerializationException) {
        CoachResult.Failure(CoachError(CoachError.Kind.MALFORMED_RESPONSE, e.message))
    } catch (e: Exception) {
        CoachResult.Failure(CoachError(CoachError.Kind.UNKNOWN, e.message))
    }

    private companion object {
        const val CORRECTION_TEMPERATURE = 0.3
        const val SUMMARY_TEMPERATURE = 0.2
        const val MAX_COMPLETION_TOKENS = 900
        const val MAX_SUMMARY_TOKENS = 400
        val STANDUP_LABELS = listOf("Yesterday", "Today", "Blockers")
    }
}
