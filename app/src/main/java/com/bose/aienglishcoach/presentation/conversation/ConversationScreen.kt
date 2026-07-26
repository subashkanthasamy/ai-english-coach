package com.bose.aienglishcoach.presentation.conversation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.presentation.components.InfoBanner
import com.bose.aienglishcoach.presentation.conversation.components.CoachBubble
import com.bose.aienglishcoach.presentation.conversation.components.CoachThinkingRow
import com.bose.aienglishcoach.presentation.conversation.components.ConversationInputBar
import com.bose.aienglishcoach.presentation.conversation.components.CorrectionCard
import com.bose.aienglishcoach.presentation.conversation.components.SessionOutcomeSheet
import com.bose.aienglishcoach.presentation.conversation.components.StandupSummaryCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConversationScreen(
    onNavigateBack: () -> Unit,
    viewModel: ConversationViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted -> if (granted) viewModel.startListening() }

    fun requestMic() {
        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            viewModel.startListening()
        } else {
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    // Keep the newest turn in view as the conversation grows.
    LaunchedEffect(state.messages.size, state.isSending) {
        val lastIndex = state.messages.lastIndex
        if (lastIndex >= 0) listState.animateScrollToItem(lastIndex + EXTRA_TRAILING_ITEMS)
    }

    LaunchedEffect(state.error) {
        state.error?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.dismissError()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.mode.title, style = MaterialTheme.typography.titleMedium)
                        val subtitle = state.standupStep
                            ?.takeIf { it != StandupStep.COMPLETE }
                            ?.let { "Question ${it.ordinal + 1} of 3" }
                            ?: state.targetCategory?.displayName
                            ?: state.mode.subtitle
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = viewModel::endSession, enabled = !state.isEnding) {
                        Text("Finish")
                    }
                }
            )
        },
        bottomBar = {
            ConversationInputBar(
                // enableEdgeToEdge() means the window no longer resizes for the keyboard, so
                // without imePadding the input bar — and the send button — sit underneath it.
                modifier = Modifier.imePadding(),
                value = state.input,
                onValueChange = viewModel::onInputChange,
                onSend = viewModel::send,
                onMicClick = { if (state.isListening) viewModel.stopListening() else requestMic() },
                isListening = state.isListening,
                micLevel = state.micLevel,
                micAvailable = state.micAvailable,
                canSend = state.canSend,
                isRetry = state.retryTargetId != null,
                onCancelRetry = viewModel::cancelRetry,
                partialTranscript = state.partialTranscript
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { padding ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.coachIsMock) {
                item {
                    InfoBanner(
                        text = "Offline practice coach. Add OPENAI_API_KEY to local.properties " +
                            "for full AI corrections.",
                        icon = Icons.Filled.Info
                    )
                }
            }

            items(items = state.messages, key = { it.id }) { message ->
                when {
                    message.speaker == Speaker.COACH -> CoachBubble(
                        text = message.text,
                        isSpeaking = state.speakingId == coachUtteranceId(message.id),
                        onListen = {
                            if (state.speakingId == coachUtteranceId(message.id)) {
                                viewModel.stopSpeaking()
                            } else {
                                viewModel.speak(message.text, coachUtteranceId(message.id))
                            }
                        }
                    )

                    message.correction != null -> CorrectionCard(
                        message = message,
                        tamilAvailable = state.tamilAvailable,
                        tamilRevealed = message.id in state.tamilRevealed,
                        isSpeaking = state.speakingId == correctionUtteranceId(message.id),
                        onListen = {
                            viewModel.speak(
                                message.correction.natural.ifBlank { message.correction.corrected },
                                correctionUtteranceId(message.id)
                            )
                        },
                        onStopListening = viewModel::stopSpeaking,
                        onToggleTamil = { viewModel.toggleTamil(message.id) },
                        onRetry = { viewModel.retry(message) }
                    )

                    else -> Text(message.text, style = MaterialTheme.typography.bodyLarge)
                }
            }

            if (state.isSending) {
                item { CoachThinkingRow() }
            }

            if (state.isBuildingStandupSummary) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Putting your stand-up together…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            state.standupSummary?.let { summary ->
                item {
                    StandupSummaryCard(
                        summary = summary,
                        isSpeaking = state.speakingId == ConversationViewModel.STANDUP_UTTERANCE_ID,
                        onListen = {
                            if (state.speakingId == ConversationViewModel.STANDUP_UTTERANCE_ID) {
                                viewModel.stopSpeaking()
                            } else {
                                viewModel.speak(summary, ConversationViewModel.STANDUP_UTTERANCE_ID)
                            }
                        },
                        onPractise = { viewModel.onInputChange(summary) }
                    )
                }
            }

            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    state.outcome?.let { outcome ->
        SessionOutcomeSheet(
            outcome = outcome,
            onDismiss = {
                viewModel.dismissOutcome()
                onNavigateBack()
            }
        )
    }
}

private const val EXTRA_TRAILING_ITEMS = 1

private fun coachUtteranceId(messageId: Long) = "coach-$messageId"

private fun correctionUtteranceId(messageId: Long) =
    "${ConversationViewModel.CORRECTION_UTTERANCE_PREFIX}$messageId"
