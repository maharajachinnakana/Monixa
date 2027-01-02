package com.monixa.app.coach

import android.content.Context
import com.monixa.app.knowledge.CoachPack
import com.monixa.app.knowledge.PackStore
import com.monixa.app.knowledge.Scenario
import java.util.Locale

/** [text] is shown, [spoken] is read in English voice, [end] = practice finished (stop auto-listening). */
data class CoachReply(val text: String, val spoken: String, val end: Boolean = false)

/**
 * Spoken-English practice, like a teacher sitting opposite.
 *
 * Offline: scripted scenarios from the coach pack (teacher asks, you answer, Monixa
 * checks expected words + common mistakes and gives one correction and a model answer).
 * Online: free conversation; the cloud brain plays the teacher (see [freeChatPrompt]).
 *
 * Honest limit: offline checking is keyword + pattern based. It cannot judge
 * pronunciation; it only sees the text the phone's speech recogniser produced.
 */
class EnglishCoach(context: Context) {
    private val pack: CoachPack? = PackStore(context.applicationContext).coachPack()

    fun isActive(): Boolean = state != null
    fun isFree(): Boolean = state?.free == true

    private class State(val scenario: Scenario?, val free: Boolean, var turn: Int = 0, var mistakes: Int = 0,
                        val history: ArrayList<String> = ArrayList())

    fun scenarioTitles(): List<String> = pack?.scenarios?.map { it.title }.orEmpty()

    fun start(request: String, online: Boolean): CoachReply {
        val t = request.lowercase(Locale.ROOT)
        val p = pack
        val sc = p?.scenarios?.firstOrNull { s -> s.id.replace('-', ' ').split(' ').any { w -> w.length > 3 && t.contains(w) } || t.contains(s.title.lowercase(Locale.ROOT)) }
        val free = online && (t.contains("free") || t.contains("chat") || t.contains("conversation") || sc == null && p == null)
        if (free) {
            state = State(null, true)
            val hello = "Hi! I'm your English teacher today. Let's just talk. How was your day? Say 'stop practice' when you want to finish."
            state!!.history.add("Teacher: How was your day?")
            return CoachReply(hello, hello)
        }
        if (p == null || p.scenarios.isEmpty()) {
            return CoachReply("Practice pack phone-la illa. 'update skills' sollunga (internet venum), illa online-la 'english practice free chat' sollunga.",
                "Practice pack illa. Update skills sollunga.", end = true)
        }
        val chosen = sc ?: p.scenarios.random()
        state = State(chosen, false)
        val first = chosen.turns[0].teacher
        val text = "Practice: ${chosen.title}\n${chosen.intro}\n\nTeacher: $first\n\n(Bathil English-la sollunga. 'stop practice' = mudichidu.)"
        return CoachReply(text, (if (chosen.intro.isNotBlank()) chosen.intro + " " else "") + first)
    }

    /** Free-chat prompt for the cloud brain (last turns kept on the phone only during this session). */
    fun freeChatPrompt(userSaid: String): String {
        val st = state ?: return userSaid
        st.history.add("Student: $userSaid")
        val recent = st.history.takeLast(10).joinToString("\n")
        return "You are a friendly English speaking teacher talking with an Indian (Tamil) learner at beginner-intermediate level. " +
            "Reply in simple English only, maximum 3 short sentences. First, if the student made a grammar mistake, say the corrected sentence once " +
            "in the form: Better: <sentence>. Then continue the conversation with ONE easy question. Do not use markdown.\n\nConversation so far:\n" + recent + "\nTeacher:"
    }

    fun recordTeacher(text: String) {
        state?.history?.add("Teacher: " + text.take(300))
    }

    fun stop(): CoachReply {
        val st = state
        state = null
        val msg = if (st != null && !st.free && st.scenario != null)
            "Practice mudinjuduchu. Nalla try! Mistakes: ${st.mistakes}. Marupadiyum pannalam: 'english practice'."
        else "Practice mudinjuduchu. Nalla try! Marupadiyum 'english practice' nu sollunga."
        return CoachReply(msg, "Practice finished. Good job. Let's practise again soon.", end = true)
    }

    /** Offline scripted turn. Returns null only if practice is not running. */
    fun answer(said: String): CoachReply? {
        val st = state ?: return null
        val low = said.lowercase(Locale.ROOT).trim()
        if (low in setOf("stop practice", "stop", "end practice", "exit practice", "practice stop", "mudichidu")) return stop()
        if (st.free) return null // free chat is answered by the cloud brain in Orchestrator
        val sc = st.scenario ?: return stop()
        val turn = sc.turns[st.turn]

        val feedback = StringBuilder()
        var mistakeText: String? = null
        for (r in pack?.rules.orEmpty()) {
            if (Regex(r.pattern, RegexOption.IGNORE_CASE).containsMatchIn(said)) {
                mistakeText = "Correction: ${r.fix}" + (if (r.why.isNotBlank()) " (${r.why})" else "")
                st.mistakes++
                break
            }
        }
        val hit = turn.expect.isEmpty() || turn.expect.any { low.contains(it) }
        if (mistakeText != null) feedback.append(mistakeText).append('\n')
        if (!hit) {
            feedback.append("Nalla try. Oru example: \"${turn.model}\"").append('\n')
            if (turn.tip.isNotBlank()) feedback.append("Tip: ").append(turn.tip).append('\n')
        } else if (mistakeText == null) {
            feedback.append("Good!").append('\n')
            if (turn.tip.isNotBlank()) feedback.append("Tip: ").append(turn.tip).append('\n')
        }

        st.turn++
        if (st.turn >= sc.turns.size) {
            state = null
            val end = "Practice mudinjuduchu! Mistakes: ${st.mistakes}. Super. Marupadiyum 'english practice' sollunga."
            val spokenFb = feedback.toString().replace(Regex("\\(.*?\\)"), "")
            return CoachReply(feedback.toString().trim() + "\n\n" + end, spokenFb + " Practice finished. Well done.", end = true)
        }
        val nextQ = sc.turns[st.turn].teacher
        return CoachReply(feedback.toString().trim() + "\n\nTeacher: " + nextQ, speakFeedback(feedback.toString(), hit, turn.model) + " " + nextQ)
    }

    private fun speakFeedback(fb: String, hit: Boolean, model: String): String {
        val lines = fb.lines().map { it.trim() }.filter { it.isNotBlank() }
        val out = StringBuilder()
        for (l in lines) {
            when {
                l.startsWith("Correction:") -> out.append("Better to say: ").append(l.removePrefix("Correction:").replace(Regex("\\(.*?\\)"), "").trim()).append(". ")
                l.startsWith("Tip:") -> {}
                l.startsWith("Good") -> out.append("Good. ")
                l.startsWith("Nalla try") -> out.append("Good try. You can say: ").append(model).append(". ")
            }
        }
        return out.toString().trim()
    }

    companion object {
        // Static so it survives the new-instance-per-command pattern.
        @Volatile private var state: State? = null
    }
}
