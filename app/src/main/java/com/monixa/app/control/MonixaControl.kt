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

    /**
     * Two SEPARATE permissions, both OFF by default, user controls each:
     * 1. Screen access (paakka) — MONIXA can read what is on the screen.
     * 2. Phone control (seiyya) — MONIXA can click, scroll, back, home.
     * Turning one off never affects the other. OFF mode stops both.
     * Android Accessibility must also be enabled in phone Settings.
     */
    fun screenAccess(): Boolean = prefs.getBoolean("screen_access", false)
    fun setScreenAccess(enabled: Boolean) {
        prefs.edit().putBoolean("screen_access", enabled).apply()
        if (!enabled) {
            MonixaAccessibilityService.lastScreenText = ""
            MonixaAccessibilityService.lastApp = ""
        }
    }

    fun phoneControl(): Boolean = prefs.getBoolean("phone_control", false)
    fun setPhoneControl(enabled: Boolean) {
        prefs.edit().putBoolean("phone_control", enabled).apply()
    }

    // Backwards-compatible names.
    fun screenHelpEnabled(): Boolean = screenAccess()
    fun setScreenHelp(enabled: Boolean) = setScreenAccess(enabled)
}
