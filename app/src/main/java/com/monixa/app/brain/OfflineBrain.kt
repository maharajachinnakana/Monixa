package com.monixa.app.brain

import android.content.Context
import android.content.Intent
import android.os.BatteryManager
import com.monixa.app.reminder.Reminder
import com.monixa.app.reminder.ReminderParser
import com.monixa.app.reminder.ReminderScheduler
import com.monixa.app.reminder.ReminderStore
import com.monixa.app.teacher.TeacherEngine
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Offline brain: no internet, no API key needed.
 * Only local commands. This is what makes MONIXA work without internet.
 */
class OfflineBrain(private val context: Context, private val memory: com.monixa.app.memory.MemoryStore) {

    /** Full offline answer: local command, or a polite "I am offline" message. */
    fun answer(text: String): String = tryLocal(text) ?: OFFLINE_FALLBACK

    /**
     * Returns an answer only if the text is a local command (time, date, battery,
     * reminder, remember, teacher, calculator...). Returns null otherwise, so the
     * online brain can handle it. Works online AND offline.
     */
    fun tryLocal(text: String): String? {
        val t = text.trim().lowercase(Locale.ROOT)
        // Short phrases only, so "what is time dilation" is not treated as "what time is it".
        val short = t.split(Regex("\\s+")).size <= 6
        return when {
            short && (Regex("\\b(time|neram)\\b").containsMatchIn(t) || t.contains("மணி")) ->
                "Ippo time " + SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date()) + "."
            short && (Regex("\\b(date|today|inru)\\b").containsMatchIn(t) || t.contains("இன்று")) ->
                "Inniku date " + SimpleDateFormat("dd MMMM yyyy", Locale.getDefault()).format(Date()) + "."
            short && t.contains("battery") ->
                "Battery " + batteryPercent() + "% irukku."
            t.contains("your name") || t.contains("who are you") || t.contains("what is your name") ->
                "Naan Monixa, unga personal voice AI. Offline-la time, date, battery, reminder, teacher lesson solluven. Internet + Gemini key iruntha online-la search panni smart-a answer pannuven."
            t.startsWith("remember ") || t.startsWith("nyabagam") -> {
                val fact = text.substringAfter("remember ", "").ifBlank { text }
                memory.saveFact(fact)
                "Ok, nyabagam vechutten: $fact"
            }
            t.contains("what do you remember") || t.contains("enna nyabagam") -> {
                val facts = memory.allFacts()
                if (facts.isEmpty()) "Innum onnum nyabagam illa." else facts.joinToString("\n")
            }
            t.startsWith("teach me") || t.startsWith("explain") || t.startsWith("learn") || t.startsWith("quiz me") -> {
                val topic = text.substringAfter("teach me ", "")
                    .substringAfter("explain ", "")
                    .substringAfter("learn ", "")
                    .substringAfter("quiz me on ", "")
                    .substringAfter("quiz me ", "").ifBlank { text }
                if (t.startsWith("quiz")) TeacherEngine(context).quiz(topic)
                else TeacherEngine(context).offlineLesson(topic)
            }
            t.contains("list reminder") || t.contains("reminders enna") || t == "reminders" -> {
                val list = ReminderStore(context).all().filter { !it.done }
                if (list.isEmpty()) "Reminders onnum illa."
                else list.joinToString("\n") { r ->
                    SimpleDateFormat("dd MMM hh:mm a", Locale.getDefault()).format(Date(r.timeMillis)) + " — " + r.text
                }
            }
            t.contains("remind") || t.contains("alarm") -> {
                val parsed = ReminderParser.parse(text)
                if (parsed == null) {
                    "Reminder puriyala. Try: 'remind me to call customer at 7 pm' illa 'set alarm 6 am'."
                } else {
                    val (what, whenMillis) = parsed
                    val r = Reminder(whenMillis, what, whenMillis)
                    ReminderStore(context).add(r)
                    ReminderScheduler(context).schedule(r)
                    "Ok, reminder vechutten: $what — " + SimpleDateFormat("dd MMM hh:mm a", Locale.getDefault()).format(Date(whenMillis)) + ". Time vantha notification varum."
                }
            }
            t.contains("open settings") -> {
                openApp("com.android.settings"); "Settings open panniten."
            }
            short && (Regex("\\b(hi|hello|vanakkam)\\b").containsMatchIn(t) || t.contains("வணக்கம்")) ->
                "Vanakkam! Naan Monixa. Internet illa-naalum naan offline-la work pannuven. Time, date, battery kekkalam, illa 'remember ...' nu solli nyabagam veikkalam."
            else -> {
                val calc = tryCalculate(t)
                if (calc != null) "Answer: $calc" else null
            }
        }
    }

    companion object {
        const val OFFLINE_FALLBACK =
            "Internet illa, offline mode-la irukken. Ippo time, date, battery, simple calculation, reminder, illa 'remember' mattum panna mudiyum. Internet vantha, online brain-la search panni answer pannuven."
    }

    private fun batteryPercent(): Int {
        val bm = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        return bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    }

    private fun openApp(pkg: String) {
        val intent = context.packageManager.getLaunchIntentForPackage(pkg)
        if (intent != null) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        }
    }

    private fun tryCalculate(t: String): Double? {
        // Very small calculator: "12 + 5", "20 * 3" only. No eval of arbitrary code.
        val parts = t.split(" ")
        if (parts.size != 3) return null
        val a = parts[0].toDoubleOrNull() ?: return null
        val b = parts[2].toDoubleOrNull() ?: return null
        return when (parts[1]) {
            "+" -> a + b
            "-" -> a - b
            "*", "x" -> a * b
            "/" -> if (b != 0.0) a / b else null
            else -> null
        }
    }
}
