package com.monixa.app.memory

import android.content.Context

/**
 * Memory v1.4.
 * - Facts: only things the user approves (remember ..., or the "Save to memory" button).
 *   Nothing is saved silently. User can delete one fact or clear all.
 * - API keys: encrypted with the Android Keystore (KeyVault). Old plain-text keys from
 *   earlier versions are migrated (encrypted, then the plain copy is removed) on first run.
 * Room database comes in a later phase.
 */
class MemoryStore(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_memory", Context.MODE_PRIVATE)

    init {
        migrateLegacyKeys()
    }

    // ---------- facts (user approved only) ----------

    fun saveFact(fact: String) {
        val clean = fact.trim()
        if (clean.isEmpty()) return
        val facts = allFacts().toMutableSet()
        facts.add(clean)
        prefs.edit().putStringSet("facts", facts).apply()
    }

    fun allFacts(): Set<String> = HashSet(prefs.getStringSet("facts", emptySet()) ?: emptySet())

    fun deleteFact(fact: String) {
        val facts = allFacts().toMutableSet()
        facts.remove(fact)
        prefs.edit().putStringSet("facts", facts).apply()
    }

    fun clearFacts() {
        prefs.edit().remove("facts").apply()
    }

    // ---------- voice language ----------

    fun getVoiceLang(): String = prefs.getString("voice_lang", "en-IN") ?: "en-IN"

    fun setVoiceLang(tag: String) {
        prefs.edit().putString("voice_lang", tag).apply()
    }

    // ---------- API keys (encrypted) ----------

    private fun getSecret(name: String): String =
        KeyVault.decrypt(prefs.getString("enc_$name", "") ?: "")

    private fun setSecret(name: String, value: String) {
        val v = value.trim()
        if (v.isEmpty()) prefs.edit().remove("enc_$name").apply()
        else prefs.edit().putString("enc_$name", KeyVault.encrypt(v)).apply()
    }

    private fun migrateLegacyKeys() {
        val legacy = mapOf(
            "gemini_api_key" to "gemini",
            "tavily_api_key" to "tavily",
            "openrouter_api_key" to "openrouter",
            "groq_api_key" to "groq"
        )
        for ((oldName, name) in legacy) {
            val plain = prefs.getString(oldName, "") ?: ""
            if (plain.isNotBlank()) {
                if (getSecret(name).isEmpty()) setSecret(name, plain)
                prefs.edit().remove(oldName).apply()
            }
        }
    }

    fun getApiKey(): String = getSecret("gemini")

    fun setApiKey(key: String) {
        // Auto-extract the key if the user pastes a whole curl command by mistake.
        val extracted = Regex("""(AQ\.[A-Za-z0-9_\-]+|AIza[A-Za-z0-9_\-]+)""")
            .find(key)?.value ?: key.trim()
        setSecret("gemini", extracted)
    }

    fun getTavilyKey(): String = getSecret("tavily")

    fun setTavilyKey(key: String) = setSecret("tavily", key)

    fun getOpenRouterKey(): String = getSecret("openrouter")

    fun setOpenRouterKey(key: String) {
        val extracted = Regex("""(sk-or-[A-Za-z0-9_\-]+)""").find(key)?.value ?: key.trim()
        setSecret("openrouter", extracted)
    }

    fun getGroqKey(): String = getSecret("groq")

    fun setGroqKey(key: String) {
        val extracted = Regex("""(gsk_[A-Za-z0-9_\-]+)""").find(key)?.value ?: key.trim()
        setSecret("groq", extracted)
    }

    fun hasAnyBrainKey(): Boolean =
        getApiKey().isNotBlank() || getOpenRouterKey().isNotBlank() || getGroqKey().isNotBlank()
}
