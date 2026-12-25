package com.monixa.app.control

/**
 * Proactive friend mode — with hard limits.
 * - Only runs when mode == SOUND.
 * - SILENT: no auto-talk, no auto-suggestion. Only answers when asked.
 * - OFF: nothing.
 * - Suggestions are text first, spoken only in SOUND mode, one at a time.
 * - Never interrupts a call, never speaks passwords / OTPs / banking screens.
 * This is a friend that waits for your permission to speak, not a spy.
 */
class ProactiveEngine(private val control: MonixaControl) {

    fun shouldSpeakProactively(): Boolean = control.canSpeakProactively()

    fun suggestionFor(screenApp: String, screenText: String): String? {
        if (!control.canSpeakProactively()) return null
        if (screenText.isBlank()) return null
        // v0.3: very small rules. Real suggestions come from the online brain in later phases.
        return when {
            screenApp.contains("youtube", ignoreCase = true) -> "YouTube-la irukkeenga — video pathi doubt iruntha kekkalam."
            screenText.contains("error", ignoreCase = true) -> "Screen-la error theriyuthu — atha copy panni kekkalam, naan explain pannuven."
            else -> null
        }
    }
}
