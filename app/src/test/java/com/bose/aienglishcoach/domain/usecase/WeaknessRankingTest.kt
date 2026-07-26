package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.MistakeCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WeaknessRankingTest {

    private fun aggregate(
        category: MistakeCategory,
        total: Int,
        recent: Int = 0,
        distinct: Int = 1,
        unmastered: Int = 1
    ) = MistakeAggregate(category, total, recent, distinct, unmastered)

    @Test
    fun `ranks the plan section 11 example in the documented order`() {
        val ranked = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.WORD_ORDER, total = 6, recent = 1),
                aggregate(MistakeCategory.TENSE, total = 37, recent = 12),
                aggregate(MistakeCategory.PREPOSITION, total = 19, recent = 5),
                aggregate(MistakeCategory.ARTICLE, total = 28, recent = 9),
                aggregate(MistakeCategory.SUBJECT_VERB_AGREEMENT, total = 11, recent = 2)
            )
        )

        assertEquals(
            listOf(
                MistakeCategory.TENSE,
                MistakeCategory.ARTICLE,
                MistakeCategory.PREPOSITION,
                MistakeCategory.SUBJECT_VERB_AGREEMENT,
                MistakeCategory.WORD_ORDER
            ),
            ranked.map { it.category }
        )
    }

    @Test
    fun `recent mistakes outweigh a longer stale history`() {
        val ranked = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.ARTICLE, total = 30, recent = 0),
                aggregate(MistakeCategory.TENSE, total = 12, recent = 10)
            )
        )

        assertEquals(MistakeCategory.TENSE, ranked.first().category)
    }

    @Test
    fun `a category is mastered only when nothing is outstanding and nothing recurred`() {
        val ranked = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.PLURAL, total = 5, recent = 0, unmastered = 0),
                aggregate(MistakeCategory.PRONOUN, total = 5, recent = 0, unmastered = 2),
                // Recurred recently, so it cannot be mastered even with every row flagged.
                aggregate(MistakeCategory.AUXILIARY, total = 5, recent = 3, unmastered = 0)
            )
        )

        assertTrue(ranked.single { it.category == MistakeCategory.PLURAL }.isMastered)
        assertFalse(ranked.single { it.category == MistakeCategory.PRONOUN }.isMastered)
        assertFalse(ranked.single { it.category == MistakeCategory.AUXILIARY }.isMastered)
    }

    @Test
    fun `mastered categories sink below active ones regardless of totals`() {
        val ranked = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.ARTICLE, total = 99, recent = 0, unmastered = 0),
                aggregate(MistakeCategory.TENSE, total = 3, recent = 1)
            )
        )

        assertEquals(MistakeCategory.TENSE, ranked.first().category)
        assertTrue(ranked.last().isMastered)
    }

    @Test
    fun `categories with no occurrences are dropped entirely`() {
        val ranked = WeaknessRanking.rank(listOf(aggregate(MistakeCategory.OTHER, total = 0)))
        assertTrue(ranked.isEmpty())
    }

    @Test
    fun `recommendation needs a big enough sample and an unmastered category`() {
        assertNull(
            "one-off slips are not a weakness",
            WeaknessRanking.topRecommendable(
                WeaknessRanking.rank(listOf(aggregate(MistakeCategory.TENSE, total = 1, recent = 1)))
            )
        )

        assertNull(
            "a fully mastered history has nothing to recommend",
            WeaknessRanking.topRecommendable(
                WeaknessRanking.rank(
                    listOf(aggregate(MistakeCategory.TENSE, total = 9, recent = 0, unmastered = 0))
                )
            )
        )

        val recommended = WeaknessRanking.topRecommendable(
            WeaknessRanking.rank(
                listOf(
                    aggregate(MistakeCategory.TENSE, total = 12, recent = 4),
                    aggregate(MistakeCategory.ARTICLE, total = 2, recent = 1)
                )
            )
        )
        assertEquals(MistakeCategory.TENSE, recommended?.category)
    }

    @Test
    fun `ordering is deterministic when scores tie`() {
        val first = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.PRONOUN, total = 4, recent = 1),
                aggregate(MistakeCategory.ARTICLE, total = 4, recent = 1)
            )
        )
        val second = WeaknessRanking.rank(
            listOf(
                aggregate(MistakeCategory.ARTICLE, total = 4, recent = 1),
                aggregate(MistakeCategory.PRONOUN, total = 4, recent = 1)
            )
        )

        assertEquals(first.map { it.category }, second.map { it.category })
    }
}
