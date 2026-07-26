package com.bose.aienglishcoach.presentation.conversation

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.bose.aienglishcoach.di.ApplicationScope
import com.bose.aienglishcoach.domain.model.CoachResult
import com.bose.aienglishcoach.domain.model.ConversationMessage
import com.bose.aienglishcoach.domain.model.MistakeCategory
import com.bose.aienglishcoach.domain.model.PracticeMode
import com.bose.aienglishcoach.domain.model.SessionOutcome
import com.bose.aienglishcoach.domain.model.Speaker
import com.bose.aienglishcoach.domain.model.StandupStep
import com.bose.aienglishcoach.domain.repository.ConversationRepository
import com.bose.aienglishcoach.domain.repository.ProfileRepository
import com.bose.aienglishcoach.domain.service.EnglishCoachService
import com.bose.aienglishcoach.domain.usecase.CompleteStandupUseCase
import com.bose.aienglishcoach.domain.usecase.EndSessionUseCase
import com.bose.aienglishcoach.domain.usecase.SendMessageUseCase
import com.bose.aienglishcoach.domain.usecase.StartSessionUseCase
import com.bose.aienglishcoach.presentation.navigation.ConversationRoute
import com.bose.aienglishcoach.speech.SpeechErrorKind
import com.bose.aienglishcoach.speech.SpeechEvent
import com.bose.aienglishcoach.speech.SpeechRecognizerManager
import com.bose.aienglishcoach.speech.TextToSpeechManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ConversationUiState(
    val sessionId: Long? = null,
    val mode: PracticeMode = PracticeMode.DAILY_CONVERSATION,
    val targetCategory: MistakeCategory? = null,
    val messages: List<ConversationMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
    val isListening: Boolean = false,
    val partialTranscript: String? = null,
    val micLevel: Float = 0f,
    val error: String? = null,
    /** Message ids whose Tamil explanation is currently revealed. */
    val tamilRevealed: Set<Long> = emptySet(),
    val tamilAvailable: Boolean = false,
    val retryTargetId: Long? = null,
    val speakingId: String? = null,
    val micAvailable: Boolean = true,
    val ttsAvailable: Boolean = true,
    val coachIsMock: Boolean = false,
    val outcome: SessionOutcome? = null,
    val isEnding: Boolean = false,
    val standupSummary: String? = null,
    val isBuildingStandupSummary: Boolean = false
) {
    val answeredUserTurns: Int get() = messages.count { it.speaker == Speaker.USER }

    /** Which stand-up question the *next* answer belongs to. */
    val standupStep: StandupStep?
        get() = if (!mode.isStandup) {
            null
        } else {
            StandupStep.entries[answeredUserTurns.coerceAtMost(StandupStep.COMPLETE.ordinal)]
        }

    val isStandupComplete: Boolean get() = mode.isStandup && standupStep == StandupStep.COMPLETE

    val canSend: Boolean get() = input.isNotBlank() && !isSending && sessionId != null
}

