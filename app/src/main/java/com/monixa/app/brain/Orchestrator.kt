package com.monixa.app.brain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.monixa.app.control.MonixaAccessibilityService
import com.monixa.app.control.MonixaControl
import com.monixa.app.coach.EnglishCoach
import com.monixa.app.knowledge.KnowledgeEngine
import com.monixa.app.knowledge.PackUpdater
import com.monixa.app.memory.MemoryStore
import com.monixa.app.voice.SlangCommands
import com.monixa.app.voice.SlangStore
import com.monixa.app.research.ResearchEngine
import com.monixa.app.teacher.TeacherEngine

/**
 * What the orchestrator gives back to the UI / voice service.
 * [saveable] = the answer is a lesson or research result the user may choose to
 * save to memory. MONIXA never saves it by itself.
 */
data class Reply(
    val text: String,
    val mode: String,
    val saveable: Boolean = false,
    /** Shorter text read aloud (no code). null = read [text]. */
    val spoken: String? = null,
    /** Listen again automatically after speaking (English practice, quiz). */
    val autoListen: Boolean = false,
    /** Read with the English voice and listen in English. */
    val english: Boolean = false
)

/**
 * Orchestrator: decides local / online / offline for every question.
 *
 * Order:
 * 1. Pending confirmation ("yes" / "no" for a sensitive click)
 * 2. Screen and phone-control commands (own permissions, work offline)
 * 3. Online teacher / research (needs internet + at least one key)
 * 4. Local commands (time, date, battery, reminders, remember, calculator) — online or offline
 * 5. Cloud chat: Gemini -> OpenRouter -> Groq
 * 6. Offline message
 * Never pretends an online answer came from offline, and vice versa.
 */
class Orchestrator(context: Context) {
    private val appContext = context.applicationContext
    private val memory = MemoryStore(appContext)
    private val offline = OfflineBrain(appContext, memory)
    private val slang = SlangStore(appContext)
    private val knowledge = KnowledgeEngine(appContext)
    private val coach = EnglishCoach(appContext)

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun memoryStore(): MemoryStore = memory

    fun answer(question: String): Reply {
        val q = question.trim()
        if (q.isEmpty()) return Reply("Onnum kekkala, marupadiyum sollunga.", "offline")

        handlePending(q)?.let { return Reply(it, "control") }
        screenOrControlCommand(q)?.let { return Reply(it, "control") }

        val lower = q.lowercase()
        val online = isOnline() && memory.hasAnyBrainKey()

        // Skill packs + slang commands (work fully offline).
        if (lower in setOf("update skills", "skills update", "update packs", "skills update pannu")) {
            return Reply(PackUpdater(appContext).updateNow(), "local")
        }
        SlangCommands.handle(q, slang)?.let { return Reply(it, "local") }

        // English speaking practice.
        practiceReply(q, lower, online)?.let { return it }

        // Learning packs (Python, Etios, ...) stored on the phone.
        knowledge.handle(q)?.let { k ->
            return Reply(k.text, "local-skill", saveable = k.saveable, spoken = k.spoken,
                autoListen = knowledge.isQuizRunning())
        }
        // Learn the user's own words (counts only) — after commands, so commands are not counted.
        slang.observe(q)

        // Teacher: online lesson (user can save it afterwards).
        val isTeach = lower.startsWith("teach me") || lower.startsWith("explain") ||
            lower.startsWith("learn") || lower.startsWith("quiz me")
        if (online && isTeach) {
            val topic = q.substringAfter("teach me ", "").substringAfter("explain ", "")
                .substringAfter("learn ", "").ifBlank { q }
            val prompt = TeacherEngine(appContext).onlinePrompt(topic, "beginner")
            askCloud(prompt)?.let { (text, mode) -> return Reply(text, "$mode-teacher", saveable = true) }
        }

        // Local commands work with or without internet.
        offline.tryLocal(q)?.let { return Reply(it, if (isOnline()) "local" else "offline") }

        if (!isOnline()) return askLocalModel(q) ?: Reply(OfflineBrain.OFFLINE_FALLBACK, "offline")
        if (!memory.hasAnyBrainKey()) {
            askLocalModel(q)?.let { return it }
            return Reply(
                OfflineBrain.OFFLINE_FALLBACK +
                    "\n\n[Online-ku Gemini / OpenRouter / Groq key Settings-la add pannunga, appo internet search + smart answer kedaikkum.]",
                "offline"
            )
        }

        // Research: only when the user clearly asks to search (saves Tavily credits).
        val isResearch = lower.contains("search") || lower.contains("research") ||
            lower.contains("latest") || lower.contains("news")
        if (isResearch) {
            val researcher = ResearchEngine(memory.getTavilyKey(), memory.getApiKey())
            val result = researcher.researchOrNull(q) { prompt -> askCloud(prompt)?.first }
            if (result != null) return Reply(result, "online-research", saveable = true)
        }

        val glossary = slang.glossary()
        val chatPrompt = if (glossary.isBlank()) q
        else "(User's own slang, written by the user: $glossary)\n\n$q"
        askCloud(chatPrompt)?.let { (text, mode) -> return Reply(text, mode) }
        askLocalModel(q)?.let { return it }
        return Reply(
            OfflineBrain.OFFLINE_FALLBACK + "\n\n[Online brains fail aachu (Gemini/OpenRouter/Groq), offline answer thaan ithu.]",
            "offline"
        )
    }

