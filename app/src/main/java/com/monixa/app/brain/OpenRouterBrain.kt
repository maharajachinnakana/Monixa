package com.monixa.app.brain

import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * OpenRouter brain — backup #1 after Gemini.
 * Free :free models, no card. Default model: google/gemma-4-31b-it:free.
 * Free limits (checked 25 Dec 2026): 20 requests/minute, 50/day. List rotates, so if this
 * model disappears, swap the MODEL string for another :free model from openrouter.ai/models.
 * Key is user-entered in Settings, never hardcoded.
 */
class OpenRouterBrain(private val apiKey: String) {
    companion object { const val MODEL = "google/gemma-4-31b-it:free" }

    fun answer(question: String): String {
        if (apiKey.isBlank()) return "ONLINE_KEY_MISSING"
        return try {
            val url = URL("https://openrouter.ai/api/v1/chat/completions")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
            conn.setRequestProperty("HTTP-Referer", "https://github.com/maharajachinnakana/Monixa")
            conn.setRequestProperty("X-Title", "Monixa")
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            val body = JSONObject()
                .put("model", MODEL)
                .put("messages", JSONArray().put(
                    JSONObject().put("role", "user").put("content", "You are Monixa, a helpful personal voice assistant. Answer briefly in the user's language. Question: $question")
                )).toString()
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            if (conn.responseCode != 200) return "ONLINE_FAILED"
            val root = JSONObject(conn.inputStream.bufferedReader().readText())
            root.getJSONArray("choices").getJSONObject(0)
                .getJSONObject("message").getString("content")
        } catch (e: Exception) {
            "ONLINE_FAILED"
        }
    }
}
