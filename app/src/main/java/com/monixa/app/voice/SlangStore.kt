package com.monixa.app.voice

import android.content.Context
import org.json.JSONObject

/**
 * Your own vocabulary, stored only on this phone.
 *
 * - say:     how Monixa should PRONOUNCE a word when it speaks (Munnar -> Tamil spelling)
 * - fix:     speech-recognition corrections (heard "monica" -> meant "monixa")
 * - meaning: what your slang word means (machan = friend); shared with the cloud AI
 *            only as a small glossary so it understands you
 * - kept:    words you approved as your vocabulary (used to help the recogniser)
 * - seen:    word COUNTS only (never sentences) of what you say to Monixa, so it can
 *            suggest your often-used words. Switch it off any time; clear it any time.
 */
class SlangStore(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_slang", Context.MODE_PRIVATE)

    // ---------- learning switch ----------

    fun learningOn(): Boolean = prefs.getBoolean("learn_on", true)

    fun setLearning(on: Boolean) {
        prefs.edit().putBoolean("learn_on", on).apply()
    }

    // ---------- small json map helpers ----------

    private fun readMap(key: String): MutableMap<String, String> {
        val out = linkedMapOf<String, String>()
        try {
            val o = JSONObject(prefs.getString(key, "{}") ?: "{}")
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                out[k] = o.optString(k)
            }
        } catch (e: Exception) {
            // corrupted -> start empty
        }
        return out
    }

    private fun writeMap(key: String, map: Map<String, String>) {
        val o = JSONObject()
        for ((k, v) in map) o.put(k, v)
        prefs.edit().putString(key, o.toString()).apply()
    }

    private fun readCounts(): MutableMap<String, Int> {
        val out = linkedMapOf<String, Int>()
        try {
            val o = JSONObject(prefs.getString("seen", "{}") ?: "{}")
            val it = o.keys()
            while (it.hasNext()) {
                val k = it.next()
                out[k] = o.optInt(k, 0)
            }
        } catch (e: Exception) {
        }
        return out
    }

    // ---------- pronunciation / corrections / meanings ----------

    fun sayMap(): Map<String, String> = readMap("say")
    fun fixMap(): Map<String, String> = readMap("fix")
    fun meaningMap(): Map<String, String> = readMap("meaning")
    fun keptWords(): Set<String> = readMap("kept").keys

    fun addSay(word: String, say: String) {
        val m = readMap("say"); m[word.trim().lowercase()] = say.trim(); writeMap("say", m)
    }

    fun addFix(heard: String, meant: String) {
        val m = readMap("fix"); m[heard.trim().lowercase()] = meant.trim(); writeMap("fix", m)
    }

    fun addMeaning(word: String, meaning: String) {
        val w = word.trim().lowercase()
        val m = readMap("meaning"); m[w] = meaning.trim(); writeMap("meaning", m)
        keep(w)
    }

    fun keep(word: String) {
        val w = word.trim().lowercase()
        val k = readMap("kept"); k[w] = "1"; writeMap("kept", k)
        forgetCount(w)
    }

    fun ignore(word: String) {
        val w = word.trim().lowercase()
        val k = readMap("ignored"); k[w] = "1"; writeMap("ignored", k)
        forgetCount(w)
    }

    fun remove(word: String) {
        val w = word.trim().lowercase()
        for (key in listOf("say", "fix", "meaning", "kept")) {
            val m = readMap(key)
            if (m.remove(w) != null) writeMap(key, m)
        }
    }

    private fun forgetCount(word: String) {
        val c = readCounts()
        if (c.remove(word) != null) writeCounts(c)
    }

    private fun writeCounts(c: Map<String, Int>) {
        val o = JSONObject()
        for ((k, v) in c) o.put(k, v)
        prefs.edit().putString("seen", o.toString()).apply()
    }

    fun clearLearned() {
        prefs.edit().remove("seen").remove("ignored").apply()
    }

    fun clearAll() {
        prefs.edit().clear().apply()
    }

    // ---------- observing your speech (word counts only) ----------

    fun observe(text: String) {
        if (!learningOn()) return
        val ignored = readMap("ignored").keys
        val kept = readMap("kept").keys
        val counts = readCounts()
        val wordRe = Regex("[\\p{L}]{3,18}")
        for (m in wordRe.findAll(text.lowercase())) {
            val w = m.value
            if (w in COMMON || w in ignored || w in kept) continue
            counts[w] = (counts[w] ?: 0) + 1
        }
        // keep the store small: drop the rarest words
        if (counts.size > 300) {
            val keep = counts.entries.sortedByDescending { it.value }.take(200)
            counts.clear()
            for (e in keep) counts[e.key] = e.value
        }
        writeCounts(counts)
    }

    /** Words you say often and have not approved yet. */
    fun candidates(minCount: Int = 3, limit: Int = 12): List<Pair<String, Int>> =
        readCounts().entries
            .filter { it.value >= minCount }
            .sortedByDescending { it.value }
            .take(limit)
            .map { it.key to it.value }

    // ---------- using the vocabulary ----------

    /** Fix recogniser mistakes: "monica" -> "monixa". Whole words only. */
    fun applyFixes(text: String): String {
        var out = text
        for ((heard, meant) in readMap("fix")) {
            if (heard.isEmpty()) continue
            out = out.replace(Regex("(?i)\\b" + Regex.escape(heard) + "\\b"), meant)
        }
        return out
    }

    /** Pronunciation overrides for speech output. */
    fun applySay(text: String): String {
        var out = text
        for ((word, say) in readMap("say")) {
            if (word.isEmpty()) continue
            out = out.replace(Regex("(?i)\\b" + Regex.escape(word) + "\\b"), say)
        }
        return out
    }

    /** Words to help the speech recogniser (Android 13+). */
    fun biasWords(): List<String> {
        val words = linkedSetOf("Monixa")
        words.addAll(readMap("kept").keys)
        words.addAll(readMap("fix").values)
        words.addAll(candidates(3, 20).map { it.first })
        return words.filter { it.isNotBlank() }.take(60)
    }

    /** Tiny glossary for the cloud AI: only meanings you wrote yourself. */
    fun glossary(): String =
        readMap("meaning").entries.take(25).joinToString("; ") { it.key + " = " + it.value }

    companion object {
        private val COMMON: Set<String> = (
            "the and you that this with for are but not have was what when where which who how why can will " +
            "would could should your mine his her she him they them our out about from into over after before " +
            "than then there here just like some any all one two three get got make made let tell say said " +
            "please thanks thank hello yes no okay now today tomorrow time date open show give take call " +
            "monixa naan neenga unga enna eppadi ippo illa irukku sollunga pannunga panni aagum mudiyum seri " +
            "konjam romba nalla intha antha apparam teach explain learn quiz next lesson english python car " +
            "remind reminder alarm search news latest screen click scroll back home battery remember"
            ).split(" ").toSet()
    }
}
