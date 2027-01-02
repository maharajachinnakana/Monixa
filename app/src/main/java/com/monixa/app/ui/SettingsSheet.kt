package com.monixa.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monixa.app.control.MonixaMode
import com.monixa.app.brain.LocalLlm
import com.monixa.app.knowledge.PackStore
import com.monixa.app.knowledge.PackUpdater
import com.monixa.app.memory.MemoryStore
import com.monixa.app.voice.SlangStore

@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        color = MX.TextFaint,
        fontSize = 11.sp,
        letterSpacing = 1.6.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp)
    )
}

@Composable
private fun Chip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .then(if (selected) Modifier.background(MX.Sky.copy(alpha = 0.22f), shape) else Modifier.glass(shape))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 11.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            color = if (selected) MX.Sky else MX.TextDim,
            fontSize = 14.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@Composable
private fun ToggleRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = MX.Text, fontSize = 15.sp)
            Text(subtitle, color = MX.TextFaint, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MX.Sky.copy(alpha = 0.85f),
                uncheckedThumbColor = Color(0xCCFFFFFF),
                uncheckedTrackColor = Color(0x33FFFFFF),
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().glass(RoundedCornerShape(16.dp)).clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = MX.Text, fontSize = 15.sp, modifier = Modifier.weight(1f))
        Text("›", color = MX.TextFaint, fontSize = 20.sp)
    }
}

