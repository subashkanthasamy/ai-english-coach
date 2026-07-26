package com.bose.aienglishcoach.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.presentation.conversation.ConversationScreen
import com.bose.aienglishcoach.presentation.history.HistoryScreen
import com.bose.aienglishcoach.presentation.history.SessionDetailScreen
import com.bose.aienglishcoach.presentation.home.HomeScreen
import com.bose.aienglishcoach.presentation.mistakes.MistakesScreen
import com.bose.aienglishcoach.presentation.onboarding.OnboardingScreen
import com.bose.aienglishcoach.presentation.practice.PracticeScreen
import com.bose.aienglishcoach.presentation.progress.ProgressScreen
import com.bose.aienglishcoach.presentation.settings.SettingsScreen
import com.bose.aienglishcoach.presentation.vocabulary.VocabularyScreen

@Composable
fun AppNavHost(
    startAtOnboarding: Boolean,
    navController: NavHostController = rememberNavController()
) {
    fun openConversation(mode: PracticeMode, category: MistakeCategory? = null) {
        navController.navigate(
            ConversationRoute(modeId = mode.name, targetCategory = category?.name)
        )
    }

    NavHost(
        navController = navController,
        startDestination = if (startAtOnboarding) OnboardingRoute else HomeRoute
    ) {
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(HomeRoute) {
                        popUpTo(OnboardingRoute) { inclusive = true }
                    }
                }
            )
        }

        composable<HomeRoute> {
            HomeScreen(
                onStartConversation = { mode -> openConversation(mode) },
                onStartDrill = { category ->
                    openConversation(PracticeMode.WEAK_AREA_DRILL, category)
                },
                onOpenPractice = { navController.navigate(PracticeRoute) },
                onOpenMistakes = { navController.navigate(MistakesRoute) },
                onOpenVocabulary = { navController.navigate(VocabularyRoute) },
                onOpenProgress = { navController.navigate(ProgressRoute) },
                onOpenHistory = { navController.navigate(HistoryRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) }
            )
        }

        composable<PracticeRoute> {
            PracticeScreen(
                onNavigateBack = navController::popBackStack,
                onStartMode = { mode -> openConversation(mode) },
                onStartDrill = { category ->
                    openConversation(PracticeMode.WEAK_AREA_DRILL, category)
                }
            )
        }

        composable<ConversationRoute> {
            ConversationScreen(onNavigateBack = navController::popBackStack)
        }

        composable<MistakesRoute> {
            MistakesScreen(
                onNavigateBack = navController::popBackStack,
                onStartDrill = { category ->
                    openConversation(PracticeMode.WEAK_AREA_DRILL, category)
                }
            )
        }

        composable<VocabularyRoute> {
            VocabularyScreen(onNavigateBack = navController::popBackStack)
        }

        composable<ProgressRoute> {
            ProgressScreen(onNavigateBack = navController::popBackStack)
        }

        composable<HistoryRoute> {
            HistoryScreen(
                onNavigateBack = navController::popBackStack,
                onOpenSession = { sessionId -> navController.navigate(SessionDetailRoute(sessionId)) }
            )
        }

        composable<SessionDetailRoute> {
            SessionDetailScreen(onNavigateBack = navController::popBackStack)
        }

        composable<SettingsRoute> {
            SettingsScreen(onNavigateBack = navController::popBackStack)
        }
    }
}
