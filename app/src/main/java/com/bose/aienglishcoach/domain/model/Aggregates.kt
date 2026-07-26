package com.bose.aienglishcoach.domain.model

/** Per-category mistake totals, the input to weak-area ranking (plan section 11). */
data class MistakeAggregate(
    val category: MistakeCategory,
    val totalOccurrences: Int,
    val recentOccurrences: Int,
    val distinctMistakes: Int,
    val unmasteredCount: Int
)

/** Token ledger totals (plan section 13). */
data class TokenUsageTotals(
    val requests: Int,
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int
) {
    companion object {
        val EMPTY = TokenUsageTotals(0, 0, 0, 0)
    }
}
