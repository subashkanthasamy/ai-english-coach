package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.DailyProgress
import com.bose.aienglishcoach.domain.model.ProgressMetrics

object ProgressMetricsCalculator {

    /**
     * Every figure here is a measurement of something the user did, not a score. "Grammar
     * 72%" means 72% of their sentences needed no correction — a number that can be pointed
     * at in the data, which is the difference between progress tracking and a fake dial.
     */
    fun compute(
        days: List<DailyProgress>,
        vocabularyCount: Int,
        masteredCount: Int
    ): ProgressMetrics {
        val sentences = days.sumOf { it.sentenceCount }
        val clean = days.sumOf { it.cleanSentenceCount }
        val words = days.sumOf { it.wordCount }

        return ProgressMetrics(
            grammarAccuracyPercent = if (sentences == 0) 0 else (clean * 100) / sentences,
            sentencesThisWeek = sentences,
            averageWordsPerSentence = if (sentences == 0) 0 else words / sentences,
            daysPractisedThisWeek = days.count { it.practiceSeconds > 0 },
            vocabularyCount = vocabularyCount,
            masteredCount = masteredCount
        )
    }
}
