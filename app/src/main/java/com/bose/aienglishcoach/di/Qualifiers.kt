package com.bose.aienglishcoach.di

import javax.inject.Qualifier

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OpenAiApiKey

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OpenAiModelName

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class OpenAiBaseUrl

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class ApplicationScope