    // ---------- offline AI model ----------

    /** Small on-device model, used only when the cloud is not available. Null if no model downloaded. */
    private fun askLocalModel(q: String): Reply? {
        if (!LocalLlm.isReady(appContext)) return null
        val facts = memory.allFacts().take(8).joinToString("; ")
        val glossary = slang.glossary()
        val system = "You are Monixa, a friendly personal voice assistant for an Indian user (Tamil / English mix, Munnar, Kerala). " +
            "Answer briefly (max 4 short sentences) in the same language style the user writes in (simple English or Tanglish). " +
            "If you are not sure, say so. Never invent facts about the user." +
            (if (facts.isNotBlank()) " Things the user asked you to remember: $facts." else "") +
            (if (glossary.isNotBlank()) " User's own slang: $glossary." else "")
        val text = LocalLlm.generate(appContext, system, q) ?: return null
        return Reply(text, "offline-ai")
    }

    // ---------- English practice ----------

    private fun practiceReply(q: String, lower: String, online: Boolean): Reply? {
        if (coach.isActive()) {
            val wantsStop = lower in setOf("stop practice", "stop", "end practice", "exit practice", "practice stop", "mudichidu")
            if (wantsStop) {
                val r = coach.stop()
                return Reply(r.text, "local-coach", spoken = r.spoken, english = true)
            }
            if (coach.isFree()) {
                if (!online) {
                    coach.stop()
                    return Reply("Internet poiduchu, free chat nikkuthu. 'english practice' sonna offline scenario start aagum.", "offline", english = false)
                }
                val cloud = askCloud(coach.freeChatPrompt(q))
                if (cloud == null) return Reply("Teacher-kku connect aagala. Marupadi sollunga illa 'stop practice'.", "offline", autoListen = true, english = true)
                coach.recordTeacher(cloud.first)
                return Reply(cloud.first, cloud.second + "-coach", spoken = cloud.first, autoListen = true, english = true)
            }
            val r = coach.answer(q) ?: return null
            return Reply(r.text, "local-coach", spoken = r.spoken, autoListen = !r.end, english = true)
        }
        val starts = lower.startsWith("english practice") || lower.startsWith("practice english") ||
            lower.startsWith("speaking practice") || lower.startsWith("english speaking") ||
            lower.startsWith("start practice") || lower == "english teacher"
        if (!starts) return null
        val r = coach.start(lower, online)
        return Reply(r.text, "local-coach", spoken = r.spoken, autoListen = !r.end, english = true)
    }

    // ---------- cloud chain ----------

    private fun ok(r: String) = r != "ONLINE_FAILED" && r != "ONLINE_KEY_MISSING"

    /** Gemini -> OpenRouter (free) -> Groq. Returns (text, mode) or null if all fail. */
    private fun askCloud(prompt: String): Pair<String, String>? {
        val gemini = memory.getApiKey()
        if (gemini.isNotBlank()) {
            val r = OnlineBrain(gemini).answer(prompt)
            if (ok(r)) return r to "online-gemini"
        }
        val openRouter = memory.getOpenRouterKey()
        if (openRouter.isNotBlank()) {
            val r = OpenRouterBrain(openRouter).answer(prompt)
            if (ok(r)) return r to "online-openrouter"
        }
        val groq = memory.getGroqKey()
        if (groq.isNotBlank()) {
            val r = GroqBrain(groq).answer(prompt)
            if (ok(r)) return r to "online-groq"
        }
        return null
    }

    // ---------- phone control with confirmation ----------

