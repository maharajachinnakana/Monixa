package com.monixa.app.control

import android.content.Context

/**
 * MONIXA control — user is always in charge.
 * Modes:
 * OFF    — everything stops. No listening, no speaking, no proactive suggestions. Kill switch.
 * SILENT — MONIXA works only when you call it. It will NOT talk on its own. Text answers only.
 * SOUND  — MONIXA may speak and may give a proactive suggestion (max 1 at a time, text first).
 *
 * Default mode is SILENT. MONIXA never changes its own mode.
 * The dashboard has a big OFF button. OFF stops the voice engine immediately.
 */
enum class MonixaMode { OFF, SILENT, SOUND }

class MonixaControl(context: Context) {
    private val prefs = context.getSharedPreferences("monixa_control", Context.MODE_PRIVATE)

    fun mode(): MonixaMode {
        val name = prefs.getString("mode", "SILENT") ?: "SILENT"
        return try { MonixaMode.valueOf(name) } catch (e: Exception) { MonixaMode.SILENT }
    }

    fun setMode(mode: MonixaMode) {
        prefs.edit().putString("mode", mode.name).apply()
    }

    fun isOff() = mode() == MonixaMode.OFF
    fun canSpeakProactively() = mode() == MonixaMode.SOUND
    fun canSpeakWhenAsked() = mode() != MonixaMode.OFF

    /** Accessibility / screen help is OFF by default. User must enable it in Android Settings. */
    fun screenHelpEnabled(): Boolean = prefs.getBoolean("screen_help", false)
    fun setScreenHelp(enabled: Boolean) {
        prefs.edit().putBoolean("screen_help", enabled).apply()
    }
}
