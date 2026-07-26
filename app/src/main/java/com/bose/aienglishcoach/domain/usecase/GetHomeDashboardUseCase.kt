package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.ConversationSession
import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.model.HomeDashboard
import com.bose.aienglishcoach.domain.model.PracticeRecommendation
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.Clock
import java.time.LocalDate
import javax.inject.Inject

class GetHomeDashboardUseCase @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val progressRepository: ProgressRepository,
    private val conversationRepository: ConversationRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val mistakeRepository: MistakeRepository,
    private val getWeakAreas: GetWeakAreasUseCase,
    private val service: EnglishCoachService,
    private val clock: Clock
) {

    private data class ProgressBundle(
        val today: DailyProgress,
        val week: List<DailyProgress>,
        val streak: Int,
        val sessionsThisWeek: Int
    )

    operator fun invoke(): Flow<HomeDashboard> {
        val weekStart = LocalDate.now(clock).minusDays(WEEK_WINDOW_DAYS - 1L)

        val progress = combine(
            progressRepository.observeToday(),
            progressRepository.observeSince(weekStart),
            progressRepository.observeStreak(),
            conversationRepository.observeSessions()
        ) { today, week, streak, sessions ->
            ProgressBundle(today, week, streak, sessions.countSince(weekStart))
        }

        return combine(
            profileRepository.observeProfile(),
            progress,
            getWeakAreas.observe(),
            vocabularyRepository.observeCount(),
            mistakeRepository.observeMasteredCount()
        ) { profile, bundle, weakAreas, vocabularyCount, masteredCount ->
            val recommendation = WeaknessRanking.topRecommendable(weakAreas)?.let { area ->
                PracticeRecommendation(
                    category = area.category,
                    recentOccurrences = area.recentOccurrences.takeIf { it > 0 } ?: area.totalOccurrences,
                    sessionsConsidered = bundle.sessionsThisWeek
                )
            }

            HomeDashboard(
                profile = profile ?: UserProfile(),
                streakDays = bundle.streak,
                todayMinutes = bundle.today.minutes,
                todaySeconds = bundle.today.practiceSeconds,
                metrics = ProgressMetricsCalculator.compute(
                    days = bundle.week,
                    vocabularyCount = vocabularyCount,
                    masteredCount = masteredCount
                ),
                weakAreas = weakAreas,
                recommendation = recommendation,
                isCoachLive = service.isLive
            )
        }
    }

    private fun List<ConversationSession>.countSince(date: LocalDate): Int {
        val cutoff = date.atStartOfDay(clock.zone).toInstant().toEpochMilli()
        return count { it.startedAt >= cutoff }
    }

    companion object {
        const val WEEK_WINDOW_DAYS = 7L
    }
}
