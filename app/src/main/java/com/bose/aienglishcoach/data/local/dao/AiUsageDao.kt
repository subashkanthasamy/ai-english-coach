package com.bose.aienglishcoach.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.bose.aienglishcoach.data.local.entity.AiUsageEntity
import kotlinx.coroutines.flow.Flow

data class UsageTotals(
    val requests: Int,
    val inputTokens: Int,
    val outputTokens: Int,
    val totalTokens: Int
)

@Dao
interface AiUsageDao {

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(usage: AiUsageEntity)

    @Query(
        """
        SELECT COUNT(*) AS requests,
               COALESCE(SUM(inputTokens), 0) AS inputTokens,
               COALESCE(SUM(outputTokens), 0) AS outputTokens,
               COALESCE(SUM(totalTokens), 0) AS totalTokens
        FROM ai_usage
        """
    )
    fun observeTotals(): Flow<UsageTotals>

    @Query(
        """
        SELECT COUNT(*) AS requests,
               COALESCE(SUM(inputTokens), 0) AS inputTokens,
               COALESCE(SUM(outputTokens), 0) AS outputTokens,
               COALESCE(SUM(totalTokens), 0) AS totalTokens
        FROM ai_usage
        WHERE createdAt >= :since
        """
    )
    fun observeTotalsSince(since: Long): Flow<UsageTotals>

    @Query("DELETE FROM ai_usage")
    suspend fun clear()
}