@HiltViewModel
class ConversationViewModel @Inject constructor(
    private val savedStateHandle: SavedStateHandle,
    private val startSession: StartSessionUseCase,
    private val sendMessage: SendMessageUseCase,
    private val endSession: EndSessionUseCase,
    private val completeStandup: CompleteStandupUseCase,
    private val conversationRepository: ConversationRepository,
    private val profileRepository: ProfileRepository,
    private val speechRecognizer: SpeechRecognizerManager,
    private val textToSpeech: TextToSpeechManager,
    service: EnglishCoachService,
    @ApplicationScope private val applicationScope: CoroutineScope
) : ViewModel() {

    private val route = savedStateHandle.toRoute<ConversationRoute>()

    private val _state = MutableStateFlow(
        ConversationUiState(
            mode = PracticeMode.fromId(route.modeId),
            targetCategory = route.targetCategory?.let { MistakeCategory.fromWireValue(it) },
            micAvailable = speechRecognizer.isAvailable,
            coachIsMock = !service.isLive
        )
    )
    val state: StateFlow<ConversationUiState> = _state.asStateFlow()

    private var listenJob: Job? = null
    private var sessionEnded = false

    init {
        viewModelScope.launch {
            val profile = profileRepository.getProfileOrDefault()
            textToSpeech.setSpeechRate(profileRepository.getTtsSpeechRate())

            // Resume rather than restart: without this, process death (or any activity
            // recreation) would abandon the running conversation and leave a junk
            // one-turn session behind.
            val restored: Long? = savedStateHandle[KEY_SESSION_ID]
            val isNewSession = restored == null
            val sessionId = restored
                ?: startSession(_state.value.mode, _state.value.targetCategory).also {
                    savedStateHandle[KEY_SESSION_ID] = it
                }

            _state.update {
                it.copy(
                    sessionId = sessionId,
                    tamilAvailable = profile.explanationLanguage.includesTamil
                )
            }

            launch {
                conversationRepository.observeMessages(sessionId).collect { messages ->
                    _state.update { it.copy(messages = messages) }
                }
            }
            launch {
                conversationRepository.observeSession(sessionId).collect { session ->
                    _state.update { it.copy(standupSummary = session?.standupSummary) }
                }
            }
            launch {
                textToSpeech.state.collect { tts ->
                    _state.update { it.copy(speakingId = tts.speakingId, ttsAvailable = tts.isAvailable) }
                }
            }

            // The coach speaks first, so the session opens as a conversation rather than a
            // form — but only on a genuinely new session, not on every recreation.
            if (isNewSession) {
                speak(_state.value.mode.openingQuestion, OPENING_UTTERANCE_ID)
            }
        }
    }

    fun onInputChange(value: String) = _state.update { it.copy(input = value, error = null) }

    fun dismissError() = _state.update { it.copy(error = null) }

    fun send() {
        val current = _state.value
        val sessionId = current.sessionId ?: return
        val text = current.input.trim()
        if (text.isEmpty() || current.isSending) return

        stopListening()
        textToSpeech.stop()
        _state.update { it.copy(input = "", isSending = true, error = null, partialTranscript = null) }

        viewModelScope.launch {
            val result = sendMessage(
                SendMessageUseCase.Params(
                    sessionId = sessionId,
                    message = text,
                    isRetry = current.retryTargetId != null,
                    retryOfMessageId = current.retryTargetId,
                    standupStep = current.standupStep
                )
            )

            when (result) {
                is CoachResult.Failure -> _state.update {
                    // Put the sentence back: the user should never have to retype it.
                    it.copy(isSending = false, input = text, error = result.error.userMessage)
                }

                is CoachResult.Success -> {
                    _state.update { it.copy(isSending = false, retryTargetId = null) }
                    if (result.data.nextQuestion.isNotBlank()) {
                        speak(result.data.nextQuestion, QUESTION_UTTERANCE_ID)
                    }
                    maybeBuildStandupSummary(sessionId)
                }
            }
        }
    }

    private suspend fun maybeBuildStandupSummary(sessionId: Long) {
        val current = _state.value
        if (!current.mode.isStandup || !current.isStandupComplete) return
        if (current.standupSummary != null || current.isBuildingStandupSummary) return

        _state.update { it.copy(isBuildingStandupSummary = true) }
        val result = completeStandup(sessionId)
        _state.update {
            it.copy(
                isBuildingStandupSummary = false,
                error = if (result is CoachResult.Failure) result.error.userMessage else it.error
            )
        }
    }

    fun startListening() {
        if (!speechRecognizer.isAvailable) {
            _state.update {
                it.copy(micAvailable = false, error = SpeechErrorKind.UNAVAILABLE.userMessage)
            }
            return
        }
        if (_state.value.isListening) return

        textToSpeech.stop()
        _state.update { it.copy(isListening = true, partialTranscript = null, error = null) }

        listenJob = viewModelScope.launch {
            speechRecognizer.listen().collect { event ->
                when (event) {
                    is SpeechEvent.ReadyForSpeech -> Unit
                    is SpeechEvent.Level -> _state.update { it.copy(micLevel = event.rms) }
                    is SpeechEvent.Partial -> _state.update { it.copy(partialTranscript = event.text) }
                    is SpeechEvent.EndOfSpeech -> _state.update { it.copy(isListening = false) }
                    is SpeechEvent.Final -> {
                        _state.update {
                            it.copy(isListening = false, partialTranscript = null, input = event.text)
                        }
                        // Speaking practice: a finished utterance goes straight to the coach.
                        send()
                    }
                    is SpeechEvent.Error -> _state.update {
                        it.copy(
                            isListening = false,
                            partialTranscript = null,
                            micAvailable = event.kind != SpeechErrorKind.UNAVAILABLE,
                            error = event.kind.userMessage
                        )
                    }
                }
            }
        }
    }

    fun stopListening() {
        listenJob?.cancel()
        listenJob = null
        _state.update { it.copy(isListening = false, micLevel = 0f) }
    }

    fun speak(text: String, utteranceId: String) {
        if (!_state.value.ttsAvailable) return
        textToSpeech.speak(text, utteranceId)
    }

    fun stopSpeaking() = textToSpeech.stop()

    fun toggleTamil(messageId: Long) = _state.update { current ->
        current.copy(
            tamilRevealed = if (messageId in current.tamilRevealed) {
                current.tamilRevealed - messageId
            } else {
                current.tamilRevealed + messageId
            }
        )
    }

    /** Loads the original sentence back into the input box for a second attempt. */
    fun retry(message: ConversationMessage) {
        stopListening()
        _state.update {
            it.copy(
                input = message.text,
                retryTargetId = message.id,
                error = null
            )
        }
    }

    fun cancelRetry() = _state.update { it.copy(retryTargetId = null, input = "") }

    fun endSession() {
        val sessionId = _state.value.sessionId ?: return
        if (_state.value.isEnding) return
        stopListening()
        textToSpeech.stop()
        _state.update { it.copy(isEnding = true) }

        viewModelScope.launch {
            val outcome = endSession(sessionId)
            sessionEnded = true
            _state.update { it.copy(isEnding = false, outcome = outcome) }
        }
    }

    fun dismissOutcome() = _state.update { it.copy(outcome = null) }

    override fun onCleared() {
        super.onCleared()
        textToSpeech.stop()
        val sessionId = _state.value.sessionId
        // Leaving via the back button still credits the practice time. Runs on the
        // application scope because viewModelScope is already cancelled by now.
        if (sessionId != null && !sessionEnded) {
            applicationScope.launch { endSession(sessionId) }
        }
    }

    companion object {
        private const val KEY_SESSION_ID = "conversation.sessionId"
        const val OPENING_UTTERANCE_ID = "opening"
        const val QUESTION_UTTERANCE_ID = "question"
        const val CORRECTION_UTTERANCE_PREFIX = "correction-"
        const val STANDUP_UTTERANCE_ID = "standup-summary"
    }
}
