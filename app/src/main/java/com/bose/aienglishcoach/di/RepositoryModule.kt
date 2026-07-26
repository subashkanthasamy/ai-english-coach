package com.bose.aienglishcoach.di

import com.bose.aienglishcoach.data.repository.ConversationRepositoryImpl
import com.bose.aienglishcoach.data.repository.MistakeRepositoryImpl
import com.bose.aienglishcoach.data.repository.ProfileRepositoryImpl
import com.bose.aienglishcoach.data.repository.ProgressRepositoryImpl
import com.bose.aienglishcoach.data.repository.UsageRepositoryImpl
import com.bose.aienglishcoach.data.repository.VocabularyRepositoryImpl
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.UsageRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindProfileRepository(impl: ProfileRepositoryImpl): ProfileRepository

    @Binds
    @Singleton
    abstract fun bindConversationRepository(impl: ConversationRepositoryImpl): ConversationRepository

    @Binds
    @Singleton
    abstract fun bindMistakeRepository(impl: MistakeRepositoryImpl): MistakeRepository

    @Binds
    @Singleton
    abstract fun bindVocabularyRepository(impl: VocabularyRepositoryImpl): VocabularyRepository

    @Binds
    @Singleton
    abstract fun bindProgressRepository(impl: ProgressRepositoryImpl): ProgressRepository

    @Binds
    @Singleton
    abstract fun bindUsageRepository(impl: UsageRepositoryImpl): UsageRepository
}
