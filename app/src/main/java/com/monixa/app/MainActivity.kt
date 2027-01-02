package com.monixa.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.monixa.app.brain.Orchestrator
import com.monixa.app.brain.Reply
import com.monixa.app.control.MonixaAccessibilityService
import com.monixa.app.control.MonixaControl
import com.monixa.app.control.MonixaMode
import com.monixa.app.control.WakeWordService
import com.monixa.app.ui.AuroraBackground
import com.monixa.app.ui.CloseIcon
import com.monixa.app.ui.MX
import com.monixa.app.ui.MicIcon
import com.monixa.app.ui.MonixaBars
import com.monixa.app.ui.MonixaLogo
import com.monixa.app.ui.MonixaTheme
import com.monixa.app.ui.SendIcon
import com.monixa.app.ui.SettingsSheet
import com.monixa.app.ui.StopIcon
import com.monixa.app.ui.VoiceState
import com.monixa.app.ui.glass
import com.monixa.app.voice.VoiceEngine
import com.monixa.app.knowledge.PackUpdater

/**
 * v1.4 — Apple-style glass minimal UI.
 * Home = one orb + one input pill. Everything else (mode, language, permissions,
 * keys, memory) is inside the Settings sheet behind the sliders button.
 * Voice callbacks are not Compose code, so UI state lives here in the Activity.
 */
class MainActivity : ComponentActivity() {
    private lateinit var orchestrator: Orchestrator
    private lateinit var voice: VoiceEngine
    private lateinit var control: MonixaControl

    private var voiceState by mutableStateOf(VoiceState.IDLE)
    private var micLevel by mutableStateOf(0f)
    private var heard by mutableStateOf("")
    private var answer by mutableStateOf("")
    private var saveable by mutableStateOf(false)
    private var savedOnce by mutableStateOf(false)
    private var showCard by mutableStateOf(false)
    private var online by mutableStateOf(false)
    private var mode by mutableStateOf(MonixaMode.SILENT)
    private var voiceLang by mutableStateOf("en-IN")
    private var wakeOn by mutableStateOf(false)
    private var screenOn by mutableStateOf(false)
    private var controlOn by mutableStateOf(false)
    private var showSettings by mutableStateOf(false)
    private var input by mutableStateOf("")

    private var afterMicGranted: (() -> Unit)? = null

    // English practice / quiz: after Monixa finishes speaking, listen again by itself.
    private var autoListenNext = false
    private var practiceEnglish = false

