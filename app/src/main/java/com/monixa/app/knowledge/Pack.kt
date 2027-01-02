package com.monixa.app.knowledge

import org.json.JSONArray
import org.json.JSONObject

/** One multiple-choice question. [answer] is the 0-based index of the right option. */
data class QuizQ(val q: String, val options: List<String>, val answer: Int, val why: String)

data class Lesson(
    val id: String,
    val title: String,
    val keywords: List<String>,
    val body: String,
    val quiz: List<QuizQ>
)

/** A teaching pack: plain data (JSON). It never contains code that the app runs. */
data class Pack(
    val id: String,
    val title: String,
    val topic: String,        // e.g. "python", "etios"
    val version: Int,
    val lessons: List<Lesson>
)

/** One English-practice conversation step. */
data class CoachTurn(val teacher: String, val expect: List<String>, val model: String, val tip: String)
data class Scenario(val id: String, val title: String, val intro: String, val turns: List<CoachTurn>)
data class MistakeRule(val pattern: String, val fix: String, val why: String)
data class CoachPack(
    val id: String,
    val version: Int,
    val scenarios: List<Scenario>,
    val rules: List<MistakeRule>
)

object PackParser {
    private fun strList(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        val out = ArrayList<String>(a.length())
        for (i in 0 until a.length()) out.add(a.optString(i))
        return out
    }

    /** Returns null if the JSON is broken or not a valid pack (so a bad download can never break the app). */
    fun parsePack(json: String): Pack? = try {
        val o = JSONObject(json)
        if (o.optString("type", "teach") != "teach") null else {
            val lessons = ArrayList<Lesson>()
            val la = o.getJSONArray("lessons")
            for (i in 0 until la.length()) {
                val l = la.getJSONObject(i)
                val quiz = ArrayList<QuizQ>()
                val qa = l.optJSONArray("quiz")
                if (qa != null) for (j in 0 until qa.length()) {
                    val q = qa.getJSONObject(j)
                    val opts = strList(q.getJSONArray("options"))
                    val ans = q.getInt("answer")
                    if (opts.size >= 2 && ans in opts.indices) {
                        quiz.add(QuizQ(q.getString("q"), opts, ans, q.optString("why")))
                    }
                }
                lessons.add(
                    Lesson(
                        l.getString("id"), l.getString("title"),
                        strList(l.optJSONArray("keywords")).map { it.lowercase() },
                        l.getString("body"), quiz
                    )
                )
            }
            if (lessons.isEmpty()) null
            else Pack(o.getString("id"), o.getString("title"), o.getString("topic").lowercase(), o.getInt("version"), lessons)
        }
    } catch (e: Exception) {
        null
    }

    fun parseCoach(json: String): CoachPack? = try {
        val o = JSONObject(json)
        if (o.optString("type") != "coach") null else {
            val scs = ArrayList<Scenario>()
            val sa = o.getJSONArray("scenarios")
            for (i in 0 until sa.length()) {
                val s = sa.getJSONObject(i)
                val turns = ArrayList<CoachTurn>()
                val ta = s.getJSONArray("turns")
                for (j in 0 until ta.length()) {
                    val t = ta.getJSONObject(j)
                    turns.add(CoachTurn(t.getString("teacher"), strList(t.optJSONArray("expect")).map { it.lowercase() }, t.optString("model"), t.optString("tip")))
                }
                if (turns.isNotEmpty()) scs.add(Scenario(s.getString("id"), s.getString("title"), s.optString("intro"), turns))
            }
            val rules = ArrayList<MistakeRule>()
            val ra = o.optJSONArray("rules")
            if (ra != null) for (i in 0 until ra.length()) {
                val r = ra.getJSONObject(i)
                try {
                    Regex(r.getString("pattern")) // reject invalid regex
                    rules.add(MistakeRule(r.getString("pattern"), r.getString("fix"), r.optString("why")))
                } catch (e: Exception) {
                }
            }
            CoachPack(o.getString("id"), o.getInt("version"), scs, rules)
        }
    } catch (e: Exception) {
        null
    }
}
