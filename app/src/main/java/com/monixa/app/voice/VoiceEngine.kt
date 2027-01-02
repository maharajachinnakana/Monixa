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
    private var ttsTa: TextToSpeech? = null
    private var ttsEn: TextToSpeech? = null
    private var recognizer: SpeechRecognizer? = null
    private val slang = SlangStore(context)
    @Volatile private var readyTa = false
    @Volatile private var readyEn = false
    @Volatile private var pendingSpeak: Pair<String, Boolean>? = null
    @Volatile private var generation = 0

    /** Called (from a background thread) when speech finishes or fails. */
    @Volatile var onSpeakDone: (() -> Unit)? = null

    private fun ready(): Boolean = readyEn || readyTa

    private fun pickVoice(t: TextToSpeech, lang: String) {
        val usable = t.voices?.filter {
            it.locale.language == lang && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
        }.orEmpty()
        val best = usable.firstOrNull { it.name.contains("female", ignoreCase = true) }
            ?: usable.maxByOrNull { it.quality }
        if (best != null) t.voice = best
    }

    private fun buildTts(locale: Locale, onOk: (TextToSpeech) -> Unit) {
        var holder: TextToSpeech? = null
        holder = TextToSpeech(context) { status ->
            val t = holder
            if (status != TextToSpeech.SUCCESS || t == null) return@TextToSpeech
            val r = t.setLanguage(locale)
            if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) return@TextToSpeech
            pickVoice(t, locale.language)
            t.setSpeechRate(0.95f)
            t.setPitch(1.05f)
            t.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) { nextSegment(utteranceId) }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) { nextSegment(utteranceId) }
            })
            onOk(t)
        }
    }

    /**
     * Two voices: Tamil voice for Tamil-script text, Indian-English voice for English.
     * If one of them is missing on the phone, the other reads everything.
     */
    fun initTts(onReady: () -> Unit = {}) {
        buildTts(Locale("ta", "IN")) { t ->
            ttsTa = t; readyTa = true; flushPending(); onReady()
        }
        buildTts(Locale("en", "IN")) { t ->
            ttsEn = t; readyEn = true; flushPending()
        }
    }

    private fun flushPending() {
        val p = pendingSpeak ?: return
        if (!ready()) return
        pendingSpeak = null
        speak(p.first, p.second)
    }

    // ---- speech queue (chain of segments, each with its own voice) ----
    private var queue: List<LangSplit.Seg> = emptyList()
    private var index = 0

    /** [forceEnglish] = read everything with the English voice (English practice mode). */
    fun speak(text: String, forceEnglish: Boolean = false) {
        if (!ready()) { pendingSpeak = text to forceEnglish; return }
        generation++
        ttsTa?.stop(); ttsEn?.stop()
        val prepared = slang.applySay(if (forceEnglish) text else TanglishToTamil.convert(text))
        queue = if (forceEnglish) listOf(LangSplit.Seg(prepared, "en")) else LangSplit.split(prepared)
        index = 0
        if (queue.isEmpty()) { onSpeakDone?.invoke(); return }
        playCurrent()
    }

    private fun playCurrent() {
        val seg = queue.getOrNull(index)
        if (seg == null) { onSpeakDone?.invoke(); return }
        val want = if (seg.lang == "ta") ttsTa ?: ttsEn else ttsEn ?: ttsTa
        if (want == null) { onSpeakDone?.invoke(); return }
        val id = "mx-$generation-$index"
        // Android limits one utterance to ~4000 chars; segments are sentence sized here.
        val text = if (seg.text.length > 3900) seg.text.substring(0, 3900) else seg.text
        val res = want.speak(text, TextToSpeech.QUEUE_FLUSH, null, id)
        if (res == TextToSpeech.ERROR) { index++; playCurrent() }
    }

    private fun nextSegment(utteranceId: String?) {
        val id = utteranceId ?: return
        val parts = id.split("-")
        if (parts.size != 3 || parts[1].toIntOrNull() != generation) return // stale (stopped/replaced)
        index = (parts[2].toIntOrNull() ?: index) + 1
        if (index >= queue.size) onSpeakDone?.invoke() else playCurrent()
    }

    fun stopSpeaking() {
        generation++
        ttsTa?.stop(); ttsEn?.stop()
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
            if (android.os.Build.VERSION.SDK_INT >= 33) {
                val bias = slang.biasWords()
                if (bias.isNotEmpty()) putStringArrayListExtra(RecognizerIntent.EXTRA_BIASING_STRINGS, ArrayList(bias))
            }
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                if (!list.isNullOrEmpty()) onResult(slang.applyFixes(list[0])) else onError("Kekkala, marupadiyum sollunga.")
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
        ttsTa?.shutdown(); ttsEn?.shutdown()
    }
}
