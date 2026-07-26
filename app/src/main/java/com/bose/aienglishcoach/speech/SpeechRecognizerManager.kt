package com.bose.aienglishcoach.speech

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import javax.inject.Inject
import javax.inject.Singleton

enum class SpeechErrorKind {
    /** Heard audio but could not make out any words. */
    NO_MATCH,
    /** Silence — the user never started talking. */
    NO_SPEECH,
    PERMISSION,
    NETWORK,
    UNAVAILABLE,
    BUSY,
    OTHER;

    val userMessage: String
        get() = when (this) {
            NO_MATCH -> "I didn't catch that. Try again a little louder."
            NO_SPEECH -> "I didn't hear anything. Tap the mic and speak."
            PERMISSION -> "Microphone permission is needed for speaking practice."
            NETWORK -> "Speech recognition needs a connection right now."
            UNAVAILABLE -> "Speech recognition isn't available on this device. You can still type."
            BUSY -> "The microphone is busy. Try again in a moment."
            OTHER -> "Something went wrong with the microphone. You can still type."
        }
}

sealed interface SpeechEvent {
    data object ReadyForSpeech : SpeechEvent
    data object EndOfSpeech : SpeechEvent

    /** Live transcript while the user is still talking. */
    data class Partial(val text: String) : SpeechEvent

    /** The recognised sentence. Terminal. */
    data class Final(val text: String) : SpeechEvent

    /** Terminal. */
    data class Error(val kind: SpeechErrorKind) : SpeechEvent

    /** Microphone level, for the listening animation. */
    data class Level(val rms: Float) : SpeechEvent
}

/**
 * Wraps [SpeechRecognizer] as a cold [Flow]: one collection is one utterance, and cancelling
 * the collection stops and releases the recognizer. That removes the whole class of leaks and
 * "recognizer already listening" errors that come from a long-lived listener object.
 */
@Singleton
class SpeechRecognizerManager @Inject constructor(
    @ApplicationContext private val context: Context
) {

    val isAvailable: Boolean get() = SpeechRecognizer.isRecognitionAvailable(context)

    fun listen(languageTag: String = DEFAULT_LANGUAGE): Flow<SpeechEvent> = callbackFlow {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            trySend(SpeechEvent.Error(SpeechErrorKind.UNAVAILABLE))
            close()
            return@callbackFlow
        }

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)

        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {
                trySend(SpeechEvent.ReadyForSpeech)
            }

            override fun onBeginningOfSpeech() = Unit

            override fun onRmsChanged(rmsdB: Float) {
                trySend(SpeechEvent.Level(rmsdB))
            }

            override fun onBufferReceived(buffer: ByteArray?) = Unit

            override fun onEndOfSpeech() {
                trySend(SpeechEvent.EndOfSpeech)
            }

            override fun onError(error: Int) {
                trySend(SpeechEvent.Error(error.toErrorKind()))
                close()
            }

            override fun onResults(results: Bundle?) {
                val text = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.trim()
                if (text.isNullOrEmpty()) {
                    trySend(SpeechEvent.Error(SpeechErrorKind.NO_MATCH))
                } else {
                    trySend(SpeechEvent.Final(text))
                }
                close()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?.let { trySend(SpeechEvent.Partial(it.trim())) }
            }

            override fun onEvent(eventType: Int, params: Bundle?) = Unit
        }

        recognizer.setRecognitionListener(listener)
        recognizer.startListening(
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                putExtra(
                    RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                    SILENCE_TIMEOUT_MS
                )
            }
        )

        awaitClose {
            runCatching {
                recognizer.stopListening()
                recognizer.cancel()
                recognizer.destroy()
            }
        }
    }.flowOn(Dispatchers.Main.immediate)

    private fun Int.toErrorKind(): SpeechErrorKind = when (this) {
        SpeechRecognizer.ERROR_NO_MATCH -> SpeechErrorKind.NO_MATCH
        SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> SpeechErrorKind.NO_SPEECH
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> SpeechErrorKind.PERMISSION
        SpeechRecognizer.ERROR_NETWORK,
        SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> SpeechErrorKind.NETWORK
        SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> SpeechErrorKind.BUSY
        SpeechRecognizer.ERROR_CLIENT,
        SpeechRecognizer.ERROR_AUDIO,
        SpeechRecognizer.ERROR_SERVER -> SpeechErrorKind.OTHER
        else -> SpeechErrorKind.OTHER
    }

    private companion object {
        /**
         * Indian English: the user is a Tamil speaker practising workplace English, and
         * en-IN recognises that accent noticeably better than en-US.
         */
        const val DEFAULT_LANGUAGE = "en-IN"

        /** Learners pause mid-sentence; the platform default cuts them off too early. */
        const val SILENCE_TIMEOUT_MS = 2000L
    }
}
