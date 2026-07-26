package com.bose.aienglishcoach.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.HomeDashboard
import com.bose.aienglishcoach.domain.usecase.GetHomeDashboardUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import java.time.Clock
import java.time.LocalTime
import javax.inject.Inject

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Ready(val dashboard: HomeDashboard, val greeting: String) : HomeUiState
}

@HiltViewModel
class HomeViewModel @Inject constructor(
    getHomeDashboard: GetHomeDashboardUseCase,
    private val clock: Clock
) : ViewModel() {

    val state: StateFlow<HomeUiState> = getHomeDashboard()
        .map { HomeUiState.Ready(dashboard = it, greeting = greeting()) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HomeUiState.Loading
        )

    private fun greeting(): String = when (LocalTime.now(clock).hour) {
        in 0..4 -> "Still up?"
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}
