package com.monixa.app.control

import android.content.Context
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextView

/**
 * Dynamic-Island style overlay.
 * Idle: nothing on screen. Called ("Hey Monixa") or speaking: M bars animation
 * appears below the camera. Reply/report: a floating box expands from the bars,
 * sized to the text, then shrinks away. Needs "Display over other apps" permission.
 */
object MonixaOverlay {
    private var windowManager: WindowManager? = null
    private var root: LinearLayout? = null
    private var barsRow: LinearLayout? = null
    private var replyText: TextView? = null
    private val handler = Handler(Looper.getMainLooper())
    private var animating = false
    private var tick = 0
    private val hideRunnable = Runnable { hide() }

    fun canDraw(context: Context): Boolean = Settings.canDrawOverlays(context)

    fun showBars(context: Context) {
        if (!canDraw(context)) return
        handler.post {
            ensureView(context)
            handler.removeCallbacks(hideRunnable)
            replyText?.visibility = View.GONE
            root?.visibility = View.VISIBLE
            startAnimation()
        }
    }

    fun showReply(context: Context, text: String) {
        if (!canDraw(context)) return
        handler.post {
            ensureView(context)
            root?.visibility = View.VISIBLE
            replyText?.text = text
            replyText?.visibility = View.VISIBLE
            startAnimation()
            handler.removeCallbacks(hideRunnable)
            handler.postDelayed(hideRunnable, (4000 + text.length * 60L).coerceAtMost(15000L))
        }
    }

    fun hide() {
        handler.post {
            animating = false
            root?.visibility = View.GONE
        }
    }

    private fun ensureView(context: Context) {
        if (root != null) return
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        windowManager = wm
        val density = context.resources.displayMetrics.density
        fun dp(v: Int) = (v * density).toInt()

        val container = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(16), dp(10), dp(16), dp(12))
            background = GradientDrawable().apply {
                setColor(Color.BLACK)
                cornerRadius = dp(28).toFloat()
            }
            visibility = View.GONE
        }
        val bars = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        }
        val heights = listOf(12, 22, 34, 22, 12)
        heights.forEach { h ->
            val bar = View(context).apply {
                layoutParams = LinearLayout.LayoutParams(dp(6), dp(h)).apply {
                    marginStart = dp(3); marginEnd = dp(3)
                }
                background = GradientDrawable().apply {
                    setColor(Color.parseColor("#29B6F6"))
                    cornerRadius = dp(4).toFloat()
                }
            }
            bars.addView(bar)
        }
        val reply = TextView(context).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, 0)
            visibility = View.GONE
            maxWidth = dp(320)
        }
        container.addView(bars)
        container.addView(reply)
        root = container
        barsRow = bars
        replyText = reply

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = dp(12) // just below the camera, Dynamic Island style
        }
        try { wm.addView(container, params) } catch (e: Exception) { root = null }
    }

    private fun startAnimation() {
        if (animating) return
        animating = true
        val base = listOf(12, 22, 34, 22, 12)
        val runnable = object : Runnable {
            override fun run() {
                if (!animating) return
                tick++
                val density = root?.resources?.displayMetrics?.density ?: 2f
                barsRow?.let { row ->
                    for (i in 0 until row.childCount) {
                        val scale = 0.6f + 0.5f * kotlin.math.abs(kotlin.math.sin((tick + i * 2) * 0.7))
                        val lp = row.getChildAt(i).layoutParams
                        lp.height = (base[i] * scale * density).toInt()
                        row.getChildAt(i).layoutParams = lp
                    }
                }
                handler.postDelayed(this, 120)
            }
        }
        handler.post(runnable)
    }
}
