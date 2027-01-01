package com.monixa.app.research

import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Research engine: like a human browsing, but through APIs, not a screen.
 * Online only. Steps: search -> fetch top pages -> summarise with Gemini -> save facts.
 * It cannot log in, solve CAPTCHA, or read paywalled / private pages.
 * Tavily free tier: 1,000 credits/month, no card. Key is user-entered in Settings.
 * If no Tavily key, research falls back to Gemini alone (no live sources).
 */
class ResearchEngine(private val tavilyKey: String, private val geminiKey: String) {

    data class Source(val title: String, val url: String, val snippet: String)

    fun search(query: String): List<Source> {
        if (tavilyKey.isBlank()) return emptyList()
        return try {
            val url = URL("https://api.tavily.com/search")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            val body = JSONObject()
                .put("api_key", tavilyKey)
                .put("query", query)
                .put("max_results", 5)
                .put("include_answer", false).toString()
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            if (conn.responseCode != 200) return emptyList()
            val root = JSONObject(conn.inputStream.bufferedReader().readText())
            val out = mutableListOf<Source>()
            val arr: JSONArray = root.optJSONArray("results") ?: return out
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                out.add(Source(o.optString("title"), o.optString("url"), o.optString("content").take(500)))
            }
            out
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun fetchPageText(pageUrl: String): String {
        return try {
            val conn = URL(pageUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", "Monixa/0.1 research")
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            val html = conn.inputStream.bufferedReader().readText()
            // Very small HTML -> text strip. No JS rendering, so JS-only pages will be thin.
            html.replace(Regex("<script[\\s\\S]*?</script>"), " ")
                .replace(Regex("<style[\\s\\S]*?</style>"), " ")
                .replace(Regex("<[^>]+>"), " ")
                .replace(Regex("\\s+"), " ").trim().take(8000)
        } catch (e: Exception) {
            ""
        }
    }

    fun research(question: String, geminiAnswer: (String) -> String): String {
        val sources = search(question)
        if (sources.isEmpty()) return geminiAnswer(question)
        val context = sources.joinToString("\n\n") { s ->
            "Source: ${s.title} (${s.url})\n${s.snippet}"
        }
        val prompt = "Research this question using ONLY the sources below. Cite the source URL for each fact. If sources disagree, say so. Question: $question\n\n$context"
        val answer = geminiAnswer(prompt)
        return answer + "\n\nSources:\n" + sources.joinToString("\n") { "- ${it.title}: ${it.url}" }
    }

    /**
     * Same as [research] but returns null when the AI call fails, so a failure
     * string is never shown or saved as if it were a real answer.
     */
    fun researchOrNull(question: String, ask: (String) -> String?): String? {
        val sources = search(question)
        if (sources.isEmpty()) return ask(question)
        val context = sources.joinToString("\n\n") { s ->
            "Source: ${s.title} (${s.url})\n${s.snippet}"
        }
        val prompt = "Research this question using ONLY the sources below. Cite the source URL for each fact. If sources disagree, say so. Question: $question\n\n$context"
        val answer = ask(prompt) ?: return null
        return answer + "\n\nSources:\n" + sources.joinToString("\n") { "- ${it.title}: ${it.url}" }
    }

    companion object {
        fun encode(q: String) = URLEncoder.encode(q, "UTF-8")
    }
}
