package com.bose.aienglishcoach.data.prompt

enum class PromptRole(val wireValue: String) {
    SYSTEM("system"),
    ASSISTANT("assistant"),
    USER("user")
}

/**
 * Provider-neutral chat message. Keeping the prompt layer free of Ktor/OpenAI types is what
 * lets `PromptBuilderTest` and `ContextWindowBuilderTest` run as plain JVM tests.
 */
data class PromptMessage(
    val role: PromptRole,
    val content: String
)
