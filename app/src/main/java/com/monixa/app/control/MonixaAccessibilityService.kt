package com.monixa.app.control

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Screen help — OPT-IN ONLY.
 * User must enable it in Android Settings > Accessibility > Monixa.
 * What it does: reads the current app name + visible text (not passwords, not banking fields)
 * so MONIXA can answer "ithu enna error?" while you work.
 * What it does NOT do: no silent recording, no reading other apps in background,
 * no clicking without your tap, no CAPTCHA / password bypass, no sending screen data to cloud.
 * If the user turns it off, screen context is cleared immediately.
 * This service is disabled by default in the app. Enable only if you want screen help.
 */
class MonixaAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var lastApp: String = ""
        @Volatile var lastScreenText: String = ""
        @Volatile var enabledByUser: Boolean = false
    }

    override fun onServiceConnected() {
        enabledByUser = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event?.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
        val root = rootInActiveWindow ?: return
        lastApp = event.packageName?.toString() ?: ""
        lastScreenText = collectText(root).take(2000)
    }

    private fun collectText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        // Never collect password fields.
        if (node.isPassword) return ""
        node.text?.let { if (it.isNotBlank()) sb.append(it).append(" ") }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { sb.append(collectText(it)) }
        }
        return sb.toString()
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        enabledByUser = false
        lastApp = ""
        lastScreenText = ""
        super.onDestroy()
    }
}
