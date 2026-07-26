package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.MistakeAggregate
import com.bose.aienglishcoach.domain.model.WeakArea

object WeaknessRanking {

    /**
     * Recent mistakes count for more than old ones, otherwise a category the user has
     * genuinely fixed would sit at the top of the list forever purely on history.
     */
    const val RECENT_WEIGHT = 3

    /** Below this the sample is too small to call a "weakness". */
    const val MIN_OCCURRENCES_TO_REPORT = 2

    fun rank(aggregates: List<MistakeAggregate>): List<WeakArea> =
        aggregates
            .filter { it.totalOccurrences > 0 }
            .map { aggregate ->
                WeakArea(
                    category = aggregate.category,
                    totalOccurrences = aggregate.totalOccurrences,
                    recentOccurrences = aggregate.recentOccurrences,
                    // A category counts as mastered only when every distinct slip in it is,
                    // and nothing has recurred inside the recency window.
                    isMastered = aggregate.unmasteredCount == 0 && aggregate.recentOccurrences == 0
                )
            }
            .sortedWith(
                compareBy<WeakArea> { it.isMastered }
                    .thenByDescending { score(it) }
                    .thenByDescending { it.totalOccurrences }
                    .thenBy { it.category.name }
            )

    fun score(area: WeakArea): Int = area.recentOccurrences * RECENT_WEIGHT + area.totalOccurrences

    /** The single category worth recommending a drill for, if any. */
    fun topRecommendable(areas: List<WeakArea>): WeakArea? = areas.firstOrNull {
        !it.isMastered && it.totalOccurrences >= MIN_OCCURRENCES_TO_REPORT
    }
}
