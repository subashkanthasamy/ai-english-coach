package com.bose.aienglishcoach.presentation.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.EnglishLevel
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.LearningGoal
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.usecase.SaveProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class OnboardingStep { LEVEL, GOALS, LANGUAGE, DAILY_GOAL }

data class OnboardingUiState(
    val step: OnboardingStep = OnboardingStep.LEVEL,
    val level: EnglishLevel = EnglishLevel.INTERMEDIATE,
    val goals: Set<LearningGoal> = setOf(LearningGoal.SPEAKING),
    val explanationLanguage: ExplanationLanguage = ExplanationLanguage.ENGLISH,
    val dailyGoalMinutes: Int = 10,
    val isSaving: Boolean = false
) {
    val stepIndex: Int get() = OnboardingStep.entries.indexOf(step)
    val totalSteps: Int get() = OnboardingStep.entries.size
    val isLastStep: Boolean get() = step == OnboardingStep.entries.last()
    val canContinue: Boolean get() = step != OnboardingStep.GOALS || goals.isNotEmpty()
}

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val saveProfile: SaveProfileUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(OnboardingUiState())
    val state: StateFlow<OnboardingUiState> = _state.asStateFlow()

    fun selectLevel(level: EnglishLevel) = _state.update { it.copy(level = level) }

    fun toggleGoal(goal: LearningGoal) = _state.update { current ->
        val goals = if (goal in current.goals) current.goals - goal else current.goals + goal
        current.copy(goals = goals)
    }

    fun selectLanguage(language: ExplanationLanguage) =
        _state.update { it.copy(explanationLanguage = language) }

    fun selectDailyGoal(minutes: Int) = _state.update { it.copy(dailyGoalMinutes = minutes) }

    fun back() = _state.update { current ->
        val index = current.stepIndex
        if (index == 0) current else current.copy(step = OnboardingStep.entries[index - 1])
    }

    /** Advances a step, or saves and calls [onFinished] on the last one. */
    fun next(onFinished: () -> Unit) {
        val current = _state.value
        if (!current.canContinue) return
        if (!current.isLastStep) {
            _state.update { it.copy(step = OnboardingStep.entries[it.stepIndex + 1]) }
            return
        }
        _state.update { it.copy(isSaving = true) }
        viewModelScope.launch {
            saveProfile(
                UserProfile(
                    level = current.level,
                    goals = current.goals,
                    explanationLanguage = current.explanationLanguage,
                    dailyGoalMinutes = current.dailyGoalMinutes
                )
            )
            _state.update { it.copy(isSaving = false) }
            onFinished()
        }
    }
}
