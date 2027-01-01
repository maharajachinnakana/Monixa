package com.monixa.app.brain

import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

/**
 * Online brain: Gemini API free tier.
 * API key is entered by the user in Settings, never hardcoded, never in git.
 * If key is missing or call fails, caller falls back to OfflineBrain.
 * Model name is one string so a newer free model can be swapped in later.
 */
class OnlineBrain(private val apiKey: String) {

    fun answer(question: String): String {
        if (apiKey.isBlank()) return "ONLINE_KEY_MISSING"
        return try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash-lite:generateContent")
            val conn = url.openConnection() as HttpURLConnection
            conn.requestMethod = "POST"
            conn.setRequestProperty("Content-Type", "application/json")
            // Key goes in a header, not in the URL, so it never shows up in logs.
            conn.setRequestProperty("x-goog-api-key", apiKey)
            conn.doOutput = true
            conn.connectTimeout = 15000
            conn.readTimeout = 30000
            val body = JSONObject()
                .put("contents", org.json.JSONArray().put(
                    JSONObject().put("parts", org.json.JSONArray().put(
                        JSONObject().put("text", "You are Monixa, a helpful personal voice assistant. Answer briefly in the user's language (Tamil, English or Malayalam as they use). Question: $question")
                    ))
                )).toString()
            OutputStreamWriter(conn.outputStream).use { it.write(body) }
            if (conn.responseCode != 200) return "ONLINE_FAILED"
            val text = conn.inputStream.bufferedReader().readText()
            val root = JSONObject(text)
            root.getJSONArray("candidates").getJSONObject(0)
                .getJSONObject("content").getJSONArray("parts")
                .getJSONObject(0).getString("text")
        } catch (e: Exception) {
            "ONLINE_FAILED"
        }
    }
}
