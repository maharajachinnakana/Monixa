package com.monixa.app.knowledge

import android.content.Context
import java.util.Locale

/** What the engine says. [spoken] is the shorter text that is read aloud (no code). */
data class KnowledgeReply(val text: String, val spoken: String, val saveable: Boolean = false)

/**
 * Offline teacher. Uses the packs on the phone: no internet, no server.
 *
 * Commands (English / Tanglish):
 *   "teach me python" / "python lesson" / "python oops"   -> best matching lesson (or next one)
 *   "next" / "continue" / "adutha lesson"                   -> next lesson of the current topic
 *   "repeat" / "marupadi sollu"                             -> same lesson again
 *   "quiz me" / "quiz"                                      -> 3 questions from the current lesson
 *   "1" "2" "a" "b" / option text                           -> answers the running quiz
 *   "lessons" / "python lessons"                            -> list
 *   "my progress"                                           -> what is finished
 */
class KnowledgeEngine(context: Context) {
    private val appContext = context.applicationContext
    private val store = PackStore(appContext)
    private val prefs = appContext.getSharedPreferences("monixa_packs_progress", Context.MODE_PRIVATE)

    fun isQuizRunning(): Boolean = quiz != null

    fun handle(raw: String): KnowledgeReply? {
        val t = raw.trim().lowercase(Locale.ROOT).trim('.', '!', '?')
        if (t.isEmpty()) return null

        // 1) quiz in progress -> this message is an answer (or cancel)
        quiz?.let { q ->
            if (t in setOf("stop", "cancel", "quit", "vendaam", "nirutthu", "exit quiz")) {
                quiz = null
                return KnowledgeReply("Sari, quiz nirutthiten. 'quiz me' nu sonna marupadiyum start aagum.", "Sari, quiz nirutthiten.")
            }
            return answerQuiz(q, t)
        }

        val packs = store.teachPacks()
        if (packs.isEmpty()) return null

        if (t in setOf("my progress", "progress", "en progress", "learning progress")) return progressReply(packs)

        val wantsList = t == "lessons" || t.endsWith(" lessons") || t.startsWith("list lessons") || t == "topics"
        val isNext = t in setOf("next", "next lesson", "continue", "adutha lesson", "adutha", "thodarnthu sollu", "go on")
        val isRepeat = t in setOf("repeat", "again", "repeat lesson", "marupadi sollu", "marupadiyum sollu")
        val isQuiz = t == "quiz" || t == "quiz me" || t.startsWith("quiz me ") || t == "test me" || t == "kelvi kelu"
        val isTeach = t.startsWith("teach me") || t.startsWith("explain") || t.startsWith("learn") ||
            t.endsWith(" lesson") || t.startsWith("lesson ") || t.startsWith("how does") || t.startsWith("how do ") ||
            t.startsWith("what is") || t.startsWith("what are") || t.startsWith("why ")

        if (isQuiz) return startQuiz(packs, t)
        if (isRepeat) return currentLesson(packs)?.let { lessonReply(it.first, it.second, false) }
            ?: KnowledgeReply("Munnadi entha lesson-um solala. 'teach me python' nu sollunga.", "Munnadi entha lesson-um solala.")
        if (isNext) return nextReply(packs)
        if (wantsList) return listReply(packs, t)

        // Only search packs when the message looks like a learning request, or names a pack topic.
        val topicHit = packs.firstOrNull { p -> topicWords(p).any { w -> Regex("\\b" + Regex.escape(w) + "\\b").containsMatchIn(t) } }
        if (!isTeach && topicHit == null) return null

        val found = search(packs, t)
        if (found != null) return lessonReply(found.first, found.second, true)
        return if (topicHit != null) lessonReply(topicHit, firstUnfinished(topicHit), true) else null
    }

    // ---------- search ----------

    private fun topicWords(p: Pack): List<String> = listOf(p.topic) + p.topic.split('-', '_', ' ')

    private val stop = setOf(
        "teach", "me", "explain", "learn", "about", "what", "is", "are", "the", "a", "an", "how", "does", "do", "why",
        "lesson", "to", "in", "of", "on", "and", "for", "sollu", "solli", "kudu", "pathi", "patri"
    )

