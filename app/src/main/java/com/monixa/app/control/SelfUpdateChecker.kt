package com.monixa.app.control

import android.content.Context
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Self-update — MONIXA can check, research and prepare an update,
 * but it can NEVER install itself silently.
 * Flow: check GitHub releases -> show what is new -> ASK user permission ->
 * user taps Install -> Android shows the install screen -> user confirms.
 * No auto-install, no silent code download, no Play policy bypass.
 * Skill packs (data) can update silently in background; app code cannot.
 */
class SelfUpdateChecker(private val context: Context) {

    data class UpdateInfo(val version: String, val notes: String, val apkUrl: String)

    fun checkLatest(currentVersion: String): UpdateInfo? {
        return try {
            val url = URL("https://api.github.com/repos/maharajachinnakana/Monixa/releases/latest")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 15000
            conn.readTimeout = 20000
            if (conn.responseCode != 200) return null
            val root = JSONObject(conn.inputStream.bufferedReader().readText())
            val tag = root.optString("tag_name", "")
            if (tag.isBlank() || tag == currentVersion) return null
            val assets = root.optJSONArray("assets")
            var apkUrl = ""
            if (assets != null) {
                for (i in 0 until assets.length()) {
                    val a = assets.getJSONObject(i)
                    if (a.optString("name").endsWith(".apk")) apkUrl = a.optString("browser_download_url")
                }
            }
            UpdateInfo(tag, root.optString("body", ""), apkUrl)
        } catch (e: Exception) {
            null
        }
    }
}
