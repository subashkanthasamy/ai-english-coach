package com.bose.aienglishcoach.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.bose.aienglishcoach.data.local.entity.VocabularyEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface VocabularyDao {

    @Insert
    suspend fun insert(item: VocabularyEntity): Long

    @Query("SELECT * FROM vocabulary WHERE word = :word COLLATE NOCASE")
    suspend fun findByWord(word: String): VocabularyEntity?

    @Query(
        """
        UPDATE vocabulary
        SET timesSeen = timesSeen + 1, lastSeenAt = :seenAt
        WHERE word = :word COLLATE NOCASE
        """
    )
    suspend fun bumpSeen(word: String, seenAt: Long)

    @Query("SELECT * FROM vocabulary ORDER BY lastSeenAt DESC")
    fun observeAll(): Flow<List<VocabularyEntity>>

    @Query("SELECT COUNT(*) FROM vocabulary")
    fun observeCount(): Flow<Int>

    @Query("DELETE FROM vocabulary")
    suspend fun clear()
}