    /** Small keyword scoring (no internet, no model): title 3 pts, keyword 4 pts, body 1 pt. */
    private fun search(packs: List<Pack>, t: String): Pair<Pack, Lesson>? {
        val words = t.split(Regex("[^\\p{L}\\p{N}]+")).filter { it.length > 1 && it !in stop }
        if (words.isEmpty()) return null
        var best: Pair<Pack, Lesson>? = null
        var bestScore = 0
        for (p in packs) {
            val packBonus = if (words.any { it in topicWords(p) }) 2 else 0
            for (l in p.lessons) {
                var s = 0
                val title = l.title.lowercase(Locale.ROOT)
                val body = l.body.lowercase(Locale.ROOT)
                for (w in words) {
                    if (w in topicWords(p)) continue
                    if (title.contains(w)) s += 3
                    if (l.keywords.any { it == w || (w.length > 3 && it.contains(w)) }) s += 4
                    if (body.contains(w)) s += 1
                }
                if (s > 0) s += packBonus
                if (s > bestScore) { bestScore = s; best = p to l }
            }
        }
        return if (bestScore >= 3) best else null
    }

    // ---------- lessons ----------

    private fun firstUnfinished(p: Pack): Lesson {
        val done = doneSet(p.id)
        return p.lessons.firstOrNull { it.id !in done } ?: p.lessons.first()
    }

    private fun currentLesson(packs: List<Pack>): Pair<Pack, Lesson>? {
        val pid = prefs.getString("cur_pack", null) ?: return null
        val lid = prefs.getString("cur_lesson", null) ?: return null
        val p = packs.firstOrNull { it.id == pid } ?: return null
        val l = p.lessons.firstOrNull { it.id == lid } ?: return null
        return p to l
    }

    private fun nextReply(packs: List<Pack>): KnowledgeReply {
        val cur = currentLesson(packs)
            ?: return KnowledgeReply("Munnadi lesson start pannala. 'teach me python' illa 'teach me etios' nu sollunga.", "Munnadi lesson start pannala.")
        val (p, l) = cur
        val i = p.lessons.indexOfFirst { it.id == l.id }
        return if (i + 1 < p.lessons.size) lessonReply(p, p.lessons[i + 1], false)
        else KnowledgeReply("\"${p.title}\" pack-la ellaa lessons-um mudinjuduchu! Quiz pannalam: 'quiz me'.", "${p.title} ellaa lessons-um mudinjuduchu.")
    }

    private fun lessonReply(p: Pack, l: Lesson, announce: Boolean): KnowledgeReply {
        prefs.edit().putString("cur_pack", p.id).putString("cur_lesson", l.id).apply()
        markDone(p.id, l.id)
        val n = p.lessons.indexOfFirst { it.id == l.id } + 1
        val head = "${p.title} — lesson $n/${p.lessons.size}: ${l.title}"
        val tail = StringBuilder("\n\n")
        if (l.quiz.isNotEmpty()) tail.append("'quiz me' = intha lesson-kku kelvi. ")
        if (n < p.lessons.size) tail.append("'next' = adutha lesson.") else tail.append("Idhu last lesson.")
        return KnowledgeReply(head + "\n\n" + l.body + tail, speakable(head, l.body), saveable = true)
    }

    /** Spoken version: no code blocks, no markdown symbols, limited length. */
    private fun speakable(head: String, body: String): String {
        var s = body.replace(Regex("```[\\s\\S]*?```"), " (code screen-la irukku) ")
        s = s.replace(Regex("[`*#>|_]"), "").replace(Regex("\\s+"), " ").trim()
        if (s.length > 700) {
            val cut = s.substring(0, 700)
            val dot = maxOf(cut.lastIndexOf('.'), cut.lastIndexOf('!'), cut.lastIndexOf('?'))
            s = (if (dot > 300) cut.substring(0, dot + 1) else cut) + " Meethi screen-la paarunga."
        }
        return head.substringAfter(": ") + ". " + s
    }

    private fun listReply(packs: List<Pack>, t: String): KnowledgeReply {
        val only = packs.firstOrNull { p -> topicWords(p).any { t.contains(it) } }
        val sel = if (only != null) listOf(only) else packs
        val sb = StringBuilder()
        for (p in sel) {
            val done = doneSet(p.id)
            sb.append(p.title).append(" (").append(done.size).append('/').append(p.lessons.size).append(" mudinjathu)\n")
            p.lessons.forEachIndexed { i, l -> sb.append(' ').append(i + 1).append(". ").append(l.title).append(if (l.id in done) " ✓" else "").append('\n') }
            sb.append('\n')
        }
        sb.append("Start panna: 'teach me <topic>'.")
        return KnowledgeReply(sb.toString().trim(), "Lessons list screen-la irukku.")
    }

    private fun progressReply(packs: List<Pack>): KnowledgeReply {
        val lines = packs.map { p -> "${p.title}: ${doneSet(p.id).size}/${p.lessons.size} lessons" }
        val text = lines.joinToString("\n")
        return KnowledgeReply(text, "Progress screen-la irukku.")
    }

    // ---------- progress storage ----------

    private fun doneSet(packId: String): Set<String> =
        prefs.getStringSet("done_$packId", emptySet())?.toSet() ?: emptySet()

