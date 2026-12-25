package com.monixa.app.reminder

import java.util.Calendar

data class Reminder(val id: Long, val text: String, val timeMillis: Long, val done: Boolean = false)

/** Parses simple English/Tanglish reminder speech. No LLM needed — works offline. */
object ReminderParser {
    private val timeRe = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)?""")
    private val inRe = Regex("""in (\d+)\s*(minute|minutes|hour|hours|min|hrs?)""")

    fun parse(text: String, now: Calendar = Calendar.getInstance()): Pair<String, Long>? {
        val lower = text.lowercase()
        // "remind me in 30 minutes to call customer"
        val inMatch = inRe.find(lower)
        if (inMatch != null) {
            val n = inMatch.groupValues[1].toIntOrNull() ?: return null
            val unit = inMatch.groupValues[2]
            val cal = (now.clone() as Calendar)
            if (unit.startsWith("hour") || unit.startsWith("hr")) cal.add(Calendar.HOUR_OF_DAY, n) else cal.add(Calendar.MINUTE, n)
            val what = cleanWhat(lower.substringAfter("to ", "").ifBlank { lower })
            return what to cal.timeInMillis
        }
        val m = timeRe.find(lower) ?: return null
        var hour = m.groupValues[1].toIntOrNull() ?: return null
        val minute = m.groupValues[2].toIntOrNull() ?: 0
        val ampm = m.groupValues[3]
        if (ampm == "pm" && hour < 12) hour += 12
        if (ampm == "am" && hour == 12) hour = 0
        val cal = (now.clone() as Calendar)
        cal.set(Calendar.HOUR_OF_DAY, hour)
        cal.set(Calendar.MINUTE, minute)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        if (lower.contains("tomorrow") || lower.contains("nalaikku")) cal.add(Calendar.DAY_OF_YEAR, 1)
        if (cal.timeInMillis <= now.timeInMillis) cal.add(Calendar.DAY_OF_YEAR, 1)
        val what = cleanWhat(lower)
        return what to cal.timeInMillis
    }

    private fun cleanWhat(lower: String): String {
        var s = lower
            .replace(Regex("remind me"), "")
            .replace(Regex("set (an )?alarm( for)?"), "")
            .replace(Regex("set (a )?reminder( for)?"), "")
            .replace(Regex("at \\d{1,2}(:\\d{2})?\\s*(am|pm)?"), "")
            .replace(Regex("in \\d+\\s*(minute|minutes|hour|hours|min|hrs?)"), "")
            .replace(Regex("tomorrow|nalaikku"), "")
            .replace(Regex("^to "), "")
            .trim()
        if (s.isBlank()) s = "Reminder"
        return s.replaceFirstChar { it.uppercase() }
    }
}
