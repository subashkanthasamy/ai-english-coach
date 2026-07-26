package com.bose.aienglishcoach.presentation.navigation

import kotlinx.serialization.Serializable

/** Type-safe Navigation Compose destinations. */
@Serializable
object OnboardingRoute

@Serializable
object HomeRoute

@Serializable
object PracticeRoute

@Serializable
data class ConversationRoute(
    val modeId: String,
    val targetCategory: String? = null
)

@Serializable
object MistakesRoute

@Serializable
object ProgressRoute

@Serializable
object HistoryRoute

@Serializable
data class SessionDetailRoute(val sessionId: Long)

@Serializable
object VocabularyRoute

@Serializable
object SettingsRoute
