package com.monixa.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** MONIXA design tokens — dark "glass" look, one accent family (sky -> violet). */
object MX {
    val BgTop = Color(0xFF05060A)
    val BgMid = Color(0xFF0A0F1E)
    val Sky = Color(0xFF7DD3FC)
    val Violet = Color(0xFFA78BFA)
    val VioletDeep = Color(0xFF5B3FD0)
    val Text = Color(0xEBFFFFFF)
    val TextDim = Color(0x99FFFFFF)
    val TextFaint = Color(0x61FFFFFF)
    val Danger = Color(0xFFFB7185)
    val Sheet = Color(0xFF0E1220)
}

@Composable
fun MonixaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = MX.Sky,
            secondary = MX.Violet,
            background = MX.BgTop,
            surface = MX.Sheet,
            onSurface = MX.Text,
            onBackground = MX.Text
        ),
        content = content
    )
}

/** Frosted-glass surface: soft white gradient fill + bright hairline border on top edge. */
fun Modifier.glass(shape: Shape, strong: Boolean = false): Modifier = this
    .clip(shape)
    .background(
        Brush.verticalGradient(
            listOf(
                Color.White.copy(alpha = if (strong) 0.15f else 0.09f),
                Color.White.copy(alpha = 0.04f)
            )
        )
    )
    .border(
        1.dp,
        Brush.verticalGradient(
            listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.05f))
        ),
        shape
    )

/** Soft aurora background: deep navy with two faint colour glows. */
@Composable
fun AuroraBackground(modifier: Modifier = Modifier.fillMaxSize()) {
    Canvas(modifier) {
        drawRect(Brush.verticalGradient(listOf(MX.BgTop, MX.BgMid, MX.BgTop)))
        val r1 = size.width * 0.75f
        val c1 = Offset(size.width * 0.12f, size.height * 0.20f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0x3329B6F6), Color.Transparent), center = c1, radius = r1),
            radius = r1, center = c1
        )
        val r2 = size.width * 0.85f
        val c2 = Offset(size.width * 0.95f, size.height * 0.78f)
        drawCircle(
            Brush.radialGradient(listOf(Color(0x33A78BFA), Color.Transparent), center = c2, radius = r2),
            radius = r2, center = c2
        )
    }
}

// ---------- tiny line icons (no icon library needed) ----------

@Composable
fun MicIcon(tint: Color, size: Dp = 22.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.09f
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.36f, h * 0.08f),
            size = Size(w * 0.28f, h * 0.50f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawArc(
            color = tint, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(w * 0.22f, h * 0.28f), size = Size(w * 0.56f, h * 0.46f),
            style = Stroke(sw, cap = StrokeCap.Round)
        )
        drawLine(tint, Offset(w * 0.5f, h * 0.74f), Offset(w * 0.5f, h * 0.92f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun SendIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.11f
        drawLine(tint, Offset(w * 0.5f, h * 0.84f), Offset(w * 0.5f, h * 0.18f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.24f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.5f, h * 0.18f), Offset(w * 0.76f, h * 0.44f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun SlidersIcon(tint: Color, size: Dp = 20.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.08f
        val knobs = listOf(0.34f, 0.66f, 0.44f)
        for (i in 0..2) {
            val y = h * (0.24f + 0.26f * i)
            drawLine(tint, Offset(w * 0.12f, y), Offset(w * 0.88f, y), strokeWidth = sw, cap = StrokeCap.Round)
            drawCircle(MX.BgMid, radius = w * 0.10f, center = Offset(w * knobs[i], y))
            drawCircle(tint, radius = w * 0.10f, center = Offset(w * knobs[i], y), style = Stroke(sw))
        }
    }
}

@Composable
fun CloseIcon(tint: Color, size: Dp = 16.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = w * 0.12f
        drawLine(tint, Offset(w * 0.22f, h * 0.22f), Offset(w * 0.78f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
        drawLine(tint, Offset(w * 0.78f, h * 0.22f), Offset(w * 0.22f, h * 0.78f), strokeWidth = sw, cap = StrokeCap.Round)
    }
}

@Composable
fun StopIcon(tint: Color, size: Dp = 18.dp) {
    Canvas(Modifier.size(size)) {
        val w = this.size.width
        drawRoundRect(
            color = tint,
            topLeft = Offset(w * 0.22f, w * 0.22f),
            size = Size(w * 0.56f, w * 0.56f),
            cornerRadius = CornerRadius(w * 0.10f, w * 0.10f)
        )
    }
}