    private fun markDone(packId: String, lessonId: String) {
        val s = doneSet(packId).toMutableSet(); s.add(lessonId)
        prefs.edit().putStringSet("done_$packId", s).apply()
    }

    // ---------- quiz ----------

    private class QuizState(val title: String, val qs: List<QuizQ>, var i: Int = 0, var score: Int = 0)

    private fun startQuiz(packs: List<Pack>, t: String): KnowledgeReply {
        val cur = currentLesson(packs)
        val named = packs.firstOrNull { p -> topicWords(p).any { t.contains(it) } }
        val qs: List<QuizQ>
        val title: String
        if (named != null && (cur == null || cur.first.id != named.id)) {
            qs = named.lessons.flatMap { it.quiz }.shuffled().take(5); title = named.title
        } else if (cur != null) {
            val pool = cur.second.quiz
            qs = (if (pool.size >= 3) pool.shuffled().take(3) else pool); title = cur.second.title
        } else {
            return KnowledgeReply("Entha topic-la quiz? Example: 'quiz me python'. Illa munnadi oru lesson padinga.", "Entha topic-la quiz?")
        }
        if (qs.isEmpty()) return KnowledgeReply("Intha lesson-kku quiz illa. 'next' sollunga.", "Intha lesson-kku quiz illa.")
        quiz = QuizState(title, qs)
        return askQuestion(quiz!!, prefix = "Quiz: $title (${qs.size} kelvi). Number illa letter-la bathil sollunga. 'stop' = nirutthu.\n\n")
    }

    private fun askQuestion(q: QuizState, prefix: String = ""): KnowledgeReply {
        val item = q.qs[q.i]
        val letters = "ABCDEFGH"
        val opts = item.options.mapIndexed { i, o -> "${letters[i]}) $o" }.joinToString("\n")
        val text = prefix + "Q${q.i + 1}/${q.qs.size}: ${item.q}\n$opts"
        val spoken = "Question ${q.i + 1}. " + item.q.replace(Regex("[`*#]"), "") + ". " +
            item.options.mapIndexed { i, o -> "Option ${letters[i]}: " + o.replace(Regex("[`*#]"), "") }.joinToString(". ")
        return KnowledgeReply(text, spoken)
    }

    private fun answerQuiz(q: QuizState, t: String): KnowledgeReply {
        val item = q.qs[q.i]
        val letters = "abcdefgh"
        var pick = -1
        val cleaned = t.removePrefix("option ").removePrefix("answer ").trim().trimEnd(')', '.')
        if (cleaned.length == 1 && cleaned[0] in letters) pick = letters.indexOf(cleaned[0])
        else if (cleaned.length == 1 && cleaned[0].isDigit()) pick = cleaned[0].digitToInt() - 1
        else {
            val w = mapOf("one" to 0, "two" to 1, "three" to 2, "four" to 3, "onnu" to 0, "rendu" to 1, "moonu" to 2, "naalu" to 3)
            if (cleaned in w) pick = w.getValue(cleaned)
            else {
                val idx = item.options.indexOfFirst { it.lowercase(Locale.ROOT) == cleaned }
                if (idx >= 0) pick = idx
            }
        }
        if (pick !in item.options.indices) {
            return KnowledgeReply("Puriyala. A, B, C nu illa 1, 2, 3 nu sollunga. ('stop' = nirutthu)", "Puriyala. A B C nu sollunga.")
        }
        val right = pick == item.answer
        if (right) q.score++
        val fb = (if (right) "Correct!" else "Illa. Sariyana bathil: " + "ABCDEFGH"[item.answer] + ") " + item.options[item.answer]) +
            (if (item.why.isNotBlank()) "\n" + item.why else "")
        q.i++
        if (q.i >= q.qs.size) {
            quiz = null
            val total = q.qs.size
            val verdict = when {
                q.score == total -> "Semma! Ellaame correct."
                q.score * 2 >= total -> "Nalla try. Konjam marupadi paarunga."
                else -> "Paravaalla, lesson-a marupadiyum paarunga ('repeat')."
            }
            val msg = "$fb\n\nMudinjuduchu: ${q.score}/$total. $verdict"
            return KnowledgeReply(msg, (if (right) "Correct." else "Illa.") + " Score ${q.score} out of $total. $verdict")
        }
        val next = askQuestion(q)
        return KnowledgeReply(fb + "\n\n" + next.text, (if (right) "Correct. " else "Illa. Sariyana bathil " + "ABCDEFGH"[item.answer] + ". ") + next.spoken)
    }

    companion object {
        // Static: the wake-word service creates a new engine per command, quiz must survive that.
        @Volatile private var quiz: QuizState? = null
    }
}
