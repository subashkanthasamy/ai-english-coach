package com.bose.aienglishcoach.di

import com.bose.aienglishcoach.BuildConfig
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.header
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object NetworkModule {

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = false
        isLenient = true
    }

    @Provides
    @Singleton
    @OpenAiApiKey
    fun provideApiKey(): String = BuildConfig.OPENAI_API_KEY

    @Provides
    @Singleton
    @OpenAiModelName
    fun provideModelName(): String = BuildConfig.OPENAI_MODEL

    @Provides
    @Singleton
    @OpenAiBaseUrl
    fun provideBaseUrl(): String = BuildConfig.OPENAI_BASE_URL

    @Provides
    @Singleton
    fun provideHttpClient(
        json: Json,
        @OpenAiApiKey apiKey: String
    ): HttpClient = HttpClient(OkHttp) {
        expectSuccess = true

        install(ContentNegotiation) { json(json) }

        install(HttpTimeout) {
            requestTimeoutMillis = REQUEST_TIMEOUT_MS
            connectTimeoutMillis = CONNECT_TIMEOUT_MS
            socketTimeoutMillis = REQUEST_TIMEOUT_MS
        }

        // INFO logs the method, URL and status only. Deliberately not HEADERS or BODY:
        // that would print the Authorization header into logcat.
        install(Logging) { level = LogLevel.INFO }

        defaultRequest {
            header(HttpHeaders.Authorization, "Bearer $apiKey")
            contentType(ContentType.Application.Json)
        }
    }

    private const val REQUEST_TIMEOUT_MS = 60_000L
    private const val CONNECT_TIMEOUT_MS = 15_000L
}
