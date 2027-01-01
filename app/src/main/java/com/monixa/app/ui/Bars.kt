package com.monixa.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.runtime.withFrameNanos
import kotlin.math.sin

enum class VoiceState { IDLE, LISTENING, THINKING, SPEAKING }

/** Reads path data in the M / L / C / Z syntax used by BrandShapes. */
fun parseSvgPath(d: String): Path {
    val p = Path()
    val t = d.trim().split(' ')
    var i = 0
    while (i < t.size) {
        when (t[i]) {
            "M" -> { p.moveTo(t[i + 1].toFloat(), t[i + 2].toFloat()); i += 3 }
            "L" -> { p.lineTo(t[i + 1].toFloat(), t[i + 2].toFloat()); i += 3 }
            "C" -> {
                p.cubicTo(
                    t[i + 1].toFloat(), t[i + 2].toFloat(),
                    t[i + 3].toFloat(), t[i + 4].toFloat(),
                    t[i + 5].toFloat(), t[i + 6].toFloat()
                )
                i += 7
            }
            "Z" -> { p.close(); i += 1 }
            else -> i += 1
        }
    }
    return p
}

private val logoPath: Path by lazy { parseSvgPath(BrandShapes.LOGO_PATH) }
private val barPaths: List<Path> by lazy { BrandShapes.BARS.map { parseSvgPath(it.d) } }

/** The MONIXA logo (menu button). Same artwork as the app icon. */
@Composable
fun MonixaLogo(modifier: Modifier = Modifier) {
    Canvas(modifier.aspectRatio(BrandShapes.LOGO_W / BrandShapes.LOGO_H)) {
        val k = size.width / BrandShapes.LOGO_W
        withTransform({ scale(k, k, pivot = Offset.Zero) }) {
            drawPath(
                logoPath,
                Brush.horizontalGradient(
                    listOf(MX.Sky, MX.Violet),
                    startX = 0f,
                    endX = BrandShapes.LOGO_W
                )
            )
        }
    }
}

/**
 * The voice animation: the MONIXA bar artwork (dot, bar, M, bar, dot), exact shapes.
 * Each piece moves on its own:
 * - IDLE      slow, gentle ripple
 * - LISTENING bars jump with your voice level
 * - THINKING  a wave travels left to right
 * - SPEAKING  lively, like a voice
 */
@Composable
fun MonixaBars(state: VoiceState, level: Float, modifier: Modifier = Modifier) {
    val currentState by rememberUpdatedState(state)
    var time by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var last = 0L
        while (true) {
            withFrameNanos { now ->
                if (last != 0L) {
                    val speed = when (currentState) {
                        VoiceState.IDLE -> 1.0f
                        VoiceState.LISTENING -> 2.4f
                        VoiceState.THINKING -> 1.7f
                        VoiceState.SPEAKING -> 2.8f
                    }
                    time += (now - last) / 1_000_000_000f * speed
                }
                last = now
            }
        }
    }

    val targetAmp = when (state) {
        VoiceState.IDLE -> 0.07f
        VoiceState.LISTENING -> 0.14f + 0.62f * level
        VoiceState.THINKING -> 0.32f
        VoiceState.SPEAKING -> 0.46f
    }
    val amp by animateFloatAsState(targetAmp, tween(220), label = "amp")

    // Extra vertical room so tall bars can grow without being cut off.
    val stretch = 1.4f
    Canvas(modifier.aspectRatio(BrandShapes.BARS_W / (BrandShapes.BARS_H * stretch))) {
        val k = size.width / BrandShapes.BARS_W
        val yOffset = (size.height - BrandShapes.BARS_H * k) / 2f
        val t = time

        withTransform({
            translate(0f, yOffset)
            scale(k, k, pivot = Offset.Zero)
        }) {
            // soft glow behind the artwork, a bit brighter when active
            val gc = Offset(BrandShapes.BARS_W / 2f, BrandShapes.BARS_H / 2f)
            val gr = BrandShapes.BARS_W * 0.62f
            drawCircle(
                Brush.radialGradient(
                    listOf(MX.Sky.copy(alpha = 0.10f + 0.30f * amp), Color.Transparent),
                    center = gc, radius = gr
                ),
                radius = gr, center = gc
            )

            val brush = Brush.horizontalGradient(
                listOf(MX.Sky, MX.Violet),
                startX = 0f,
                endX = BrandShapes.BARS_W
            )

            BrandShapes.BARS.forEachIndexed { i, piece ->
                val xNorm = piece.cx / BrandShapes.BARS_W
                val offset = when (state) {
                    VoiceState.THINKING -> xNorm * 6f
                    VoiceState.IDLE -> xNorm * 3f
                    else -> i * 1.3f
                }
                var wave = sin(t * 3f - offset)
                if (state == VoiceState.SPEAKING) {
                    wave = 0.6f * wave + 0.4f * sin(t * 5.3f + i * 1.7f)
                }
                var sx = 1f
                var sy = 1f
                when (i) {
                    0, 7 -> { // dots
                        val s = 1f + 0.55f * amp * wave
                        sx = s; sy = s
                    }
                    1, 6 -> { // tall bars
                        sy = (1f + 1.0f * amp * wave).coerceIn(0.45f, 1.42f)
                    }
                    2, 5 -> { // inner legs of the M
                        sy = (1f + 0.55f * amp * wave).coerceIn(0.6f, 1.3f)
                    }
                    else -> { // diagonals
                        val s = 1f + 0.16f * amp * wave
                        sx = s; sy = s
                    }
                }
                withTransform({ scale(sx, sy, pivot = Offset(piece.cx, piece.cy)) }) {
                    drawPath(barPaths[i], brush)
                }
            }
        }
    }
}
