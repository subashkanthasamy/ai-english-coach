package com.bose.aienglishcoach.data.repository

import com.bose.aienglishcoach.data.local.dao.UserProfileDao
import com.bose.aienglishcoach.data.local.entity.UserProfileEntity
import com.bose.aienglishcoach.domain.model.EnglishLevel
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.LearningGoal
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProfileRepositoryImpl @Inject constructor(
    private val dao: UserProfileDao,
    private val clock: Clock
) : ProfileRepository {

    override fun observeProfile(): Flow<UserProfile?> = dao.observe().map { it?.toDomain() }

    override suspend fun getProfile(): UserProfile? = dao.get()?.toDomain()

    override suspend fun getProfileOrDefault(): UserProfile = getProfile() ?: UserProfile()

    override suspend fun save(profile: UserProfile) {
        val now = clock.millis()
        val existing = dao.get()
        dao.upsert(
            UserProfileEntity(
                level = profile.level.name,
                goals = profile.goals.joinToString(",") { it.name },
                explanationLanguage = profile.explanationLanguage.name,
                dailyGoalMinutes = profile.dailyGoalMinutes,
                nativeLanguage = profile.nativeLanguage,
                ttsSpeechRate = existing?.ttsSpeechRate ?: 1.0f,
                createdAt = existing?.createdAt ?: now,
                updatedAt = now
            )
        )
    }

    override suspend fun updateTtsSpeechRate(rate: Float) {
        val existing = dao.get() ?: return
        dao.upsert(existing.copy(ttsSpeechRate = rate, updatedAt = clock.millis()))
    }

    override suspend fun getTtsSpeechRate(): Float = dao.get()?.ttsSpeechRate ?: 1.0f

    private fun UserProfileEntity.toDomain() = UserProfile(
        level = EnglishLevel.entries.firstOrNull { it.name == level } ?: EnglishLevel.INTERMEDIATE,
        goals = goals.split(",")
            .mapNotNull { name -> LearningGoal.entries.firstOrNull { it.name == name.trim() } }
            .toSet()
            .ifEmpty { setOf(LearningGoal.SPEAKING) },
        explanationLanguage = ExplanationLanguage.entries.firstOrNull { it.name == explanationLanguage }
            ?: ExplanationLanguage.ENGLISH,
        dailyGoalMinutes = dailyGoalMinutes,
        nativeLanguage = nativeLanguage
    )
}
