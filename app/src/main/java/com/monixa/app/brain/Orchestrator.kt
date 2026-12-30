package com.monixa.app.brain

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import com.monixa.app.memory.MemoryStore

/**
 * Orchestrator: decides Offline vs Online for every question.
 * Offline first if no internet. Online only if internet + API key present.
 * Never pretends an online answer came from offline, and vice versa.
 */
class Orchestrator(context: Context) {
    private val appContext = context.applicationContext
    private val memory = MemoryStore(appContext)
    private val offline = OfflineBrain(appContext, memory)

    fun isOnline(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun answer(question: String): Pair<String, String> {
        // Screen / phone-control commands first — they work offline and need
        // the user's separate screen-access / phone-control permissions.
        screenOrControlCommand(question)?.let { return it to "control" }
        // Returns (answer, mode) where mode is "offline" or "online"
        if (!isOnline()) {
            return offline.answer(question) to "offline"
        }
        val key = memory.getApiKey()
        if (key.isBlank() && memory.getOpenRouterKey().isBlank() && memory.getGroqKey().isBlank()) {
            return offline.answer(question) + "\n\n[Online-ku Gemini / OpenRouter / Groq key Settings-la add pannunga, appo internet search + smart answer kedaikkum.]" to "offline"
        }
        // Teacher questions: use the teacher prompt, then save the lesson for offline reuse.
        val lower = question.lowercase()
        val isTeach = lower.startsWith("teach me") || lower.startsWith("explain") || lower.startsWith("learn") || lower.startsWith("quiz me")
        if (isTeach) {
            val topic = question.substringAfter("teach me ", "").substringAfter("explain ", "").substringAfter("learn ", "").ifBlank { question }
            val teacher = com.monixa.app.teacher.TeacherEngine(appContext)
            val lesson = OnlineBrain(key).answer(teacher.onlinePrompt(topic, "beginner"))
            if (lesson != "ONLINE_FAILED") {
                memory.saveFact(lesson.take(500))
                return lesson to "online-teacher"
            }
        }
        // Research questions: search first, then Gemini, then save the fact for offline use.
        val isResearch = lower.contains("search") || lower.contains("research") || lower.contains("latest") || lower.contains("news") || lower.contains("what is") || lower.contains("enna") || lower.contains("eppadi")
        if (isResearch) {
            val tavilyKey = memory.getTavilyKey()
            val researcher = com.monixa.app.research.ResearchEngine(tavilyKey, key)
            val researched = researcher.research(question) { prompt -> OnlineBrain(key).answer(prompt) }
            if (researched != "ONLINE_FAILED") {
                memory.saveFact(researched.take(500))
                return researched to "online-research"
            }
        }
        // Fallback chain: Gemini -> OpenRouter :free -> Groq -> Offline.
        val gemini = OnlineBrain(key).answer(question)
        if (gemini != "ONLINE_FAILED" && gemini != "ONLINE_KEY_MISSING") {
            return gemini to "online-gemini"
        }
        val openRouterKey = memory.getOpenRouterKey()
        if (openRouterKey.isNotBlank()) {
            val openRouter = OpenRouterBrain(openRouterKey).answer(question)
            if (openRouter != "ONLINE_FAILED" && openRouter != "ONLINE_KEY_MISSING") {
                return openRouter to "online-openrouter"
            }
        }
        val groqKey = memory.getGroqKey()
        if (groqKey.isNotBlank()) {
            val groq = GroqBrain(groqKey).answer(question)
            if (groq != "ONLINE_FAILED" && groq != "ONLINE_KEY_MISSING") {
                return groq to "online-groq"
            }
        }
        return offline.answer(question) + "\n\n[Online brains fail aachu (Gemini/OpenRouter/Groq), offline answer thaan ithu.]" to "offline"
    }

    fun memoryStore(): MemoryStore = memory

    private fun screenOrControlCommand(question: String): String? {
        val q = question.lowercase().trim()
        val control = com.monixa.app.control.MonixaControl(appContext)
        val svc = com.monixa.app.control.MonixaAccessibilityService.instance

        val wantsScreen = q.contains("screen") && (q.contains("enna") || q.contains("paar") ||
            q.contains("what") || q.contains("irukku") || q.contains("read"))
        if (wantsScreen) {
            if (!control.screenAccess()) {
                return "Screen paakka permission OFF-la irukku. MONIXA-la \"Screen paakka\" ON pannunga, apparam screen pathi solluven."
            }
            if (svc == null) {
                return "Phone Settings > Accessibility > Monixa ON pannunga, apparam screen paakka mudiyum."
            }
            val text = svc.readScreenNow().trim()
            val app = com.monixa.app.control.MonixaAccessibilityService.lastApp
            return if (text.isBlank()) "Screen-la text onnum theriyala. App: $app"
            else "Screen-la irukkuradhu: ${text.take(600)}"
        }

        val isControlCmd = q.startsWith("click") || q.contains("click pannu") ||
            q.contains("scroll") || q == "back" || q.contains("back po") ||
            q == "home" || q.contains("home po") || q.contains("recents")
        if (!isControlCmd) return null
        if (!control.phoneControl()) {
            return "Phone control permission OFF-la irukku. MONIXA-la \"Phone control\" ON pannunga, apparam click/scroll pannuven."
        }
        if (svc == null) {
            return "Phone Settings > Accessibility > Monixa ON pannunga, apparam control panna mudiyum."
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
                if (target.isBlank()) "Enna click pannanum-nu sollunga. Example: click Save"
                else if (svc.clickText(target)) "\"$target\" click panniten."
                else "\"$target\" screen-la kedaikkala."
            }
        }
    }
}
