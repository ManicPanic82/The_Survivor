package com.manicpanic82.survivor.domain.speech

import com.manicpanic82.survivor.domain.AppResult
import kotlinx.coroutines.flow.Flow

/** Honest speech capability. Unavailable always carries the reason shown to the user. */
sealed class SpeechAvailability {
    data class Available(val languageTag: String) : SpeechAvailability()
    data class Unavailable(val reason: String) : SpeechAvailability()
}

/**
 * Speech-to-text port (spike S3). [startListening] emits partial transcripts as they
 * arrive and a final transcript when recognition completes; collection is cancelled
 * when the recogniser is destroyed. Implementations map platform errors to typed
 * [SpeechAvailability.Unavailable] reasons (see [SpeechRecognitionMapping]).
 */
interface SpeechRecognitionPort {
    fun availability(): SpeechAvailability
    fun startListening(): Flow<String>
}

/** Text-to-speech port (spike S3). [speak] with blank text is a no-op success. */
interface SpeechSynthesisPort {
    fun availability(): SpeechAvailability
    suspend fun speak(text: String): AppResult<Unit>
    fun stop()
}

/**
 * Pure recognizer mappings (unit-tested without Android). Error codes mirror
 * android.speech.SpeechRecognizer constants:
 * ERROR_NETWORK_TIMEOUT=1, ERROR_NETWORK=2, ERROR_AUDIO=3, ERROR_SERVER=4,
 * ERROR_CLIENT=5, ERROR_SPEECH_TIMEOUT=6, ERROR_NO_MATCH=7, ERROR_RECOGNIZER_BUSY=8,
 * ERROR_INSUFFICIENT_PERMISSIONS=9, ERROR_TOO_MANY_REQUESTS=10,
 * ERROR_SERVER_DISCONNECTED=11, ERROR_LANGUAGE_NOT_SUPPORTED=12, ERROR_LANGUAGE_UNAVAILABLE=13.
 */
object SpeechRecognitionMapping {
    const val DEFAULT_LANGUAGE_TAG = "en-GB"

    /** Network-backed recognizers are common; the reason must say so honestly. */
    const val NETWORK_REASON = "Speech service unavailable or requires network"

    fun availability(isRecognitionAvailable: Boolean, languageTag: String = DEFAULT_LANGUAGE_TAG): SpeechAvailability =
        if (isRecognitionAvailable) SpeechAvailability.Available(languageTag)
        else SpeechAvailability.Unavailable("Speech recognition is not available on this device")

    fun errorMessage(errorCode: Int): String = when (errorCode) {
        1, 2, 4, 11 -> NETWORK_REASON
        3 -> "Audio recording failed — try speaking again"
        5 -> "Speech recognition is unavailable on this device"
        6 -> "No speech heard — try again, closer to the microphone"
        7 -> "No speech recognised — try again"
        8 -> "Speech recogniser is busy — try again in a moment"
        9 -> "Microphone permission is missing for voice input"
        10 -> "Too many speech requests — wait a moment and try again"
        12, 13 -> "This language is not supported by speech recognition on this device"
        else -> "Speech service unavailable or requires network"
    }

    fun isRetryable(errorCode: Int): Boolean = when (errorCode) {
        5, 9, 12, 13 -> false
        else -> true
    }

    fun errorAvailability(errorCode: Int): SpeechAvailability.Unavailable =
        SpeechAvailability.Unavailable(errorMessage(errorCode))
}

/** Pure text-to-speech mappings (unit-tested without Android). */
object SpeechSynthesisMapping {
    const val DEFAULT_LANGUAGE_TAG = "en-GB"

    // android.speech.tts.TextToSpeech language results: LANG_AVAILABLE=0,
    // LANG_COUNTRY_AVAILABLE=1, LANG_COUNTRY_VAR_AVAILABLE=2 (available);
    // LANG_MISSING_DATA=-1, LANG_NOT_SUPPORTED=-2 (unavailable).
    fun languageAvailable(languageResult: Int): Boolean = languageResult >= 0

    fun availability(initSucceeded: Boolean, languageResult: Int): SpeechAvailability = when {
        !initSucceeded -> SpeechAvailability.Unavailable("Text-to-speech failed to start on this device")
        !languageAvailable(languageResult) ->
            SpeechAvailability.Unavailable("Text-to-speech language en-GB is not available on this device")
        else -> SpeechAvailability.Available(DEFAULT_LANGUAGE_TAG)
    }

    /** Blank text never reaches the TTS engine: speaking nothing is a no-op. */
    fun shouldSpeak(text: String): Boolean = text.isNotBlank()
}
