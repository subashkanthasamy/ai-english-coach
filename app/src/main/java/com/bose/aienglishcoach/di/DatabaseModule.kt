package com.bose.aienglishcoach.di

import android.content.Context
import androidx.room.Room
import com.bose.aienglishcoach.data.local.dao.AiUsageDao
import com.bose.aienglishcoach.data.local.dao.ConversationDao
import com.bose.aienglishcoach.data.local.dao.DailyProgressDao
import com.bose.aienglishcoach.data.local.dao.MistakeDao
import com.bose.aienglishcoach.data.local.dao.UserProfileDao
import com.bose.aienglishcoach.data.local.dao.VocabularyDao
import com.bose.aienglishcoach.data.local.database.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
        Room.databaseBuilder(context, AppDatabase::class.java, AppDatabase.NAME).build()

    @Provides
    fun provideUserProfileDao(db: AppDatabase): UserProfileDao = db.userProfileDao()

    @Provides
    fun provideConversationDao(db: AppDatabase): ConversationDao = db.conversationDao()

    @Provides
    fun provideMistakeDao(db: AppDatabase): MistakeDao = db.mistakeDao()

    @Provides
    fun provideVocabularyDao(db: AppDatabase): VocabularyDao = db.vocabularyDao()

    @Provides
    fun provideDailyProgressDao(db: AppDatabase): DailyProgressDao = db.dailyProgressDao()

    @Provides
    fun provideAiUsageDao(db: AppDatabase): AiUsageDao = db.aiUsageDao()

    /** Injected rather than called statically so streak and mastery logic is testable. */
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()

    /**
     * For work that must outlive the screen that triggered it — notably history compaction,
     * which fires after the reply has already been handed back to the UI.
     */
    @Provides
    @Singleton
    @ApplicationScope
    fun provideApplicationScope(): CoroutineScope =
        CoroutineScope(SupervisorJob() + Dispatchers.IO)
}
