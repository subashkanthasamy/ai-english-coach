package com.bose.aienglishcoach.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class ChatMessageDto(
    val role: String,
    val content: String
)

@Serializable
data class ChatCompletionRequest(
    val model: String,
    val messages: List<ChatMessageDto>,
    val temperature: Double? = null,
    @SerialName("max_completion_tokens") val maxCompletionTokens: Int? = null,
    @SerialName("response_format") val responseFormat: ResponseFormatDto? = null
)

@Serializable
data class ResponseFormatDto(
    val type: String,
    @SerialName("json_schema") val jsonSchema: JsonSchemaDto? = null
)

@Serializable
data class JsonSchemaDto(
    val name: String,
    val strict: Boolean,
    val schema: JsonObject
)

@Serializable
data class ChatCompletionResponse(
    val id: String? = null,
    val model: String? = null,
    val choices: List<ChoiceDto> = emptyList(),
    val usage: UsageDto? = null
) {
    val firstContent: String? get() = choices.firstOrNull()?.message?.content
}

@Serializable
data class ChoiceDto(
    val index: Int = 0,
    val message: ChatMessageDto? = null,
    @SerialName("finish_reason") val finishReason: String? = null
)

@Serializable
data class UsageDto(
    @SerialName("prompt_tokens") val promptTokens: Int = 0,
    @SerialName("completion_tokens") val completionTokens: Int = 0,
    @SerialName("total_tokens") val totalTokens: Int = 0
)

@Serializable
data class OpenAiErrorEnvelope(
    val error: OpenAiErrorDto? = null
)

@Serializable
data class OpenAiErrorDto(
    val message: String? = null,
    val type: String? = null,
    val code: String? = null
)
