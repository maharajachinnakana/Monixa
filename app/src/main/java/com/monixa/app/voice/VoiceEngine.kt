package com.monixa.app.voice

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale

/**
 * Voice engine v0.1: Android SpeechRecognizer + TextToSpeech.
 * EXTRA_PREFER_OFFLINE is a request, not a guarantee — Google may still use cloud.
 * Full offline Whisper (sherpa-onnx) comes in a later phase; this keeps v0.1 simple and working.
 */
class VoiceEngine(private val context: Context) {
    private var tts: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    @Volatile private var ttsReady = false
    @Volatile private var pendingSpeak: String? = null

    /** Called (from a background thread) when speech finishes or fails. */
    @Volatile var onSpeakDone: (() -> Unit)? = null

    fun initTts(onReady: () -> Unit = {}) {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                // Tamil voice first — Tanglish words sound wrong with a pure English voice.
                // Falls back to Indian English, then device default, if no Tamil voice pack.
                val tamil = Locale("ta", "IN")
                val result = tts?.setLanguage(tamil)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    val indianEnglish = Locale("en", "IN")
                    val r2 = tts?.setLanguage(indianEnglish)
                    if (r2 == TextToSpeech.LANG_MISSING_DATA || r2 == TextToSpeech.LANG_NOT_SUPPORTED) {
                        tts?.language = Locale.getDefault()
                    }
                }
                // Female voice: pick a female Tamil voice if the phone has one.
                val female = tts?.voices?.firstOrNull { v ->
                    v.locale.language == "ta" && v.name.contains("female", ignoreCase = true) && !v.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                } ?: tts?.voices?.filter { it.locale.language == "ta" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                    ?.maxByOrNull { it.quality }
                if (female != null) tts?.voice = female
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(1.1f)
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) { onSpeakDone?.invoke() }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { onSpeakDone?.invoke() }
                })
                ttsReady = true
                pendingSpeak?.let { speak(it); pendingSpeak = null }
                onReady()
            }
        }
    }

    fun speak(text: String) {
        if (!ttsReady) { pendingSpeak = text; return }
        tts?.speak(TanglishToTamil.convert(text), TextToSpeech.QUEUE_FLUSH, null, "monixa-1")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    fun cancelListening() {
        recognizer?.cancel()
    }

    fun listen(
        languageTag: String,
        onResult: (String) -> Unit,
        onError: (String) -> Unit,
        onRms: (Float) -> Unit = {}
    ) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            onError("Speech recognition illa intha phone-la.")
            return
        }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
            // No EXTRA_PREFER_OFFLINE: with no offline language pack downloaded it
            // fails with ERROR_LANGUAGE_UNAVAILABLE (13) — the "Voice error: 13" bug.
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!list.isNullOrEmpty()) onResult(list[0]) else onError("Kekkala, marupadiyum sollunga.")
            }
            override fun onError(error: Int) {
                val msg = when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH -> "Kekkala, marupadiyum sollunga."
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "Pesala, orb-a tap panni pesunga."
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Mic permission allow pannunga."
                    SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT ->
                        "Internet illa, voice online-la thaan work aagum ippo."
                    12, 13 -> "Intha language voice pack illa. Phone Settings-la Google voice typing language download pannunga, illa type panni kekkalam."
                    else -> "Voice error $error, marupadiyum try pannunga."
                }
                onError(msg)
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) { onRms(rmsdB) }
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        recognizer?.startListening(intent)
    }

    fun destroy() {
        recognizer?.destroy()
        tts?.shutdown()
    }
}
