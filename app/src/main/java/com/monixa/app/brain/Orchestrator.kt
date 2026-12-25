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
}
