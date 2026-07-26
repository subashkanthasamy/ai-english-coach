package com.bose.aienglishcoach.di

import com.bose.aienglishcoach.data.remote.mock.MockEnglishCoachService
import com.bose.aienglishcoach.data.remote.openai.OpenAIEnglishCoachService
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Provider
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ServiceModule {

    /**
     * The single switch between the personal OpenAI build and the keyless offline build.
     *
     * `Provider` is used so the OpenAI graph (and its HttpClient) is never instantiated when
     * there is no key. When the public version arrives, this becomes a
     * `BackendEnglishCoachService` and nothing above this line changes.
     */
    @Provides
    @Singleton
    fun provideEnglishCoachService(
        @OpenAiApiKey apiKey: String,
        openAi: Provider<OpenAIEnglishCoachService>,
        mock: Provider<MockEnglishCoachService>
    ): EnglishCoachService =
        if (apiKey.isNotBlank()) openAi.get() else mock.get()
}
