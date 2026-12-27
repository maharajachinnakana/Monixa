package com.monixa.app.memory

import android.content.Context

/**
 * v0.1 memory: SharedPreferences only, user-approved facts.
 * Room database comes in Phase 8. No silent storage of sensitive info.
 * User can delete all facts from Settings (clearFacts()).
 */
class MemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_memory", Context.MODE_PRIVATE)

    fun saveFact(fact: String) {
        val facts = allFacts().toMutableSet()
        facts.add(fact.trim())
        prefs.edit().putStringSet("facts", facts).apply()
    }

    fun allFacts(): Set<String> = prefs.getStringSet("facts", emptySet()) ?: emptySet()

    fun clearFacts() {
        prefs.edit().remove("facts").apply()
    }

    fun getApiKey(): String = prefs.getString("gemini_api_key", "") ?: ""

    fun setApiKey(key: String) {
        // Auto-extract the key if the user pastes a whole curl command by mistake.
        val extracted = Regex("""(AQ\.[A-Za-z0-9_\-]+|AIza[A-Za-z0-9_\-]+)""")
            .find(key)?.value ?: key.trim()
        prefs.edit().putString("gemini_api_key", extracted).apply()
    }

    fun getTavilyKey(): String = prefs.getString("tavily_api_key", "") ?: ""

    fun setTavilyKey(key: String) {
        prefs.edit().putString("tavily_api_key", key.trim()).apply()
    }

    fun getOpenRouterKey(): String = prefs.getString("openrouter_api_key", "") ?: ""

    fun setOpenRouterKey(key: String) {
        val extracted = Regex("""(sk-or-[A-Za-z0-9_\-]+)""").find(key)?.value ?: key.trim()
        prefs.edit().putString("openrouter_api_key", extracted).apply()
    }

    fun getGroqKey(): String = prefs.getString("groq_api_key", "") ?: ""

    fun setGroqKey(key: String) {
        val extracted = Regex("""(gsk_[A-Za-z0-9_\-]+)""").find(key)?.value ?: key.trim()
        prefs.edit().putString("groq_api_key", extracted).apply()
    }
}
