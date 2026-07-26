package com.bose.aienglishcoach.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.bose.aienglishcoach.data.local.entity.MistakeEntity
import kotlinx.coroutines.flow.Flow

/** Aggregate row backing the weakness table in plan section 11. */
data class MistakeCategoryAggregate(
    val category: String,
    val total: Int,
    val recent: Int,
    val distinctMistakes: Int,
    val unmasteredCount: Int
)

@Dao
interface MistakeDao {

    @Insert
    suspend fun insert(mistake: MistakeEntity): Long

    @Query("SELECT * FROM mistakes WHERE normalizedKey = :key")
    suspend fun findByKey(key: String): MistakeEntity?

    /**
     * The upsert half of mistake recording: an already-known slip bumps its counter and
     * un-masters itself, because a mistake that just recurred is by definition not mastered.
     */
    @Query(
        """
        UPDATE mistakes
        SET occurrenceCount = occurrenceCount + 1,
            lastOccurredAt = :occurredAt,
            isMastered = 0,
            correctedText = :correctedText,
            explanation = :explanation
        WHERE normalizedKey = :key
        """
    )
    suspend fun bumpOccurrence(
        key: String,
        occurredAt: Long,
        correctedText: String,
        explanation: String
    )

    @Query("SELECT * FROM mistakes ORDER BY lastOccurredAt DESC")
    fun observeAll(): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes WHERE category = :category ORDER BY occurrenceCount DESC")
    fun observeByCategory(category: String): Flow<List<MistakeEntity>>

    @Query("SELECT * FROM mistakes WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getForSession(sessionId: Long): List<MistakeEntity>

    @Query(
        """
        SELECT category,
               SUM(occurrenceCount) AS total,
               SUM(CASE WHEN lastOccurredAt >= :since THEN occurrenceCount ELSE 0 END) AS recent,
               COUNT(*) AS distinctMistakes,
               SUM(CASE WHEN isMastered = 0 THEN 1 ELSE 0 END) AS unmasteredCount
        FROM mistakes
        GROUP BY category
        """
    )
    fun observeAggregates(since: Long): Flow<List<MistakeCategoryAggregate>>

    @Query(
        """
        SELECT category,
               SUM(occurrenceCount) AS total,
               SUM(CASE WHEN lastOccurredAt >= :since THEN occurrenceCount ELSE 0 END) AS recent,
               COUNT(*) AS distinctMistakes,
               SUM(CASE WHEN isMastered = 0 THEN 1 ELSE 0 END) AS unmasteredCount
        FROM mistakes
        GROUP BY category
        """
    )
    suspend fun getAggregates(since: Long): List<MistakeCategoryAggregate>

    /** A slip not seen since [cutoff], after being seen enough times to count, is mastered. */
    @Query(
        """
        UPDATE mistakes
        SET isMastered = 1
        WHERE lastOccurredAt < :cutoff AND occurrenceCount >= :minOccurrences
        """
    )
    suspend fun markStaleAsMastered(cutoff: Long, minOccurrences: Int)

    @Query("UPDATE mistakes SET isMastered = :mastered WHERE id = :id")
    suspend fun setMastered(id: Long, mastered: Boolean)

    @Query("SELECT COUNT(*) FROM mistakes WHERE isMastered = 1")
    fun observeMasteredCount(): Flow<Int>

    @Query("DELETE FROM mistakes")
    suspend fun clear()
}
