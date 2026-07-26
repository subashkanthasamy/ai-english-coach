package com.bose.aienglishcoach.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.bose.aienglishcoach.data.local.entity.DailyProgressEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyProgressDao {

    @Upsert
    suspend fun upsert(progress: DailyProgressEntity)

    @Query("SELECT * FROM daily_progress WHERE date = :date")
    suspend fun get(date: String): DailyProgressEntity?

    @Query("SELECT * FROM daily_progress WHERE date = :date")
    fun observe(date: String): Flow<DailyProgressEntity?>

    @Query("SELECT * FROM daily_progress WHERE date >= :fromDate ORDER BY date ASC")
    fun observeSince(fromDate: String): Flow<List<DailyProgressEntity>>

    @Query("SELECT * FROM daily_progress WHERE date >= :fromDate ORDER BY date ASC")
    suspend fun getSince(fromDate: String): List<DailyProgressEntity>

    /** Newest first, so a streak walk can stop as soon as it finds a gap. */
    @Query("SELECT date FROM daily_progress WHERE practiceSeconds > 0 ORDER BY date DESC")
    fun observePractisedDates(): Flow<List<String>>

    @Query("DELETE FROM daily_progress")
    suspend fun clear()
}