@Composable
private fun GlassField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    secret: Boolean = false
) {
    Column(Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
        Text(label, color = MX.TextDim, fontSize = 12.sp, modifier = Modifier.padding(start = 4.dp, bottom = 4.dp))
        Box(
            Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 13.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = MX.Text, fontSize = 15.sp),
                cursorBrush = SolidColor(MX.Sky),
                visualTransformation = if (secret) PasswordVisualTransformation() else VisualTransformation.None,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

/** Everything that used to be in the cluttered menu card lives here, behind the sliders button. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    memory: MemoryStore,
    mode: MonixaMode,
    onMode: (MonixaMode) -> Unit,
    voiceLang: String,
    onLang: (String) -> Unit,
    wakeOn: Boolean,
    onWake: (Boolean) -> Unit,
    screenOn: Boolean,
    onScreen: (Boolean) -> Unit,
    controlOn: Boolean,
    onControl: (Boolean) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenOverlay: () -> Unit,
    onGetGeminiKey: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var gemini by remember { mutableStateOf(memory.getApiKey()) }
    var openRouter by remember { mutableStateOf(memory.getOpenRouterKey()) }
    var groq by remember { mutableStateOf(memory.getGroqKey()) }
    var tavily by remember { mutableStateOf(memory.getTavilyKey()) }
    var facts by remember { mutableStateOf(memory.allFacts().toList()) }
    val slang = remember { SlangStore(context) }
    var learnOn by remember { mutableStateOf(slang.learningOn()) }
    var slangTick by remember { mutableStateOf(0) }
    var packs by remember { mutableStateOf(PackStore(context).teachPacks()) }
    var updating by remember { mutableStateOf(false) }
    var llmTick by remember { mutableStateOf(0) }
    var llmBusy by remember { mutableStateOf(false) }
    val llmInstalled = remember(llmTick) { LocalLlm.installed(context) }
    // While a download runs, refresh the progress text twice a second.
    androidx.compose.runtime.LaunchedEffect(llmBusy) {
        while (llmBusy) {
            kotlinx.coroutines.delay(500)
            llmTick++
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MX.Sheet
    ) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp)
        ) {
            Text("Settings", color = MX.Text, fontSize = 24.sp, fontWeight = FontWeight.Light)

            SectionTitle("Mode")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Chip("Silent", mode == MonixaMode.SILENT, { onMode(MonixaMode.SILENT) }, Modifier.weight(1f))
                Chip("Sound", mode == MonixaMode.SOUND, { onMode(MonixaMode.SOUND) }, Modifier.weight(1f))
                Chip("Off", mode == MonixaMode.OFF, { onMode(MonixaMode.OFF) }, Modifier.weight(1f))
            }

            SectionTitle("Voice language")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Chip("English", voiceLang == "en-IN", { onLang("en-IN") }, Modifier.weight(1f))
                Chip("தமிழ்", voiceLang == "ta-IN", { onLang("ta-IN") }, Modifier.weight(1f))
                Chip("മലയാളം", voiceLang == "ml-IN", { onLang("ml-IN") }, Modifier.weight(1f))
            }

            SectionTitle("Listening and control")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow("Hey Monixa", "Listens in background. Uses more battery.", wakeOn, onWake)
                ToggleRow("Screen read", "Lets Monixa read text on screen. Never banks or passwords.", screenOn, onScreen)
                ToggleRow("Phone control", "Click, scroll, back, home. Asks before sensitive buttons.", controlOn, onControl)
                LinkRow("Accessibility settings", onOpenAccessibility)
                LinkRow("Display over other apps", onOpenOverlay)
            }

            SectionTitle("AI keys — stored encrypted on this phone")
            GlassField(gemini, { gemini = it }, "Gemini API key", secret = true)
            GlassField(openRouter, { openRouter = it }, "OpenRouter key (backup)", secret = true)
            GlassField(groq, { groq = it }, "Groq key (backup)", secret = true)
            GlassField(tavily, { tavily = it }, "Tavily key (web search)", secret = true)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Chip("Save keys", true, {
                    memory.setApiKey(gemini)
                    memory.setOpenRouterKey(openRouter)
                    memory.setGroqKey(groq)
                    memory.setTavilyKey(tavily)
                    Toast.makeText(context, "Keys saved (encrypted)", Toast.LENGTH_SHORT).show()
                }, Modifier.weight(1f))
                Chip("Get free Gemini key", false, onGetGeminiKey, Modifier.weight(1f))
            }

            SectionTitle("Skills on this phone")
            if (packs.isEmpty()) {
                Text("No skill packs found.", color = MX.TextFaint, fontSize = 14.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    packs.forEach { p ->
                        Row(
                            Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(p.title, color = MX.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text("${p.lessons.size} lessons · v${p.version}", color = MX.TextFaint, fontSize = 12.sp)
                        }
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Chip(if (updating) "Checking..." else "Update skills", false, {
                if (!updating) {
                    updating = true
                    val handler = android.os.Handler(android.os.Looper.getMainLooper())
                    Thread {
                        val msg = try { PackUpdater(context).updateNow() } catch (e: Exception) { "Update error: ${e.message}" }
                        handler.post {
                            updating = false
                            packs = PackStore(context).teachPacks()
                            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                        }
                    }.start()
                }
            })
            Text(
                "Teaching works offline. Updates come from GitHub (Wi-Fi, once a day, or tap above).",
                color = MX.TextFaint, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)
            )

            SectionTitle("Offline AI model")
            Text(
                "A small AI that runs on this phone when there is no internet. Weaker than Gemini/GPT, Tamil is basic, phone gets warm. Works on Wi-Fi or mobile data. If the connection drops, tap again and it continues.",
                color = MX.TextFaint, fontSize = 12.sp, modifier = Modifier.padding(bottom = 8.dp)
            )
            if (llmInstalled != null) {
                Row(
                    Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Installed: " + llmInstalled.label, color = MX.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                }
                Spacer(Modifier.height(8.dp))
                Chip("Delete model", false, { LocalLlm.delete(context); llmTick++ })
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LocalLlm.MODELS.forEach { m ->
                        Chip(
                            if (llmBusy) (if (LocalLlm.progress >= 0) "Downloading ${LocalLlm.progress}%" else "Please wait...")
                            else "Download: ${m.label} (~${m.approxMb} MB)",
                            false,
                            {
                                if (!llmBusy) {
                                    llmBusy = true
                                    val handler = android.os.Handler(android.os.Looper.getMainLooper())
                                    Thread {
                                        val ok = LocalLlm.download(context, m)
                                        handler.post {
                                            llmBusy = false
                                            llmTick++
                                            Toast.makeText(context, if (ok) "Offline AI ready" else LocalLlm.status, Toast.LENGTH_LONG).show()
                                        }
                                    }.start()
                                }
                            },
                            Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            SectionTitle("My slang — stays on this phone")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow(
                    "Learn my slang",
                    "Counts words you say often (never whole sentences). You approve each word.",
                    learnOn
                ) { learnOn = it; slang.setLearning(it) }
            }
            val cands = remember(slangTick) { slang.candidates() }
            val kept = remember(slangTick) { slang.keptWords().toList() }
            if (cands.isNotEmpty()) {
                Text("You say these often:", color = MX.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    cands.forEach { (w, n) ->
                        Row(
                            Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(start = 14.dp, top = 6.dp, bottom = 6.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("$w  ·  ${n}x", color = MX.Text, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Chip("Keep", true, { slang.keep(w); slangTick++ })
                            Spacer(Modifier.size(6.dp))
                            Chip("Ignore", false, { slang.ignore(w); slangTick++ })
                        }
                    }
                }
            }
            if (kept.isNotEmpty()) {
                Text("Your words:", color = MX.TextDim, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    kept.forEach { w ->
                        Row(
                            Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val meaning = slang.meaningMap()[w]
                            Text(if (meaning != null) "$w = $meaning" else w, color = MX.TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Box(Modifier.size(36.dp).clickable { slang.remove(w); slangTick++ }, contentAlignment = Alignment.Center) { CloseIcon(MX.TextDim) }
                        }
                    }
                }
            }
            Text(
                "Say: \"slang machan means friend\", \"say Munnar as moonaar\", \"when i say monica i mean monixa\".",
                color = MX.TextFaint, fontSize = 12.sp, modifier = Modifier.padding(top = 10.dp)
            )
            Spacer(Modifier.height(8.dp))
            Chip("Clear slang data", false, { slang.clearAll(); slangTick++; Toast.makeText(context, "Slang data cleared", Toast.LENGTH_SHORT).show() })

            SectionTitle("Memory — only what you approve")
            if (facts.isEmpty()) {
                Text("Nothing saved yet.", color = MX.TextFaint, fontSize = 14.sp)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    facts.forEach { fact ->
                        Row(
                            Modifier.fillMaxWidth().glass(RoundedCornerShape(14.dp)).padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(fact.take(160), color = MX.TextDim, fontSize = 13.sp, modifier = Modifier.weight(1f))
                            Box(
                                Modifier.size(36.dp).clickable {
                                    memory.deleteFact(fact)
                                    facts = memory.allFacts().toList()
                                },
                                contentAlignment = Alignment.Center
                            ) { CloseIcon(MX.TextDim) }
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Chip("Clear all memory", false, {
                    memory.clearFacts()
                    facts = emptyList()
                    Toast.makeText(context, "Memory cleared", Toast.LENGTH_SHORT).show()
                })
            }

            Spacer(Modifier.height(24.dp))
            Text("Monixa 1.5.0", color = MX.TextFaint, fontSize = 12.sp)
        }
    }
}
