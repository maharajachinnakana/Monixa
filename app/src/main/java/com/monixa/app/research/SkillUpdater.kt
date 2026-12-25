package com.monixa.app.research

import android.content.Context
import com.monixa.app.memory.MemoryStore
import java.net.HttpURLConnection
import java.net.URL

/**
 * Skill updater: keeps skills at peak WITHOUT retraining the model.
 * How it works:
 * 1. Online + Wi-Fi: download a signed skill-pack JSON (data only, never code — Play forbids downloading executable code).
 * 2. Save new facts / commands into MemoryStore + local skill-pack file.
 * 3. Offline: MONIXA answers from that saved pack + RAG facts. That is why offline stays useful.
 * 4. Model weights never change on the phone. New tech is learned as DATA, not as weights.
 *
 * Daily job (WorkManager, Phase 10) will call refresh() once a day on Wi-Fi + charging.
 * v0.1: refresh() is called manually from the dashboard / on app start when online.
 */
class SkillUpdater(private val context: Context) {
    private val memory = MemoryStore(context)

    // Skill pack hosted in this repo (GitHub raw). Data only.
    private val packUrl = "https://raw.githubusercontent.com/maharajachinnakana/Monixa/main/skills/skill-pack-v1.json"

    fun refresh(): String {
        return try {
            val conn = URL(packUrl).openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (conn.responseCode != 200) return "Skill update fail: HTTP ${conn.responseCode}"
            val json = conn.inputStream.bufferedReader().readText()
            context.openFileOutput("skill-pack-v1.json", Context.MODE_PRIVATE).use {
                it.write(json.toByteArray())
            }
            memory.saveFact("Skill pack updated: $json".take(500))
            "Skill pack update aachu. Offline-la ithu use aagum."
        } catch (e: Exception) {
            "Skill update fail: ${e.message}. Offline pack thaan use aagum."
        }
    }

    fun loadLocalPack(): String {
        return try {
            context.openFileInput("skill-pack-v1.json").bufferedReader().readText()
        } catch (e: Exception) {
            ""
        }
    }
}
