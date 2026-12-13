package com.manicpanic82.survivor.data.platform

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.manicpanic82.survivor.domain.AppResult
import com.manicpanic82.survivor.domain.DomainError
import com.manicpanic82.survivor.domain.speech.SpeechAvailability
import com.manicpanic82.survivor.domain.speech.SpeechRecognitionMapping
import com.manicpanic82.survivor.domain.speech.SpeechRecognitionPort
import com.manicpanic82.survivor.domain.speech.SpeechSynthesisMapping
import com.manicpanic82.survivor.domain.speech.SpeechSynthesisPort
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.Locale

/** Raised when recognition fails; message is the honest mapped reason (often network-related). */
class SpeechRecognitionException(message: String) : Exception(message)

/**
 * Platform speech recognition (spike S3, ROADMAP Phase 10). Uses the platform
 * SpeechRecognizer with an en-GB free-form model and EXTRA_PREFER_OFFLINE where
 * supported. Many devices back this service with a network recogniser — errors map
 * through [SpeechRecognitionMapping] to an honest reason instead of pretending to
 * be fully offline. RECORD_AUDIO permission is requested just-in-time by the UI.
 */
class AndroidSpeechRecognition(context: Context) : SpeechRecognitionPort {
    private val appContext = context.applicationContext

    override fun availability(): SpeechAvailability {
        val available = runCatching { SpeechRecognizer.isRecognitionAvailable(appContext) }
            .getOrDefault(false)
        return SpeechRecognitionMapping.availability(available)
    }

    override fun startListening(): Flow<String> = callbackFlow {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            close(SpeechRecognitionException(SpeechRecognitionMapping.NETWORK_REASON))
            return@callbackFlow
        }
        val recognizer = SpeechRecognizer.createSpeechRecognizer(appContext)
        val listener = object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                close(SpeechRecognitionException(SpeechRecognitionMapping.errorMessage(error)))
            }

            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()
                if (!best.isNullOrBlank()) trySend(best)
                close()
            }

            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val best = matches?.firstOrNull()
                if (!best.isNullOrBlank()) trySend(best)
            }

            override fun onEvent(eventType: Int, params: Bundle?) {}
        }
        recognizer.setRecognitionListener(listener)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, SpeechRecognitionMapping.DEFAULT_LANGUAGE_TAG)
            putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        try {
            recognizer.startListening(intent)
        } catch (e: Exception) {
            close(SpeechRecognitionException(SpeechRecognitionMapping.NETWORK_REASON))
        }
        awaitClose { runCatching { recognizer.destroy() } }
    }
}

/**
 * Platform text-to-speech (spike S3). Initialisation is asynchronous: [availability]
 * reports Unavailable until the engine is ready and en-GB is usable. Blank text is a
 * no-op success and never reaches the engine. Callers stop speech on screen exit.
 */
class AndroidSpeechSynthesis(context: Context) : SpeechSynthesisPort, TextToSpeech.OnInitListener {
    private val appContext = context.applicationContext
    private var tts: TextToSpeech? = null
    @Volatile private var readyAvailability: SpeechAvailability =
        SpeechAvailability.Unavailable("Text-to-speech is not ready on this device")

    init {
        tts = runCatching { TextToSpeech(appContext, this) }.getOrNull()
        if (tts == null) {
            readyAvailability =
                SpeechAvailability.Unavailable("Text-to-speech failed to start on this device")
        }
    }

    override fun onInit(status: Int) {
        if (status != TextToSpeech.SUCCESS) {
            readyAvailability =
                SpeechAvailability.Unavailable("Text-to-speech failed to start on this device")
            return
        }
        val languageResult = runCatching { tts?.setLanguage(Locale.UK) ?: TextToSpeech.LANG_NOT_SUPPORTED }
            .getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
        readyAvailability = SpeechSynthesisMapping.availability(
            initSucceeded = true,
            languageResult = languageResult,
        )
    }

    override fun availability(): SpeechAvailability = readyAvailability

    override suspend fun speak(text: String): AppResult<Unit> {
        if (!SpeechSynthesisMapping.shouldSpeak(text)) return AppResult.Success(Unit)
        val engine = tts ?: return AppResult.Failure(DomainError.UnsupportedCapability)
        if (readyAvailability !is SpeechAvailability.Available) {
            return AppResult.Failure(DomainError.UnsupportedCapability)
        }
        val result = runCatching {
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "survivor-tts")
        }.getOrDefault(TextToSpeech.ERROR)
        return if (result == TextToSpeech.SUCCESS) AppResult.Success(Unit)
        else AppResult.Failure(DomainError.UnsupportedCapability)
    }

    override fun stop() {
        runCatching { tts?.stop() }
    }

    /** Release the engine entirely (screen/process teardown beyond a plain stop). */
    fun shutdown() {
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
