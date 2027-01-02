package com.monixa.app.voice

import java.util.Locale

/**
 * Voice/text commands to teach Monixa your own words. Everything stays on the phone.
 *
 *  say <word> as <how to say it>          pronunciation   ("say Munnar as moonaar")
 *  when i say <heard> i mean <meant>      recogniser fix  ("when i say monica i mean monixa")
 *  slang <word> means <meaning>           your slang      ("slang machan means friend")
 *  my slang                               list + suggestions from what you say often
 *  keep word <w> / ignore word <w> / forget word <w>
 *  learn my slang on|off / clear slang
 */
object SlangCommands {
    fun handle(raw: String, store: SlangStore): String? {
        val t = raw.trim()
        val low = t.lowercase(Locale.ROOT).trim('.', '!', '?')

        Regex("^say (.+?) as (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.addSay(it.groupValues[1], it.groupValues[2])
            return "Sari. Inimel \"${it.groupValues[1]}\" -a \"${it.groupValues[2]}\" nu pronounce pannuven."
        }
        Regex("^when i say (.+?) i mean (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.addFix(it.groupValues[1], it.groupValues[2])
            return "Sari. \"${it.groupValues[1]}\" nu ketta, \"${it.groupValues[2]}\" nu eduthukkuren."
        }
        Regex("^slang (.+?) means (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.addMeaning(it.groupValues[1], it.groupValues[2])
            return "Sari. \"${it.groupValues[1]}\" = ${it.groupValues[2]}. Nyabagam vechukkitten."
        }
        Regex("^keep word (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.keep(it.groupValues[1]); return "\"${it.groupValues[1]}\" unga vocabulary-la serthuten."
        }
        Regex("^ignore word (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.ignore(it.groupValues[1]); return "\"${it.groupValues[1]}\" inimel suggest pannala."
        }
        Regex("^forget word (.+)$", RegexOption.IGNORE_CASE).find(t)?.let {
            store.remove(it.groupValues[1]); return "\"${it.groupValues[1]}\" marandhuten."
        }
        return when (low) {
            "learn my slang on", "slang learning on" -> { store.setLearning(true); "Sari, unga pechu words-a (count mattum) gavanichu suggest pannuven. Sentences save aagaathu." }
            "learn my slang off", "slang learning off" -> { store.setLearning(false); "Sari, slang learning OFF." }
            "clear slang", "clear my slang" -> { store.clearAll(); "Ellaa slang data-um azhichuten." }
            "my slang", "my words", "slang list" -> listing(store)
            else -> null
        }
    }

    private fun listing(s: SlangStore): String {
        val sb = StringBuilder("Learning: ${if (s.learningOn()) "ON" else "OFF"}\n")
        val mean = s.meaningMap()
        if (mean.isNotEmpty()) sb.append("\nUnga slang:\n").append(mean.entries.joinToString("\n") { "• ${it.key} = ${it.value}" }).append('\n')
        val say = s.sayMap()
        if (say.isNotEmpty()) sb.append("\nPronunciation:\n").append(say.entries.joinToString("\n") { "• ${it.key} → ${it.value}" }).append('\n')
        val fix = s.fixMap()
        if (fix.isNotEmpty()) sb.append("\nVoice fixes:\n").append(fix.entries.joinToString("\n") { "• ${it.key} → ${it.value}" }).append('\n')
        val c = s.candidates()
        if (c.isNotEmpty()) {
            sb.append("\nNeenga adikadi sollura words:\n").append(c.joinToString("\n") { "• ${it.first} (${it.second}x)" })
            sb.append("\n'keep word <w>' = serkka, 'ignore word <w>' = vendaam.")
        }
        if (mean.isEmpty() && say.isEmpty() && fix.isEmpty() && c.isEmpty()) sb.append("\nInnum onnum illa. Example: 'slang machan means friend'.")
        return sb.toString().trim()
    }
}
