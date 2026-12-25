package com.monixa.app.teacher

import android.content.Context

/** Tracks what the user learned, so MONIXA can continue where it stopped. */
class LearningProgress(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_learning", Context.MODE_PRIVATE)

    fun markLearned(topic: String) {
        val key = "topic_" + topic.lowercase().replace(" ", "_")
        prefs.edit().putInt(key, prefs.getInt(key, 0) + 1).apply()
    }

    fun summary(): String {
        val all = prefs.all.filterKeys { it.startsWith("topic_") }
        if (all.isEmpty()) return "Innum lesson start pannala."
        return all.entries.joinToString(", ") { it.key.removePrefix("topic_") + ": " + it.value + " lesson" }
    }
}
