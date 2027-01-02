package com.monixa.app.knowledge

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * Downloads new / better teaching packs (DATA ONLY, JSON) from the project's GitHub.
 *
 * Safety:
 *  - file names are whitelisted (a-z 0-9 _ -), so a bad index cannot write elsewhere
 *  - sha256 from index.json must match (detects corrupt / partial downloads)
 *  - the JSON must parse as a valid pack with the same id before it replaces anything
 *  - written to a temp file then renamed: the old pack stays if anything fails
 *  - packs are never executed, only read as text
 * Honest limit: index.json and packs come from the same GitHub repo, so the hash
 * protects against corruption, not against someone who controls the repo.
 */
class PackUpdater(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("monixa_packs_update", Context.MODE_PRIVATE)

    fun onWifi(): Boolean {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val net = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(net) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun lastCheck(): Long = prefs.getLong("last", 0L)

    /** Called when the app opens: at most once per 24h, Wi-Fi only. Silent. */
    fun autoIfDue() {
        if (System.currentTimeMillis() - lastCheck() < 24L * 3600_000L) return
        if (!onWifi()) return
        updateNow()
    }

    private fun get(url: String, maxBytes: Int): ByteArray? {
        val c = URL(url).openConnection() as HttpURLConnection
        return try {
            c.connectTimeout = 10_000
            c.readTimeout = 20_000
            if (c.responseCode != 200) null else {
                val buf = java.io.ByteArrayOutputStream()
                c.inputStream.use { ins ->
                    val chunk = ByteArray(8192)
                    while (true) {
                        val n = ins.read(chunk)
                        if (n < 0) break
                        buf.write(chunk, 0, n)
                        if (buf.size() > maxBytes) return null
                    }
                }
                buf.toByteArray()
            }
        } catch (e: Exception) {
            null
        } finally {
            c.disconnect()
        }
    }

    private fun sha256(b: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(b).joinToString("") { "%02x".format(it) }

    /** Blocking (call from a background thread). Returns a short message for the user. */
    fun updateNow(): String {
        val raw = get(INDEX_URL, 200_000)
            ?: return "Update check panna mudiyala (internet illa illa GitHub-la pack illa)."
        prefs.edit().putLong("last", System.currentTimeMillis()).apply()
        val idx = try { JSONObject(String(raw, Charsets.UTF_8)) } catch (e: Exception) { return "Update list puriyala (index.json kedu)." }
        val arr = idx.optJSONArray("packs") ?: return "Update list-la packs illa."
        val installed = PackStore(appContext).installedVersions()
        val dir = File(appContext.filesDir, "packs").apply { mkdirs() }
        var updated = 0
        var failed = 0
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val id = e.optString("id")
            val file = e.optString("file")
            val ver = e.optInt("version", 0)
            val sha = e.optString("sha256").lowercase()
            if (!Regex("^[a-z0-9_-]{1,60}\\.json$").matches(file) || id.isBlank() || sha.length != 64) { failed++; continue }
            if (ver <= (installed[id] ?: 0)) continue
            val bytes = get(BASE_URL + file, 3_000_000)
            if (bytes == null || sha256(bytes) != sha) { failed++; continue }
            val text = String(bytes, Charsets.UTF_8)
            val valid = PackParser.parsePack(text)?.let { it.id == id && it.version == ver }
                ?: PackParser.parseCoach(text)?.let { it.id == id && it.version == ver }
                ?: false
            if (!valid) { failed++; continue }
            try {
                val tmp = File(dir, "$file.tmp")
                tmp.writeBytes(bytes)
                val dest = File(dir, file)
                if (!tmp.renameTo(dest)) { dest.delete(); if (!tmp.renameTo(dest)) { tmp.delete(); failed++; continue } }
                updated++
            } catch (ex: Exception) {
                failed++
            }
        }
        return when {
            updated > 0 && failed == 0 -> "$updated pack update aagiduchu."
            updated > 0 -> "$updated pack update aachu, $failed fail aachu (pazhaiya version irukku, paravaalla)."
            failed > 0 -> "Update fail aachu ($failed). Pazhaiya packs work aagum."
            else -> "Ellaa packs-um latest."
        }
    }

    companion object {
        const val BASE_URL = "https://raw.githubusercontent.com/maharajachinnakana/Monixa/main/packs/"
        const val INDEX_URL = BASE_URL + "index.json"
    }
}
