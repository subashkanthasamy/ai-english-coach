package com.bose.aienglishcoach.presentation.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.domain.model.ConversationSession
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.presentation.components.StatTile
import com.bose.aienglishcoach.presentation.conversation.components.CoachBubble
import com.bose.aienglishcoach.presentation.conversation.components.CorrectionCard
import com.bose.aienglishcoach.presentation.conversation.components.StandupSummaryCard
import com.bose.aienglishcoach.presentation.navigation.SessionDetailRoute
import com.bose.aienglishcoach.speech.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class SessionDetailUiState(
    val session: ConversationSession? = null,
    val messages: List<ConversationMessage> = emptyList(),
    val speakingId: String? = null,
    val tamilRevealed: Set<Long> = emptySet()
)

@HiltViewModel
class SessionDetailViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    repository: ConversationRepository,
    private val textToSpeech: TextToSpeechManager
) : ViewModel() {

    private val sessionId = savedStateHandle.toRoute<SessionDetailRoute>().sessionId
    private val revealed = MutableStateFlow<Set<Long>>(emptySet())

    val state: StateFlow<SessionDetailUiState> = combine(
        repository.observeSession(sessionId),
        repository.observeMessages(sessionId),
        textToSpeech.state,
        revealed.asStateFlow()
    ) { session, messages, tts, tamil ->
        SessionDetailUiState(
            session = session,
            messages = messages,
            speakingId = tts.speakingId,
            tamilRevealed = tamil
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SessionDetailUiState())

    fun speak(text: String, id: String) = textToSpeech.speak(text, id)

    fun stopSpeaking() = textToSpeech.stop()

    fun toggleTamil(messageId: Long) = revealed.update { current ->
        if (messageId in current) current - messageId else current + messageId
    }

    override fun onCleared() {
        super.onCleared()
        viewModelScope.launch { textToSpeech.stop() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SessionDetailScreen(
    onNavigateBack: () -> Unit,
    viewModel: SessionDetailViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(state.session?.mode?.title ?: "Session") },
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
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding(),
                bottom = padding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            state.session?.let { session ->
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatTile(
                            label = "Practised",
                            value = "${session.durationSeconds / 60} min",
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Turns",
                            value = session.turnCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                        StatTile(
                            label = "Corrections",
                            value = session.mistakeCount.toString(),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            items(items = state.messages, key = { it.id }) { message ->
                when {
                    message.speaker == Speaker.COACH -> CoachBubble(
                        text = message.text,
                        isSpeaking = state.speakingId == "history-${message.id}",
                        onListen = {
                            if (state.speakingId == "history-${message.id}") {
                                viewModel.stopSpeaking()
                            } else {
                                viewModel.speak(message.text, "history-${message.id}")
                            }
                        }
                    )

                    message.correction != null -> CorrectionCard(
                        message = message,
                        tamilAvailable = message.correction.explanationTamil != null,
                        tamilRevealed = message.id in state.tamilRevealed,
                        isSpeaking = state.speakingId == "history-c-${message.id}",
                        onListen = {
                            viewModel.speak(
                                message.correction.natural.ifBlank { message.correction.corrected },
                                "history-c-${message.id}"
                            )
                        },
                        onStopListening = viewModel::stopSpeaking,
                        onToggleTamil = { viewModel.toggleTamil(message.id) },
                        // Replaying history is read-only; retrying belongs in a live session.
                        onRetry = {},
                        showRetry = false
                    )

                    else -> Text(message.text, style = MaterialTheme.typography.bodyLarge)
                }
            }

            state.session?.standupSummary?.let { summary ->
                item {
                    StandupSummaryCard(
                        summary = summary,
                        isSpeaking = state.speakingId == "history-standup",
                        onListen = {
                            if (state.speakingId == "history-standup") {
                                viewModel.stopSpeaking()
                            } else {
                                viewModel.speak(summary, "history-standup")
                            }
                        },
                        onPractise = {}
                    )
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }
}
