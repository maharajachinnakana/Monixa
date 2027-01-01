package com.monixa.app.control

import android.accessibilityservice.AccessibilityService
import android.os.Bundle
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo

/**
 * Screen access + phone control — two SEPARATE user permissions.
 *
 * 1. Screen access (paakka): reads current app + visible text so MONIXA can
 *    answer about what is on screen. Never password fields.
 * 2. Phone control (seiyya): click by text, scroll, back, home — only when
 *    the user has turned phone control ON, and only on the user's command.
 *
 * Both are OFF by default. Android Accessibility must also be enabled by the
 * user in phone Settings > Accessibility > Monixa. Turning a permission off
 * in MONIXA stops that capability immediately, even if Accessibility stays on.
 */
class MonixaAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile var instance: MonixaAccessibilityService? = null
        @Volatile var lastApp: String = ""
        @Volatile var lastScreenText: String = ""
        @Volatile var enabledByUser: Boolean = false

        /**
         * Banking / payment / password-manager / authenticator apps.
         * MONIXA never reads these screens and never clicks inside them.
         * (Pattern match on the package name, so new bank apps are covered too.)
         */
        private val SENSITIVE_PACKAGE_HINTS = listOf(
            "paisa", "phonepe", "paytm", "bhim", "upi", "npci", "bank", "wallet", "gpay",
            "sbi", "icici", "hdfc", "axis", "kotak", "pnb", "authenticator", "otp",
            "lastpass", "bitwarden", "1password", "keepass", "passwordmanager"
        )

        fun isSensitivePackage(pkg: String?): Boolean {
            val p = (pkg ?: "").lowercase()
            if (p.isEmpty()) return false
            return SENSITIVE_PACKAGE_HINTS.any { p.contains(it) }
        }
    }

    /** True if the app currently on screen is a banking/payment/password app. */
    fun inSensitiveApp(): Boolean = isSensitivePackage(rootInActiveWindow?.packageName?.toString())

    override fun onServiceConnected() {
        instance = this
        enabledByUser = true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (!MonixaControl(this).screenAccess()) return
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            event?.eventType != AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED) return
        val root = rootInActiveWindow ?: return
        lastApp = event.packageName?.toString() ?: ""
        if (isSensitivePackage(lastApp)) { lastScreenText = ""; return }
        lastScreenText = collectText(root).take(2000)
    }

    private fun collectText(node: AccessibilityNodeInfo): String {
        val sb = StringBuilder()
        if (node.isPassword) return ""
        node.text?.let { if (it.isNotBlank()) sb.append(it).append(" ") }
        node.contentDescription?.let { if (it.isNotBlank()) sb.append(it).append(" ") }
        for (i in 0 until node.childCount) {
            node.getChild(i)?.let { sb.append(collectText(it)) }
        }
        return sb.toString()
    }

    /** Fresh screen read, only if screen access permission is ON. */
    fun readScreenNow(): String {
        if (!MonixaControl(this).screenAccess()) return ""
        if (inSensitiveApp()) { lastScreenText = ""; return "" }
        val root = rootInActiveWindow ?: return lastScreenText
        lastScreenText = collectText(root).take(2000)
        return lastScreenText
    }

    private fun controlAllowed(): Boolean =
        MonixaControl(this).phoneControl() && !MonixaControl(this).isOff() && !inSensitiveApp()

    /** Click the first clickable node whose text/description contains [text]. */
    fun clickText(text: String): Boolean {
        if (!controlAllowed()) return false
        val root = rootInActiveWindow ?: return false
        val node = findNode(root, text.lowercase()) ?: return false
        var target: AccessibilityNodeInfo? = node
        while (target != null && !target.isClickable) target = target.parent
        return (target ?: node).performAction(AccessibilityNodeInfo.ACTION_CLICK)
    }

    private fun findNode(node: AccessibilityNodeInfo, needle: String): AccessibilityNodeInfo? {
        if (node.isPassword) return null
        val label = ((node.text?.toString() ?: "") + " " + (node.contentDescription?.toString() ?: "")).lowercase()
        if (label.contains(needle)) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findNode(child, needle)?.let { return it }
        }
        return null
    }

    fun scrollDown(): Boolean = scroll(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD)
    fun scrollUp(): Boolean = scroll(AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)

    private fun scroll(action: Int): Boolean {
        if (!controlAllowed()) return false
        val root = rootInActiveWindow ?: return false
        val scrollable = findScrollable(root) ?: return false
        return scrollable.performAction(action)
    }

    private fun findScrollable(node: AccessibilityNodeInfo): AccessibilityNodeInfo? {
        if (node.isScrollable) return node
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            findScrollable(child)?.let { return it }
        }
        return null
    }

    fun pressBack(): Boolean = controlAllowed() && performGlobalAction(GLOBAL_ACTION_BACK)
    fun pressHome(): Boolean = controlAllowed() && performGlobalAction(GLOBAL_ACTION_HOME)
    fun pressRecents(): Boolean = controlAllowed() && performGlobalAction(GLOBAL_ACTION_RECENTS)

    override fun onInterrupt() {}

    override fun onDestroy() {
        instance = null
        enabledByUser = false
        lastApp = ""
        lastScreenText = ""
        super.onDestroy()
    }
}
