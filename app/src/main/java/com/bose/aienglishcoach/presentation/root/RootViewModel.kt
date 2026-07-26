package com.bose.aienglishcoach.presentation.root

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

enum class AppStart { LOADING, ONBOARDING, HOME }

/**
 * Decides the start destination. The presence of a saved profile row *is* the
 * onboarding-complete flag, so no separate preference is needed.
 */
@HiltViewModel
class RootViewModel @Inject constructor(
    profileRepository: ProfileRepository
) : ViewModel() {

    val startState: StateFlow<AppStart> = profileRepository.observeProfile()
        .map { if (it == null) AppStart.ONBOARDING else AppStart.HOME }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppStart.LOADING
        )
}
