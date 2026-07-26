package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.AiUsageDao
import com.bose.aienglishcoach.data.local.entity.AiUsageEntity
import com.bose.aienglishcoach.domain.model.TokenUsage
import com.bose.aienglishcoach.domain.model.TokenUsageTotals
import com.bose.aienglishcoach.domain.repository.UsageRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UsageRepositoryImpl @Inject constructor(
    private val dao: AiUsageDao,
    private val clock: Clock
) : UsageRepository {

    override suspend fun record(sessionId: Long?, usage: TokenUsage) {
        dao.insert(
            AiUsageEntity(
                requestId = UUID.randomUUID().toString(),
                sessionId = sessionId,
                model = usage.model,
                inputTokens = usage.inputTokens,
                outputTokens = usage.outputTokens,
                totalTokens = usage.totalTokens,
                createdAt = clock.millis()
            )
        )
    }

    override fun observeTotals(): Flow<TokenUsageTotals> = dao.observeTotals().map {
        TokenUsageTotals(
            requests = it.requests,
            inputTokens = it.inputTokens,
            outputTokens = it.outputTokens,
            totalTokens = it.totalTokens
        )
    }

    override suspend fun clearAll() = dao.clear()
}
