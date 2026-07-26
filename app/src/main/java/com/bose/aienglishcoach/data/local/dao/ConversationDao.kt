package com.bose.aienglishcoach.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.bose.aienglishcoach.data.local.entity.ConversationSessionEntity
import com.bose.aienglishcoach.data.local.entity.MessageEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ConversationDao {

    @Insert
    suspend fun insertSession(session: ConversationSessionEntity): Long

    @Query("SELECT * FROM conversation_sessions WHERE id = :sessionId")
    suspend fun getSession(sessionId: Long): ConversationSessionEntity?

    @Query("SELECT * FROM conversation_sessions WHERE id = :sessionId")
    fun observeSession(sessionId: Long): Flow<ConversationSessionEntity?>

    @Query("SELECT * FROM conversation_sessions ORDER BY startedAt DESC")
    fun observeSessions(): Flow<List<ConversationSessionEntity>>

    @Query(
        """
        UPDATE conversation_sessions
        SET endedAt = :endedAt, durationSeconds = :durationSeconds
        WHERE id = :sessionId
        """
    )
    suspend fun finishSession(sessionId: Long, endedAt: Long, durationSeconds: Int)

    @Query(
        """
        UPDATE conversation_sessions
        SET summary = :summary, summarizedTurnCount = :summarizedTurnCount
        WHERE id = :sessionId
        """
    )
    suspend fun updateSummary(sessionId: Long, summary: String, summarizedTurnCount: Int)

    @Query("UPDATE conversation_sessions SET standupSummary = :summary WHERE id = :sessionId")
    suspend fun updateStandupSummary(sessionId: Long, summary: String)

    @Query(
        """
        UPDATE conversation_sessions
        SET turnCount = turnCount + :turns, mistakeCount = mistakeCount + :mistakes
        WHERE id = :sessionId
        """
    )
    suspend fun addCounts(sessionId: Long, turns: Int, mistakes: Int)

    @Insert
    suspend fun insertMessage(message: MessageEntity): Long

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY id ASC")
    fun observeMessages(sessionId: Long): Flow<List<MessageEntity>>

    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY id ASC")
    suspend fun getMessages(sessionId: Long): List<MessageEntity>

    /** Newest-first so SQL can LIMIT; callers reverse it back into reading order. */
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY id DESC LIMIT :limit")
    suspend fun getRecentMessages(sessionId: Long, limit: Int): List<MessageEntity>

    @Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
    suspend fun countMessages(sessionId: Long): Int

    /** Backs the mistakes-over-time chart, which needs per-occurrence categories by day. */
    @Query(
        """
        SELECT * FROM messages
        WHERE speaker = 'USER' AND createdAt >= :since
        ORDER BY createdAt ASC
        """
    )
    fun observeUserMessagesSince(since: Long): Flow<List<MessageEntity>>

    @Query("DELETE FROM conversation_sessions")
    suspend fun clearSessions()
}
