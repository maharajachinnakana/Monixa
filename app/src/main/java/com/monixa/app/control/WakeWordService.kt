package com.monixa.app.control

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import com.monixa.app.brain.Orchestrator
import java.util.Locale

/**
 * "Hey Monixa" background listening — v0.8 MVP.
 *
 * Honest limits: this is a continuous SpeechRecognizer loop in a foreground
 * service, not a true low-power wake-word chip like Siri's. It uses more
 * battery, Android shows a mic indicator + notification while it runs, and
 * recognition quality depends on Google's recognizer. A real wake-word model
 * (openWakeWord) is a later phase. The user starts/stops it; OFF mode stops it.
 */
class WakeWordService : Service() {
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val handler = Handler(Looper.getMainLooper())
    private var waitingForCommand = false
    private var stopped = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("Monixa listening")
            .setContentText("\"Hey Monixa\" nu koopidunga")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .build()
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                startForeground(1, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
            } else {
                startForeground(1, notification)
            }
        } catch (e: Exception) {
            // Mic permission missing (Android 14 throws). Stop cleanly instead of crashing.
            stopSelf()
            return
        }
        running = true
        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale("ta", "IN"))
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.language = Locale("en", "IN")
                }
                val female = tts?.voices?.firstOrNull { v ->
                    v.locale.language == "ta" && v.name.contains("female", ignoreCase = true) && !v.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED)
                } ?: tts?.voices?.filter { it.locale.language == "ta" && !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
                    ?.maxByOrNull { it.quality }
                if (female != null) tts?.voice = female
                tts?.setSpeechRate(0.95f)
                tts?.setPitch(1.1f)
            }
        }
        startListening()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(CHANNEL_ID, "Monixa listening", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun startListening() {
        if (stopped) return
        if (MonixaControl(this).isOff()) { stopSelf(); return }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) { stopSelf(); return }
        recognizer?.destroy()
        recognizer = SpeechRecognizer.createSpeechRecognizer(this)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, com.monixa.app.memory.MemoryStore(this@WakeWordService).getVoiceLang())
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }
        recognizer?.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.lowercase()?.trim().orEmpty()
                handleHeard(heard)
            }
            override fun onError(error: Int) {
                // 6 = speech timeout, 7 = no match: normal in a listening loop, just restart.
                // 9 = permission: stop, user must allow mic.
                if (error == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) { stopSelf(); return }
                handler.postDelayed({ startListening() }, 600)
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        try {
            recognizer?.startListening(intent)
        } catch (e: Exception) {
            handler.postDelayed({ startListening() }, 1000)
        }
    }

    private fun handleHeard(heard: String) {
        if (heard.isBlank()) { startListening(); return }
        if (waitingForCommand) {
            waitingForCommand = false
            answerCommand(heard)
            return
        }
        // Recognizer often hears "Monixa" as monika/monica/monisha — accept variants.
        val variants = listOf(
            "monixa", "monika", "monica", "monisha", "monexa", "monisa",
            "மோனிக்சா", "மோனிகா", "மோனிஷா", "மோனிக்ஸா", "മോണിക്സ", "മോണിക", "മോണിഷ"
        )
        var idx = -1
        var matched = ""
        for (v in variants) {
            val i = heard.indexOf(v)
            if (i >= 0) { idx = i; matched = v; break }
        }
        if (idx < 0) { startListening(); return }
        val command = heard.substring(idx + matched.length).trim().trimStart(',', ':', '-').trim()
        if (command.isBlank()) {
            waitingForCommand = true
            MonixaOverlay.showBars(this)
            speakThenListen("Sollunga, naan kekkuren.")
        } else {
            answerCommand(command)
        }
    }

    private fun answerCommand(command: String) {
        Thread {
            val reply = try {
                Orchestrator(this).answer(command).text
            } catch (e: Exception) {
                "Sorry, error aachu."
            }
            handler.post { MonixaOverlay.showReply(this, reply); speakThenListen(reply.take(500)) }
        }.start()
    }

    private fun speakThenListen(text: String) {
        tts?.speak(com.monixa.app.voice.TanglishToTamil.convert(text), TextToSpeech.QUEUE_FLUSH, null, "monixa-wake")
        // Rough wait for speech to finish before listening again (avoids hearing itself).
        val waitMs = (text.length * 70L).coerceIn(1500L, 12000L)
        handler.postDelayed({ startListening() }, waitMs)
    }

    override fun onDestroy() {
        running = false
        stopped = true
        handler.removeCallbacksAndMessages(null)
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "monixa_listening"
        /** True while the "Hey Monixa" service is alive, so the UI switch shows the real state. */
        @Volatile var running: Boolean = false
    }
}
