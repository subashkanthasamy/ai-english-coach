package com.bose.aienglishcoach.presentation.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.bose.aienglishcoach.domain.model.EnglishLevel
import com.bose.aienglishcoach.domain.model.ExplanationLanguage
import com.bose.aienglishcoach.domain.model.TokenUsageTotals
import com.bose.aienglishcoach.domain.model.UserProfile
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.repository.UsageRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import com.bose.aienglishcoach.di.OpenAiModelName
import com.bose.aienglishcoach.domain.usecase.ClearPracticeDataUseCase
import com.bose.aienglishcoach.presentation.components.SectionTitle
import com.bose.aienglishcoach.speech.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SettingsUiState(
    val profile: UserProfile = UserProfile(),
    val usage: TokenUsageTotals = TokenUsageTotals.EMPTY,
    val speechRate: Float = 1.0f,
    val isCoachLive: Boolean = false,
    val coachModelName: String = "",
    val dataCleared: Boolean = false
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val clearPracticeData: ClearPracticeDataUseCase,
    private val textToSpeech: TextToSpeechManager,
    usageRepository: UsageRepository,
    service: EnglishCoachService,
    @OpenAiModelName private val modelName: String
) : ViewModel() {

    private val speechRate = MutableStateFlow(1.0f)
    private val cleared = MutableStateFlow(false)
    private val isLive = service.isLive

    val state: StateFlow<SettingsUiState> = combine(
        profileRepository.observeProfile(),
        usageRepository.observeTotals(),
        speechRate,
        cleared
    ) { profile, usage, rate, dataCleared ->
        SettingsUiState(
            profile = profile ?: UserProfile(),
            usage = usage,
            speechRate = rate,
            isCoachLive = isLive,
            coachModelName = modelName,
            dataCleared = dataCleared
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState(isCoachLive = isLive))

    init {
        viewModelScope.launch {
            val rate = profileRepository.getTtsSpeechRate()
            speechRate.value = rate
            textToSpeech.setSpeechRate(rate)
        }
    }

    fun setLevel(level: EnglishLevel) = updateProfile { it.copy(level = level) }

    fun setLanguage(language: ExplanationLanguage) =
        updateProfile { it.copy(explanationLanguage = language) }

    fun setDailyGoal(minutes: Int) = updateProfile { it.copy(dailyGoalMinutes = minutes) }

    fun setSpeechRate(rate: Float) {
        speechRate.value = rate
        textToSpeech.setSpeechRate(rate)
        viewModelScope.launch { profileRepository.updateTtsSpeechRate(rate) }
    }

    fun previewVoice() = textToSpeech.speak(
        "Yesterday, I fixed an issue in the SDK.",
        PREVIEW_UTTERANCE_ID
    )

    fun clearData() {
        viewModelScope.launch {
            clearPracticeData()
            cleared.value = true
        }
    }

    fun acknowledgeCleared() {
        cleared.value = false
    }

    private fun updateProfile(transform: (UserProfile) -> UserProfile) {
        viewModelScope.launch {
            profileRepository.save(transform(profileRepository.getProfileOrDefault()))
        }
    }

    private companion object {
        const val PREVIEW_UTTERANCE_ID = "voice-preview"
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item { SectionTitle("English level") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    EnglishLevel.entries.forEach { level ->
                        OptionRow(
                            title = level.displayName,
                            selected = state.profile.level == level,
                            onClick = { viewModel.setLevel(level) }
                        )
                    }
                }
            }

            item { SectionTitle("Explanation language") }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ExplanationLanguage.entries.forEach { language ->
                        OptionRow(
                            title = language.displayName,
                            selected = state.profile.explanationLanguage == language,
                            onClick = { viewModel.setLanguage(language) }
                        )
                    }
                }
            }

            item { SectionTitle("Daily goal") }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    UserProfile.DAILY_GOAL_OPTIONS.forEach { minutes ->
                        OptionRow(
                            title = "$minutes min",
                            selected = state.profile.dailyGoalMinutes == minutes,
                            onClick = { viewModel.setDailyGoal(minutes) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            item { SectionTitle("Speaking speed") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "${"%.2f".format(state.speechRate)}× speed",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Slider(
                            value = state.speechRate,
                            onValueChange = viewModel::setSpeechRate,
                            valueRange = TextToSpeechManager.MIN_RATE..TextToSpeechManager.MAX_RATE,
                            steps = 3
                        )
                        OutlinedButton(onClick = viewModel::previewVoice) {
                            Text("Hear an example")
                        }
                    }
                }
            }

            item { SectionTitle("AI usage") }
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant
                    )
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = if (state.isCoachLive) {
                                "AI coach · ${state.coachModelName}"
                            } else {
                                "Offline practice coach"
                            },
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = if (state.isCoachLive) {
                                "${state.usage.requests} requests · " +
                                    "${state.usage.totalTokens} tokens " +
                                    "(${state.usage.inputTokens} in / ${state.usage.outputTokens} out)"
                            } else {
                                "No API key configured, so nothing is sent to OpenAI. Add " +
                                    "OPENAI_API_KEY to local.properties and rebuild for real " +
                                    "AI corrections."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item { SectionTitle("Data") }
            item {
                OutlinedButton(
                    onClick = { showClearDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Clear practice history")
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear practice history?") },
            text = {
                Text(
                    "This deletes every conversation, tracked mistake, saved word and progress " +
                        "record on this device. Your level and goal settings are kept. This " +
                        "cannot be undone."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearData()
                        showClearDialog = false
                    }
                ) {
                    Text("Delete everything")
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (state.dataCleared) {
        AlertDialog(
            onDismissRequest = viewModel::acknowledgeCleared,
            title = { Text("History cleared") },
            text = { Text("Your practice data has been deleted.") },
            confirmButton = {
                TextButton(onClick = viewModel::acknowledgeCleared) { Text("OK") }
            }
        )
    }
}

@Composable
private fun OptionRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceVariant
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurface
            },
            modifier = Modifier.weight(1f)
        )
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
