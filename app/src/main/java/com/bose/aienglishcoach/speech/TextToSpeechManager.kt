package com.bose.aienglishcoach.speech

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

data class TtsState(
    val isReady: Boolean = false,
    val isAvailable: Boolean = true,
    /** Non-null while speaking; identifies *which* line is playing so the UI can highlight it. */
    val speakingId: String? = null
) {
    val isSpeaking: Boolean get() = speakingId != null
}

/**
 * App-lifetime [TextToSpeech] wrapper.
 *
 * A single engine instance is reused because initialisation costs several hundred
 * milliseconds — far too slow to do on every tap of the Listen button.
 */
@Singleton
class TextToSpeechManager @Inject constructor(
    @ApplicationContext context: Context
) {

    private val _state = MutableStateFlow(TtsState())
    val state: StateFlow<TtsState> = _state.asStateFlow()

    private var pendingUtterance: Pair<String, String>? = null
    private var speechRate: Float = 1.0f

    private val engine: TextToSpeech = TextToSpeech(context) { status ->
        if (status == TextToSpeech.SUCCESS) {
            _state.update { it.copy(isReady = true, isAvailable = true) }
            applyVoice()
            // A tap that arrived before the engine finished starting up still gets spoken.
            pendingUtterance?.let { (text, id) ->
                pendingUtterance = null
                speak(text, id)
            }
        } else {
            _state.update { it.copy(isReady = false, isAvailable = false) }
        }
    }

    init {
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                _state.update { it.copy(speakingId = utteranceId) }
            }

            override fun onDone(utteranceId: String?) {
                _state.update { if (it.speakingId == utteranceId) it.copy(speakingId = null) else it }
            }

            @Deprecated("Required by the platform interface")
            override fun onError(utteranceId: String?) {
                _state.update { if (it.speakingId == utteranceId) it.copy(speakingId = null) else it }
            }
        })
    }

    fun speak(text: String, utteranceId: String = DEFAULT_UTTERANCE_ID) {
        if (text.isBlank()) return
        if (!_state.value.isReady) {
            if (_state.value.isAvailable) pendingUtterance = text to utteranceId
            return
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingUtterance = null
        engine.stop()
        _state.update { it.copy(speakingId = null) }
    }

    /** 0.5 = half speed, useful for beginners shadowing the corrected sentence. */
    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(MIN_RATE, MAX_RATE)
        if (_state.value.isReady) engine.setSpeechRate(speechRate)
    }

    fun shutdown() {
        runCatching {
            engine.stop()
            engine.shutdown()
        }
        _state.update { it.copy(isReady = false, speakingId = null) }
    }

    private fun applyVoice() {
        // en-GB/en-US voices model the target accent the user is learning towards, rather
        // than reading their own accent back to them.
        val language = listOf(Locale.US, Locale.UK, Locale.ENGLISH).firstOrNull { locale ->
            engine.isLanguageAvailable(locale) >= TextToSpeech.LANG_AVAILABLE
        }
        if (language == null) {
            _state.update { it.copy(isAvailable = false) }
            return
        }
        engine.language = language
        engine.setSpeechRate(speechRate)
    }

    companion object {
        const val DEFAULT_UTTERANCE_ID = "coach"
        const val MIN_RATE = 0.5f
        const val MAX_RATE = 1.5f
    }
}
