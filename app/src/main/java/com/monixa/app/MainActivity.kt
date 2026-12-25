package com.monixa.app

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.monixa.app.brain.Orchestrator
import com.monixa.app.control.MonixaControl
import com.monixa.app.control.MonixaMode
import com.monixa.app.voice.VoiceEngine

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
        var answer by remember { mutableStateOf("Vanakkam! Naan Monixa. Pesunga, illa type pannunga.") }
        var mode by remember { mutableStateOf(if (orchestrator.isOnline()) "online" else "offline") }
        var apiKey by remember { mutableStateOf(orchestrator.memoryStore().getApiKey()) }
        var listening by remember { mutableStateOf(false) }
        var controlMode by remember { mutableStateOf(control.mode()) }

        fun ask(text: String) {
            if (text.isBlank()) return
            if (control.isOff()) {
                answer = "Monixa OFF-la irukku. Dashboard-la SILENT illa SOUND select pannunga."
                return
            }
            val (reply, usedMode) = orchestrator.answer(text)
            answer = reply
            mode = usedMode
            if (control.canSpeakWhenAsked()) voice.speak(reply.take(500))
        }

        MaterialTheme {
            Column(modifier = Modifier.fillMaxSize().padding(20.dp)) {
                Text("MONIXA", style = MaterialTheme.typography.headlineMedium)
                Text(if (mode == "online") "Online mode — internet + Gemini" else "Offline mode — internet illa, local brain", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
                Row {
                    Button(onClick = { control.setMode(MonixaMode.SILENT); controlMode = MonixaMode.SILENT; answer = "Silent mode: koopitta mattum pesuven." }) { Text("Silent") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { control.setMode(MonixaMode.SOUND); controlMode = MonixaMode.SOUND; answer = "Sound mode: suggestion kudukkalam, pesalam." }) { Text("Sound") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = { control.setMode(MonixaMode.OFF); controlMode = MonixaMode.OFF; voice.destroy(); answer = "Monixa OFF. Ellam stop." }) { Text("OFF") }
                }
                Text("Control: $controlMode", style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(16.dp))
                Text(answer, modifier = Modifier.weight(1f))
                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    label = { Text("Kelunga... / Ask...") },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    Button(onClick = { ask(input); input = "" }) { Text("Ask") }
                    Spacer(Modifier.width(8.dp))
                    Button(onClick = {
                        listening = true
                        voice.listen("en-IN", onResult = { heard ->
                            listening = false
                            input = heard
                            ask(heard)
                        }, onError = { err ->
                            listening = false
                            answer = err
                        })
                    }) { Text(if (listening) "Listening..." else "🎤 Pesunga") }
                }
                Spacer(Modifier.height(16.dp))
                Text("Settings — Gemini API key (online-ku mattum, optional)", style = MaterialTheme.typography.bodyMedium)
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("Gemini API key") },
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    orchestrator.memoryStore().setApiKey(apiKey)
                    answer = "API key save panniten. Internet iruntha online mode work aagum."
                }) { Text("Save key") }
            }
        }
    }
}
