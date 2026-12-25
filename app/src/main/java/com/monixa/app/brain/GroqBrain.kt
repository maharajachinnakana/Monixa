package com.monixa.app.brain

import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Groq brain — backup #2 after OpenRouter. Very fast.
 * Free plan (checked 25 Dec 2026): 10 requests/minute, 100/day, no card.
 * Default model: openai/gpt-oss-20b. Llama models left the free tier in Aug 2026 — do not use them.
 * Key is user-entered in Settings, never hardcoded.
 */
class GroqBrain(private val apiKey: String) {
    companion object { const val MODEL = "openai/gpt-oss-20b" }

    fun answer(question: String): String {
        if (apiKey.isBlank()) return "ONLINE_KEY_MISSING"
        return try {
            val url = URL("https://api.groq.com/openai/v1/chat/completions")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $apiKey")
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
