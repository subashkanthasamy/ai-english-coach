package com.bose.aienglishcoach.domain.model

import java.time.LocalDate

data class DailyProgress(
    val date: LocalDate,
    val practiceSeconds: Int,
    val sessionCount: Int,
    val sentenceCount: Int,
    val cleanSentenceCount: Int,
    val mistakeCount: Int,
    val wordCount: Int
) {
    val minutes: Int get() = practiceSeconds / 60

    val accuracyPercent: Int
        get() = if (sentenceCount == 0) 0 else (cleanSentenceCount * 100) / sentenceCount
}

/**
 * Deliberately measured, not scored. Every number here is derived from something the user
 * actually did, so "grammar 72%" means "72% of your sentences needed no correction" rather
 * than an opaque points total.
 */
data class ProgressMetrics(
    val grammarAccuracyPercent: Int,
    val sentencesThisWeek: Int,
    val averageWordsPerSentence: Int,
    val daysPractisedThisWeek: Int,
    val vocabularyCount: Int,
    val masteredCount: Int
) {
    companion object {
        val EMPTY = ProgressMetrics(0, 0, 0, 0, 0, 0)
    }
}

/** The plan section 11 recommendation card. */
data class PracticeRecommendation(
    val category: MistakeCategory,
    val recentOccurrences: Int,
    val sessionsConsidered: Int,
    val estimatedMinutes: Int = 5
)

data class HomeDashboard(
    val profile: UserProfile,
    val streakDays: Int,
    val todayMinutes: Int,
    val todaySeconds: Int,
    val metrics: ProgressMetrics,
    val weakAreas: List<WeakArea>,
    val recommendation: PracticeRecommendation?,
    val isCoachLive: Boolean
) {
    val goalMinutes: Int get() = profile.dailyGoalMinutes

    val goalProgressFraction: Float
        get() = if (goalMinutes <= 0) 0f else (todaySeconds.toFloat() / (goalMinutes * 60f)).coerceIn(0f, 1f)

    val isGoalMet: Boolean get() = todaySeconds >= goalMinutes * 60
}