    private val micPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val next = afterMicGranted
        afterMicGranted = null
        if (granted) next?.invoke() else toast("Mic permission venum, appo thaan pesa mudiyum.")
    }

    private val notificationPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        orchestrator = Orchestrator(this)
        control = MonixaControl(this)
        voice = VoiceEngine(this)
        voice.initTts()
        voice.onSpeakDone = {
            runOnUiThread {
                if (voiceState == VoiceState.SPEAKING) voiceState = VoiceState.IDLE
                if (autoListenNext && !control.isOff()) {
                    autoListenNext = false
                    startListening()
                }
            }
        }
        // Silent, once a day, Wi-Fi only: fetch better skill packs.
        Thread { try { PackUpdater(this).autoIfDue() } catch (e: Exception) { } }.start()
        window.statusBarColor = 0xFF05060A.toInt()
        window.navigationBarColor = 0xFF05060A.toInt()
        refreshState()

        // Reminders and the listening notification need this on Android 13+.
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
        setContent { MonixaTheme { HomeScreen() } }
    }

    override fun onResume() {
        super.onResume()
        refreshState()
    }

    override fun onDestroy() {
        voice.destroy()
        super.onDestroy()
    }

    private fun refreshState() {
        mode = control.mode()
        online = orchestrator.isOnline()
        voiceLang = orchestrator.memoryStore().getVoiceLang()
        wakeOn = WakeWordService.running
        screenOn = control.screenAccess()
        controlOn = control.phoneControl()
    }

    private fun toast(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()

    private fun withMic(block: () -> Unit) {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            block()
        } else {
            afterMicGranted = block
            micPermission.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun showMessage(text: String) {
        heard = ""
        answer = text
        saveable = false
        savedOnce = false
        showCard = true
    }

    private fun ask(text: String) {
        val q = text.trim()
        if (q.isEmpty()) return
        if (control.isOff()) {
            voiceState = VoiceState.IDLE
            showMessage("Monixa OFF-la irukku. Settings-la Silent illa Sound select pannunga.")
            return
        }
        voiceState = VoiceState.THINKING
        heard = q
        answer = ""
        showCard = true
        saveable = false
        savedOnce = false
        // Network calls must not run on the main thread.
        Thread {
            val reply: Reply = try {
                orchestrator.answer(q)
            } catch (e: Exception) {
                Reply("Sorry, oru error aachu: ${e.message}", "offline")
            }
            runOnUiThread {
                answer = reply.text
                saveable = reply.saveable
                online = orchestrator.isOnline()
                practiceEnglish = reply.english && reply.autoListen
                autoListenNext = reply.autoListen
                if (control.canSpeakWhenAsked()) {
                    voiceState = VoiceState.SPEAKING
                    voice.speak((reply.spoken ?: reply.text).take(900), forceEnglish = reply.english)
                } else {
                    autoListenNext = false
                    voiceState = VoiceState.IDLE
                }
            }
        }.start()
    }

    private fun startListening() {
        if (control.isOff()) {
            showMessage("Monixa OFF-la irukku. Settings-la Silent illa Sound select pannunga.")
            return
        }
        withMic {
            voice.stopSpeaking()
            voiceState = VoiceState.LISTENING
            micLevel = 0f
            voice.listen(
                if (practiceEnglish) "en-IN" else orchestrator.memoryStore().getVoiceLang(),
                onResult = { text ->
                    micLevel = 0f
                    ask(text)
                },
                onError = { err ->
                    micLevel = 0f
                    voiceState = VoiceState.IDLE
                    showMessage(err)
                },
                onRms = { db -> micLevel = ((db + 2f) / 12f).coerceIn(0f, 1f) }
            )
        }
    }

    private fun onOrbTap() {
        when (voiceState) {
            VoiceState.IDLE -> startListening()
            VoiceState.LISTENING -> {
                autoListenNext = false
                voice.cancelListening()
                micLevel = 0f
                voiceState = VoiceState.IDLE
            }
            VoiceState.SPEAKING -> {
                autoListenNext = false
                voice.stopSpeaking()
                voiceState = VoiceState.IDLE
            }
            VoiceState.THINKING -> {}
        }
    }

    private fun sendTyped() {
        val t = input
        input = ""
        ask(t)
    }

    private fun changeMode(m: MonixaMode) {
        control.setMode(m)
        mode = m
        if (m == MonixaMode.OFF) {
            // OFF is a real kill switch: stop listening, speaking and the background service now.
            voice.cancelListening()
            voice.stopSpeaking()
            voiceState = VoiceState.IDLE
            micLevel = 0f
            stopService(Intent(this, WakeWordService::class.java))
            wakeOn = false
        }
    }

    private fun setWake(enabled: Boolean) {
        if (!enabled) {
            stopService(Intent(this, WakeWordService::class.java))
            wakeOn = false
            return
        }
        if (control.isOff()) {
            toast("Monixa OFF-la irukku. Mudhalla Silent illa Sound select pannunga.")
            return
        }
        withMic {
            ContextCompat.startForegroundService(this, Intent(this, WakeWordService::class.java))
            wakeOn = true
        }
    }

    private fun setScreen(enabled: Boolean) {
        control.setScreenAccess(enabled)
        screenOn = enabled
        if (enabled && MonixaAccessibilityService.instance == null) {
            toast("Accessibility settings-la Monixa ON pannunga.")
        }
    }

    private fun setControl(enabled: Boolean) {
        control.setPhoneControl(enabled)
        controlOn = enabled
        if (enabled && MonixaAccessibilityService.instance == null) {
            toast("Accessibility settings-la Monixa ON pannunga.")
        }
    }

    private fun saveAnswer() {
        orchestrator.memoryStore().saveFact(answer.take(500))
        savedOnce = true
    }

    // ------------------------------------------------------------------ UI

    @Composable
    private fun HomeScreen() {
        val haptic = LocalHapticFeedback.current
        Box(Modifier.fillMaxSize()) {
            AuroraBackground()
            Column(
                Modifier.fillMaxSize().padding(horizontal = 20.dp).padding(top = 14.dp, bottom = 14.dp)
            ) {
                TopBar()
                // Card closed: bars big in the middle. Card open: bars shrink into the top ~22%,
                // the answer box gets the remaining ~78%.
                val barsWidth by animateFloatAsState(if (showCard) 0.5f else 1f, tween(350), label = "barsWidth")
                Column(
                    Modifier.weight(1f).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Column(
                        Modifier.weight(if (showCard) 0.22f else 1f).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        MonixaBars(
                            state = voiceState,
                            level = micLevel,
                            modifier = Modifier.fillMaxWidth(barsWidth).padding(horizontal = 4.dp).clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                onOrbTap()
                            }
                        )
                        Spacer(Modifier.height(if (showCard) 4.dp else 0.dp))
                        Text(
                            text = caption(),
                            color = MX.TextDim,
                            fontSize = if (showCard) 12.sp else 15.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                    if (showCard) {
                        Spacer(Modifier.height(8.dp))
                        Box(Modifier.weight(0.78f).fillMaxWidth().padding(bottom = 10.dp)) { AnswerCard() }
                    }
                }
                InputBar()
            }
            if (showSettings) {
                SettingsSheet(
                    memory = orchestrator.memoryStore(),
                    mode = mode,
                    onMode = { changeMode(it) },
                    voiceLang = voiceLang,
                    onLang = {
                        orchestrator.memoryStore().setVoiceLang(it)
                        voiceLang = it
                    },
                    wakeOn = wakeOn,
                    onWake = { setWake(it) },
                    screenOn = screenOn,
                    onScreen = { setScreen(it) },
                    controlOn = controlOn,
                    onControl = { setControl(it) },
                    onOpenAccessibility = {
                        startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    },
                    onOpenOverlay = {
                        startActivity(
                            Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName"))
                        )
                    },
                    onGetGeminiKey = {
                        startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://aistudio.google.com/app/apikey")))
                    },
                    onDismiss = {
                        showSettings = false
                        refreshState()
                    }
                )
            }
        }
    }

    private fun caption(): String = when (voiceState) {
        VoiceState.IDLE -> if (mode == MonixaMode.OFF) "Monixa is off" else "Tap to talk"
        VoiceState.LISTENING -> "Listening…"
        VoiceState.THINKING -> "Thinking…"
        VoiceState.SPEAKING -> "Speaking — tap to stop"
    }

    @Composable
    private fun TopBar() {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            // Logo + MONIXA letters = the menu button (no box around it).
            Row(
                Modifier.clip(RoundedCornerShape(12.dp)).clickable { showSettings = true }.padding(vertical = 6.dp, horizontal = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MonixaLogo(Modifier.width(44.dp))
                Spacer(Modifier.width(12.dp))
                Text(
                    "MONIXA",
                    style = TextStyle(
                        brush = Brush.horizontalGradient(listOf(MX.Sky, MX.Violet)),
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium,
                        letterSpacing = 5.sp
                    )
                )
            }
            Spacer(Modifier.weight(1f))
            StatusPill()
        }
    }

    @Composable
    private fun StatusPill() {
        val label = when {
            mode == MonixaMode.OFF -> "Off"
            online -> "Online"
            else -> "Offline"
        }
        val dot = when {
            mode == MonixaMode.OFF -> MX.Danger
            online -> Color(0xFF4ADE80)
            else -> Color(0xFFFBBF24)
        }
        Row(
            Modifier.glass(RoundedCornerShape(50)).padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(7.dp).clip(CircleShape).background(dot))
            Spacer(Modifier.width(7.dp))
            Text(label, color = MX.TextDim, fontSize = 12.sp)
        }
    }

    @Composable
    private fun AnswerCard() {
        Column(
            Modifier.fillMaxSize().glass(RoundedCornerShape(24.dp), strong = true).padding(18.dp)
        ) {
            if (heard.isNotBlank()) {
                Text(heard, color = MX.TextFaint, fontSize = 13.sp, maxLines = 2)
                Spacer(Modifier.height(6.dp))
            }
            Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
                Text(
                    text = if (answer.isBlank()) "…" else answer,
                    color = MX.Text,
                    fontSize = 17.sp,
                    lineHeight = 24.sp
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (saveable && answer.isNotBlank()) {
                    Box(
                        Modifier.glass(RoundedCornerShape(50))
                            .clickable { if (!savedOnce) saveAnswer() }
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            if (savedOnce) "Saved ✓" else "Save to memory",
                            color = if (savedOnce) MX.Sky else MX.TextDim,
                            fontSize = 13.sp
                        )
                    }
                }
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier.size(32.dp).clickable { showCard = false },
                    contentAlignment = Alignment.Center
                ) { CloseIcon(MX.TextDim) }
            }
        }
    }

    @Composable
    private fun InputBar() {
        Row(
            Modifier.fillMaxWidth()
                .glass(RoundedCornerShape(32.dp), strong = true)
                .padding(start = 20.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = input,
                onValueChange = { input = it },
                singleLine = true,
                textStyle = TextStyle(color = MX.Text, fontSize = 16.sp),
                cursorBrush = SolidColor(MX.Sky),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { sendTyped() }),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (input.isEmpty()) Text("Ask Monixa…", color = MX.TextFaint, fontSize = 16.sp)
                        inner()
                    }
                }
            )
            Spacer(Modifier.width(8.dp))
            if (input.isBlank()) {
                RoundButton(onClick = { onOrbTap() }) {
                    if (voiceState == VoiceState.LISTENING) StopIcon(MX.BgMid) else MicIcon(MX.BgMid)
                }
            } else {
                RoundButton(onClick = { sendTyped() }) { SendIcon(MX.BgMid) }
            }
        }
    }

    @Composable
    private fun RoundButton(onClick: () -> Unit, content: @Composable () -> Unit) {
        Box(
            Modifier.size(44.dp).clip(CircleShape)
                .background(Brush.linearGradient(listOf(MX.Sky, MX.Violet)))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { content() }
    }
}
