package com.bose.aienglishcoach.data.local.database

import androidx.room.Database
import androidx.room.RoomDatabase
import com.bose.aienglishcoach.data.local.dao.AiUsageDao
import com.bose.aienglishcoach.data.local.dao.ConversationDao
import com.bose.aienglishcoach.data.local.dao.DailyProgressDao
import com.bose.aienglishcoach.data.local.dao.MistakeDao
import com.bose.aienglishcoach.data.local.dao.UserProfileDao
import com.bose.aienglishcoach.data.local.dao.VocabularyDao
import com.bose.aienglishcoach.data.local.entity.AiUsageEntity
import com.bose.aienglishcoach.data.local.entity.ConversationSessionEntity
import com.bose.aienglishcoach.data.local.entity.DailyProgressEntity
import com.bose.aienglishcoach.data.local.entity.MessageEntity
import com.bose.aienglishcoach.data.local.entity.MistakeEntity
import com.bose.aienglishcoach.data.local.entity.UserProfileEntity
import com.bose.aienglishcoach.data.local.entity.VocabularyEntity

@Database(
    entities = [
        UserProfileEntity::class,
        ConversationSessionEntity::class,
        MessageEntity::class,
        MistakeEntity::class,
        VocabularyEntity::class,
        DailyProgressEntity::class,
        AiUsageEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userProfileDao(): UserProfileDao
    abstract fun conversationDao(): ConversationDao
    abstract fun mistakeDao(): MistakeDao
    abstract fun vocabularyDao(): VocabularyDao
    abstract fun dailyProgressDao(): DailyProgressDao
    abstract fun aiUsageDao(): AiUsageDao

    companion object {
        const val NAME = "english_coach.db"
    }
}
