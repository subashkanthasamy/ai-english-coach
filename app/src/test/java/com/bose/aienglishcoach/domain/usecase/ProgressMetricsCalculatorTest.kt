package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.DailyProgress
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class ProgressMetricsCalculatorTest {

    private fun day(
        offset: Int,
        seconds: Int = 300,
        sentences: Int = 10,
        clean: Int = 7,
        mistakes: Int = 4,
        words: Int = 80
    ) = DailyProgress(
        date = LocalDate.of(2026, 7, 26).minusDays(offset.toLong()),
        practiceSeconds = seconds,
        sessionCount = 1,
        sentenceCount = sentences,
        cleanSentenceCount = clean,
        mistakeCount = mistakes,
        wordCount = words
    )

    @Test
    fun `grammar accuracy is the share of sentences that needed no correction`() {
        val metrics = ProgressMetricsCalculator.compute(
            days = listOf(day(0, sentences = 10, clean = 7), day(1, sentences = 10, clean = 8)),
            vocabularyCount = 0,
            masteredCount = 0
        )

        assertEquals(75, metrics.grammarAccuracyPercent)
        assertEquals(20, metrics.sentencesThisWeek)
    }

    @Test
    fun `an empty week reports zeros rather than dividing by zero`() {
        val metrics = ProgressMetricsCalculator.compute(emptyList(), 0, 0)

        assertEquals(0, metrics.grammarAccuracyPercent)
        assertEquals(0, metrics.sentencesThisWeek)
        assertEquals(0, metrics.averageWordsPerSentence)
        assertEquals(0, metrics.daysPractisedThisWeek)
    }

    @Test
    fun `a day with rows but no sentences does not divide by zero`() {
        val metrics = ProgressMetricsCalculator.compute(
            days = listOf(day(0, sentences = 0, clean = 0, words = 0)),
            vocabularyCount = 3,
            masteredCount = 1
        )

        assertEquals(0, metrics.grammarAccuracyPercent)
        assertEquals(0, metrics.averageWordsPerSentence)
    }

    @Test
    fun `days practised counts only days with recorded practice time`() {
        val metrics = ProgressMetricsCalculator.compute(
            days = listOf(day(0, seconds = 300), day(1, seconds = 0), day(2, seconds = 120)),
            vocabularyCount = 0,
            masteredCount = 0
        )

        assertEquals(2, metrics.daysPractisedThisWeek)
    }

    @Test
    fun `average words per sentence uses totals across the week`() {
        val metrics = ProgressMetricsCalculator.compute(
            days = listOf(day(0, sentences = 4, words = 40), day(1, sentences = 6, words = 60)),
            vocabularyCount = 0,
            masteredCount = 0
        )

        assertEquals(10, metrics.averageWordsPerSentence)
    }

    @Test
    fun `vocabulary and mastered counts pass straight through`() {
        val metrics = ProgressMetricsCalculator.compute(listOf(day(0)), vocabularyCount = 12, masteredCount = 5)

        assertEquals(12, metrics.vocabularyCount)
        assertEquals(5, metrics.masteredCount)
    }
}
