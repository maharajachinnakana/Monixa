package com.monixa.app.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import kotlin.math.sin

enum class VoiceState { IDLE, LISTENING, THINKING, SPEAKING }

/**
 * The MONIXA orb — one glass sphere that reacts to state:
 * IDLE breathes slowly, LISTENING grows with your voice level and sends ripples,
 * THINKING shows a turning light arc, SPEAKING pulses like a voice.
 */
@Composable
fun MonixaOrb(state: VoiceState, level: Float, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "orb")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "phase"
    )
    val breath by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "breath"
    )
    val smoothLevel by animateFloatAsState(targetValue = level, animationSpec = tween(120), label = "level")

    Canvas(modifier) {
        val c = center
        val base = size.minDimension * 0.27f
        val twoPi = 6.2831855f
        val scale = when (state) {
            VoiceState.IDLE -> 0.96f + 0.06f * breath
            VoiceState.LISTENING -> 1.0f + 0.24f * smoothLevel + 0.03f * breath
            VoiceState.THINKING -> 0.95f + 0.04f * breath
            VoiceState.SPEAKING ->
                1.0f + 0.10f * abs(sin(phase * twoPi * 2f)) + 0.06f * abs(sin(phase * twoPi * 3f + 1f))
        }
        val r = base * scale

        // outer glow
        val glowR = r * 2.7f
        drawCircle(
            Brush.radialGradient(
                listOf(MX.Sky.copy(alpha = 0.32f), MX.Violet.copy(alpha = 0.12f), Color.Transparent),
                center = c, radius = glowR
            ),
            radius = glowR, center = c
        )

        // ripples while listening
        if (state == VoiceState.LISTENING) {
            for (i in 0..2) {
                val p = (phase + i / 3f) % 1f
                drawCircle(
                    color = MX.Sky.copy(alpha = (1f - p) * 0.35f),
                    radius = r * (1.1f + p * 1.3f),
                    center = c,
                    style = Stroke(1.5.dp.toPx())
                )
            }
        }

        // glass core
        val light = Offset(c.x - r * 0.28f, c.y - r * 0.34f)
        drawCircle(
            Brush.radialGradient(
                listOf(
                    Color.White.copy(alpha = 0.95f),
                    MX.Sky.copy(alpha = 0.85f),
                    MX.Violet.copy(alpha = 0.80f),
                    MX.VioletDeep.copy(alpha = 0.90f)
                ),
                center = light, radius = r * 1.45f
            ),
            radius = r, center = c
        )
        // glass rim highlight
        drawCircle(
            Brush.verticalGradient(
                listOf(Color.White.copy(alpha = 0.7f), Color.Transparent),
                startY = c.y - r, endY = c.y + r
            ),
            radius = r, center = c, style = Stroke(1.5.dp.toPx())
        )

        // thinking arc
        if (state == VoiceState.THINKING) {
            val ar = r * 1.35f
            rotate(degrees = phase * 360f, pivot = c) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0f to Color.Transparent,
                        0.75f to Color.White.copy(alpha = 0.9f),
                        1f to Color.Transparent,
                        center = c
                    ),
                    startAngle = 0f, sweepAngle = 270f, useCenter = false,
                    topLeft = Offset(c.x - ar, c.y - ar), size = Size(ar * 2f, ar * 2f),
                    style = Stroke(3.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }
    }
}