    private fun handlePending(q: String): String? {
        val target = pendingClick ?: return null
        val fresh = System.currentTimeMillis() - pendingAt < 30_000
        pendingClick = null
        if (!fresh) return null
        val a = q.lowercase().trim().trim('.', '!')
        val yes = a in setOf("yes", "ok", "okay", "confirm", "aamaa", "aama", "sari", "pannu", "click pannu")
        val no = a in setOf("no", "cancel", "vendaam", "venda", "stop", "illa")
        if (no) return "Sari, cancel panniten."
        if (!yes) return null
        val svc = MonixaAccessibilityService.instance ?: return "Accessibility OFF-la irukku, click panna mudiyala."
        return if (svc.clickText(target)) "\"$target\" click panniten." else "\"$target\" screen-la kedaikkala."
    }

    private fun screenOrControlCommand(question: String): String? {
        val q = question.lowercase().trim()
        val control = MonixaControl(appContext)
        val svc = MonixaAccessibilityService.instance

        val wantsScreen = q.contains("screen") && (q.contains("enna") || q.contains("paar") ||
            q.contains("what") || q.contains("irukku") || q.contains("read"))
        if (wantsScreen) {
            if (!control.screenAccess()) {
                return "Screen paakka permission OFF-la irukku. MONIXA Settings-la \"Screen read\" ON pannunga, apparam screen pathi solluven."
            }
            if (svc == null) {
                return "Phone Settings > Accessibility > Monixa ON pannunga, apparam screen paakka mudiyum."
            }
            if (svc.inSensitiveApp()) {
                return "Idhu bank / payment / password app. Safety-kaaga naan inga screen paakka maaten."
            }
            val text = svc.readScreenNow().trim()
            val app = MonixaAccessibilityService.lastApp
            return if (text.isBlank()) "Screen-la text onnum theriyala. App: $app"
            else "Screen-la irukkuradhu: ${text.take(600)}"
        }

        val isControlCmd = q.startsWith("click") || q.contains("click pannu") ||
            q.contains("scroll") || q == "back" || q.contains("back po") ||
            q == "home" || q.contains("home po") || q.contains("recents")
        if (!isControlCmd) return null
        if (!control.phoneControl()) {
            return "Phone control permission OFF-la irukku. MONIXA Settings-la \"Phone control\" ON pannunga, apparam click/scroll pannuven."
        }
        if (svc == null) {
            return "Phone Settings > Accessibility > Monixa ON pannunga, apparam control panna mudiyum."
        }
        if (svc.inSensitiveApp()) {
            return "Idhu bank / payment / password app. Safety-kaaga inga naan click / scroll panna maaten."
        }
        return when {
            q.contains("scroll") && (q.contains("down") || q.contains("keela") || q.contains("keezha")) ->
                if (svc.scrollDown()) "Keela scroll panniten." else "Scroll panna mudiyala, intha screen scroll aagathu pola."
            q.contains("scroll") ->
                if (svc.scrollUp()) "Mela scroll panniten." else "Scroll panna mudiyala."
            q.contains("back") -> if (svc.pressBack()) "Back ponen." else "Back poga mudiyala."
            q.contains("home") -> if (svc.pressHome()) "Home ponen." else "Home poga mudiyala."
            q.contains("recents") -> if (svc.pressRecents()) "Recent apps kaatiten." else "Mudiyala."
            else -> {
                val target = q.removePrefix("click").replace("click pannu", "").trim()
                    .trim('"', '\'')
                when {
                    target.isBlank() -> "Enna click pannanum-nu sollunga. Example: click Save"
                    SENSITIVE_WORDS.any { target.contains(it) } -> {
                        pendingClick = target
                        pendingAt = System.currentTimeMillis()
                        "\"$target\" sensitive button maadhiri theriyudhu. Click pannattuma? \"yes\" illa \"vendaam\" nu sollunga."
                    }
                    svc.clickText(target) -> "\"$target\" click panniten."
                    else -> "\"$target\" screen-la kedaikkala."
                }
            }
        }
    }

    companion object {
        // Pending confirmation is static because the wake-word service creates a new Orchestrator per command.
        @Volatile private var pendingClick: String? = null
        @Volatile private var pendingAt: Long = 0L

        private val SENSITIVE_WORDS = listOf(
            "pay", "send", "transfer", "delete", "remove", "confirm", "buy", "order",
            "purchase", "install", "uninstall", "sign out", "log out", "logout",
            "submit", "approve", "allow", "reset", "erase", "format"
        )
    }
}
