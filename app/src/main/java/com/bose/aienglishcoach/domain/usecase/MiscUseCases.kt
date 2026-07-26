package com.bose.aienglishcoach.domain.usecase

import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.MistakeRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.ProgressRepository
import com.bose.aienglishcoach.domain.repository.UsageRepository
import com.bose.aienglishcoach.domain.repository.VocabularyRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import javax.inject.Inject

/**
 * Turns the three stand-up answers into the single polished update from plan section 12,
 * using the *corrected* sentences rather than what the user first said.
 */
class CompleteStandupUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val service: EnglishCoachService
) {
    suspend operator fun invoke(sessionId: Long): CoachResult<String> {
        val answers = conversationRepository.getMessages(sessionId)
            .filter { it.speaker == Speaker.USER }
            .map { it.correction?.natural ?: it.correction?.corrected ?: it.text }

        return service.buildStandupSummary(answers).also { result ->
            if (result is CoachResult.Success) {
                conversationRepository.storeStandupSummary(sessionId, result.data)
            }
        }
    }
}

/** Settings > Clear all data. Wipes everything except the profile itself. */
class ClearPracticeDataUseCase @Inject constructor(
    private val conversationRepository: ConversationRepository,
    private val mistakeRepository: MistakeRepository,
    private val vocabularyRepository: VocabularyRepository,
    private val progressRepository: ProgressRepository,
    private val usageRepository: UsageRepository
) {
    suspend operator fun invoke() {
        // Messages cascade from sessions via the foreign key.
        conversationRepository.clearAll()
        mistakeRepository.clearAll()
        vocabularyRepository.clearAll()
        progressRepository.clearAll()
        usageRepository.clearAll()
    }
}

class SaveProfileUseCase @Inject constructor(
    private val profileRepository: ProfileRepository
) {
    suspend operator fun invoke(profile: com.bose.aienglishcoach.domain.model.UserProfile) =
        profileRepository.save(profile)
}
