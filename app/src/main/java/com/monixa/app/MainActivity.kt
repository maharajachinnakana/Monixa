package com.monixa.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.monixa.app.brain.Orchestrator
import com.monixa.app.control.MonixaControl
import com.monixa.app.control.MonixaMode
import com.monixa.app.control.WakeWordService
import com.monixa.app.voice.VoiceEngine

/**
 * v0.6 Siri-like voice-first UI.
 * Dashboard is only for manual control: Silent / Sound / OFF.
 * Everything else is voice-first: big orb, tap to talk, orb animates while listening/speaking.
 * Answers open in a bottom popup card. Text, voice and image input live inside that popup.
 * Image analysis is v0.7 — v0.6 only picks and shows the image.
 */
enum class VoiceState { IDLE, LISTENING, THINKING, SPEAKING }

class MainActivity : ComponentActivity() {
    private lateinit var orchestrator: Orchestrator
    private lateinit var voice: VoiceEngine
    private lateinit var control: MonixaControl

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orchestrator = Orchestrator(this)
        control = MonixaControl(this)
        voice = VoiceEngine(this)
        voice.initTts()
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
        setContent { MonixaScreen() }
    }

    override fun onDestroy() {
        voice.destroy()
        super.onDestroy()
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    fun MonixaScreen() {
        var input by remember { mutableStateOf("") }
        var answer by remember { mutableStateOf("Vanakkam! Naan Monixa. Orb-a tap panni pesunga.") }
        var mode by remember { mutableStateOf(if (orchestrator.isOnline()) "online" else "offline") }
        var apiKey by remember { mutableStateOf(orchestrator.memoryStore().getApiKey()) }
        var openRouterKey by remember { mutableStateOf(orchestrator.memoryStore().getOpenRouterKey()) }
        var groqKey by remember { mutableStateOf(orchestrator.memoryStore().getGroqKey()) }
        var controlMode by remember { mutableStateOf(control.mode()) }
        var voiceState by remember { mutableStateOf(VoiceState.IDLE) }
        var showAnswer by remember { mutableStateOf(false) }
        var showSettings by remember { mutableStateOf(false) }
        var listeningOn by remember { mutableStateOf(false) }
        var screenOn by remember { mutableStateOf(control.screenAccess()) }
        var phoneControlOn by remember { mutableStateOf(control.phoneControl()) }
        var pickedImage by remember { mutableStateOf<Uri?>(null) }

        // Must use rememberLauncherForActivityResult inside Compose. Calling the
        // Activity's registerForActivityResult during composition crashes on launch
        // ("must call register before they are STARTED").
        val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
            pickedImage = uri
            if (uri != null) {
                answer = "Image receive panniten. Image analysis v0.7-la varum — ippo text/voice-la kekkalam."
                showAnswer = true
            }
        }

        val infinite = rememberInfiniteTransition(label = "orb")
        val pulse by infinite.animateFloat(
            initialValue = 1f,
            targetValue = if (voiceState == VoiceState.IDLE) 1f else 1.18f,
            animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
            label = "pulse"
        )
        val statusText = when (voiceState) {
            VoiceState.IDLE -> "Tap the orb and speak"
            VoiceState.LISTENING -> "Listening..."
            VoiceState.THINKING -> "Thinking..."
            VoiceState.SPEAKING -> "Monixa speaking..."
        }

        fun ask(text: String) {
            if (text.isBlank()) return
            if (control.isOff()) {
                answer = "Monixa OFF-la irukku. SILENT illa SOUND select pannunga."
                showAnswer = true
                voiceState = VoiceState.IDLE
                return
            }
            voiceState = VoiceState.THINKING
            // Online brains do network calls — must not run on the main thread
            // (NetworkOnMainThreadException crashes the app when asking online).
            Thread {
                val (reply, usedMode) = try {
                    orchestrator.answer(text)
                } catch (e: Exception) {
                    "Sorry, oru error aachu: ${e.message}" to "offline"
                }
                runOnUiThread {
                    answer = reply
                    mode = usedMode
                    showAnswer = true
                    if (control.canSpeakWhenAsked()) {
                        voiceState = VoiceState.SPEAKING
                        voice.speak(reply.take(500))
                        voiceState = VoiceState.IDLE
                    } else {
                        voiceState = VoiceState.IDLE
                    }
                }
            }.start()
        }

        fun startListening() {
            if (control.isOff()) {
                answer = "Monixa OFF-la irukku. SILENT illa SOUND select pannunga."
                showAnswer = true
                return
            }
            voiceState = VoiceState.LISTENING
            voice.listen("en-IN", onResult = { heard ->
                input = heard
                answer = "Neenga sonnadhu: $heard"
                showAnswer = true
                ask(heard)
            }, onError = { err ->
                voiceState = VoiceState.IDLE
                answer = err
                showAnswer = true
            })
        }

        MaterialTheme {
            Column(
                modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("MONIXA", style = MaterialTheme.typography.titleLarge)
                    Text(if (mode == "online") "Online" else "Offline", style = MaterialTheme.typography.bodyMedium)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { control.setMode(MonixaMode.SILENT); controlMode = MonixaMode.SILENT }) { Text("Silent") }
                    Button(onClick = { control.setMode(MonixaMode.SOUND); controlMode = MonixaMode.SOUND }) { Text("Sound") }
                    Button(onClick = { control.setMode(MonixaMode.OFF); controlMode = MonixaMode.OFF; voiceState = VoiceState.IDLE }) { Text("OFF") }
                }
                Text("Control: $controlMode", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(32.dp))
                Box(
                    modifier = Modifier.size(200.dp).scale(pulse)
                        .clip(CircleShape)
                        .background(Color(0xFF7C4DFF))
                        .clickable { startListening() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("🎤", style = MaterialTheme.typography.displayMedium)
                }
                Spacer(Modifier.height(16.dp))
                Text(statusText, style = MaterialTheme.typography.bodyLarge)
                Text("Tap orb to talk — Siri maari", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(12.dp))
                Button(onClick = {
                    listeningOn = !listeningOn
                    val svc = Intent(this@MainActivity, WakeWordService::class.java)
                    if (listeningOn) {
                        ContextCompat.startForegroundService(this@MainActivity, svc)
                        answer = "\"Hey Monixa\" listening ON. App-a close pannalum, koopitta pesuven. Battery konjam adhigam use aagum."
                    } else {
                        stopService(svc)
                        answer = "\"Hey Monixa\" listening OFF."
                    }
                    showAnswer = true
                }) { Text(if (listeningOn) "Hey Monixa listening: ON" else "Hey Monixa listening: OFF") }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        screenOn = !screenOn
                        control.setScreenAccess(screenOn)
                        answer = if (screenOn) "Screen paakka permission ON. \"Screen-la enna irukku\" nu kelunga." else "Screen paakka permission OFF. Screen data clear panniten."
                        showAnswer = true
                    }) { Text(if (screenOn) "Screen paakka: ON" else "Screen paakka: OFF") }
                    Button(onClick = {
                        phoneControlOn = !phoneControlOn
                        control.setPhoneControl(phoneControlOn)
                        answer = if (phoneControlOn) "Phone control ON. \"Click Save\", \"scroll down\", \"back po\" nu sollalam." else "Phone control OFF. Click/scroll panna maaten."
                        showAnswer = true
                    }) { Text(if (phoneControlOn) "Phone control: ON" else "Phone control: OFF") }
                }
                TextButton(onClick = {
                    startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS))
                }) { Text("Phone Accessibility settings open pannu") }
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = { showSettings = !showSettings }) {
                    Text(if (showSettings) "Hide settings" else "Settings — Gemini free key")
                }
                if (showSettings) {
                    Text("Free key: aistudio.google.com → Get API key → Create. Card vendaam.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = apiKey,
                        onValueChange = { apiKey = it },
                        label = { Text("Gemini API key") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = openRouterKey,
                        onValueChange = { openRouterKey = it },
                        label = { Text("OpenRouter key (backup, free)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = groqKey,
                        onValueChange = { groqKey = it },
                        label = { Text("Groq key (backup, free)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            orchestrator.memoryStore().setApiKey(apiKey)
                            orchestrator.memoryStore().setOpenRouterKey(openRouterKey)
                            orchestrator.memoryStore().setGroqKey(groqKey)
                            answer = if (orchestrator.memoryStore().getApiKey().isNotBlank()) "Gemini key save aachu. Ippo online kelvi kekkalam." else "Gemini key save aagala — key box-la paste panni Save keys tap pannunga."
                            showAnswer = true
                        }) { Text("Save keys") }
                        Button(onClick = {
                            val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey"))
                            startActivity(i)
                        }) { Text("Get free key") }
                    }
                }
                Spacer(Modifier.height(16.dp))
                if (showAnswer) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(answer)
                            if (pickedImage != null) {
                                Spacer(Modifier.height(8.dp))
                                Text("Image selected: ${pickedImage?.lastPathSegment}", style = MaterialTheme.typography.bodySmall)
                            }
                            Spacer(Modifier.height(12.dp))
                            OutlinedTextField(
                                value = input,
                                onValueChange = { input = it },
                                label = { Text("Type here...") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(onClick = { ask(input); input = "" }) { Text("Ask") }
                                Button(onClick = { startListening() }) { Text("🎤 Speak") }
                                Button(onClick = { imagePicker.launch("image/*") }) { Text("Image") }
                                TextButton(onClick = { showAnswer = false }) { Text("Close") }
                            }
                        }
                    }
                }
            }
        }
    }
}
