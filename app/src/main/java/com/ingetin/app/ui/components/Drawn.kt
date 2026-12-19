package com.ingetin.app.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.ingetin.app.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/** Draws a check whose visible length is [progress] (0..1). */
private fun DrawScope.check(progress: Float, color: Color, width: Float) {
    if (progress <= 0f) return
    val w = size.width
    val path = Path().apply {
        moveTo(w * 0.28f, w * 0.52f)
        lineTo(w * 0.44f, w * 0.67f)
        lineTo(w * 0.73f, w * 0.36f)
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val out = Path()
    measure.getSegment(0f, measure.length * progress, out, true)
    drawPath(out, color, style = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round))
}

/**
 * The celebration moment. Tap: ring fills mint, check draws, one burst of particles, haptic tick,
 * then [onDone] fires so the list can move the bill to its next date.
 */
@Composable
fun PayCheck(label: String, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val haptics = LocalHapticFeedback.current
    var paid by remember { mutableStateOf(false) }
    val fill = remember { Animatable(0f) }
    val draw = remember { Animatable(0f) }
    val burst = remember { Animatable(0f) }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.88f else 1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium), label = "pay")

    LaunchedEffect(paid) {
        if (!paid) return@LaunchedEffect
        haptics.performHapticFeedback(HapticFeedbackType.Confirm)
        fill.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
        kotlinx.coroutines.coroutineScope {
            launch { draw.animateTo(1f, tween(260, easing = LinearOutSlowInEasing)) }
            launch { burst.animateTo(1f, tween(520, easing = LinearOutSlowInEasing)) }
        }
        kotlinx.coroutines.delay(160)
        onDone()
    }

    Box(
        modifier
            .size(52.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .semantics { contentDescription = label }
            .clickable(source, indication = null, enabled = !paid, role = Role.Button) { paid = true },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(52.dp)) {
            val c = center
            val r = 17.dp.toPx()
            // particle burst, one shot
            if (burst.value in 0.01f..0.99f) {
                val t = burst.value
                val dist = r + 16.dp.toPx() * t
                val dot = 3.dp.toPx() * (1f - t)
                repeat(8) { i ->
                    val a = Math.toRadians(i * 45.0 + 22.5)
                    val col = if (i % 2 == 0) p.mint else p.accent
                    drawCircle(col, dot, Offset(c.x + cos(a).toFloat() * dist, c.y + sin(a).toFloat() * dist))
                }
            }
            // lip
            drawCircle(if (fill.value > 0f) p.mintDeep else p.line, r, Offset(c.x, c.y + 3.dp.toPx()))
            // face
            drawCircle(p.surface, r)
            drawCircle(p.mint, r * fill.value)
            if (fill.value < 1f) drawCircle(p.line, r - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
        }
        Canvas(Modifier.size(34.dp)) {
            if (draw.value > 0f) check(draw.value, Color.White, 3.2.dp.toPx())
            else check(1f, p.line, 3.dp.toPx())
        }
    }
}

/** Monthly progress: paid over due. Animates to its value whenever the numbers change. */
@Composable
fun ProgressRing(fraction: Float, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val v by animateFloatAsState(fraction.coerceIn(0f, 1f), spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessVeryLow), label = "ring")
    Canvas(modifier) {
        val stroke = 9.dp.toPx()
        val inset = stroke / 2
        val sz = Size(size.width - stroke, size.height - stroke)
        drawArc(p.line, 0f, 360f, false, Offset(inset, inset), sz, style = Stroke(stroke))
        if (v > 0f) drawArc(p.mint, -90f, 360f * v, false, Offset(inset, inset), sz, style = Stroke(stroke, cap = StrokeCap.Round))
    }
}

/** Empty-state illustration: a calendar sheet with one day checked. Scales in once. */
@Composable
fun CalendarIllustration(modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    val appear = remember { Animatable(0f) }
    val tick = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        appear.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessLow))
        tick.animateTo(1f, tween(380, easing = LinearOutSlowInEasing))
    }
    Canvas(modifier.graphicsLayer { scaleX = 0.85f + 0.15f * appear.value; scaleY = scaleX; alpha = appear.value }) {
        val w = size.width
        val h = size.height
        val cw = w * 0.74f
        val ch = h * 0.80f
        val left = (w - cw) / 2
        val top = h * 0.14f
        val rad = CornerRadius(w * 0.08f)
        // sheet lip + face
        drawRoundRect(p.line, Offset(left, top + w * 0.035f), Size(cw, ch), rad)
        drawRoundRect(p.surface, Offset(left, top), Size(cw, ch), rad)
        drawRoundRect(p.line, Offset(left, top), Size(cw, ch), rad, style = Stroke(w * 0.012f))
        // header band
        val band = ch * 0.22f
        drawRoundRect(p.accent, Offset(left, top), Size(cw, band), rad)
        drawRect(p.accent, Offset(left, top + band / 2), Size(cw, band / 2))
        // binder rings
        listOf(0.3f, 0.7f).forEach { fx ->
            val x = left + cw * fx
            drawRoundRect(p.ink, Offset(x - w * 0.025f, top - h * 0.06f), Size(w * 0.05f, h * 0.13f), CornerRadius(w * 0.025f))
        }
        // day grid 4 x 3
        val gridTop = top + band + ch * 0.09f
        val cols = 4
        val rows = 3
        val gap = cw * 0.05f
        val cell = (cw - gap * (cols + 1)) / cols
        val cellH = (ch - band - ch * 0.14f - gap * (rows - 1)) / rows
        for (rIdx in 0 until rows) for (cIdx in 0 until cols) {
            val x = left + gap + cIdx * (cell + gap)
            val y = gridTop + rIdx * (cellH + gap)
            val target = rIdx == 1 && cIdx == 2
            drawRoundRect(
                if (target) p.mint else p.line.copy(alpha = if (p.isDark) 0.9f else 0.7f),
                Offset(x, y), Size(cell, cellH), CornerRadius(cell * 0.25f),
            )
            if (target && tick.value > 0f) {
                val s = minOf(cell, cellH)
                val path = Path().apply {
                    moveTo(x + cell / 2 - s * 0.22f, y + cellH / 2 + s * 0.02f)
                    lineTo(x + cell / 2 - s * 0.05f, y + cellH / 2 + s * 0.18f)
                    lineTo(x + cell / 2 + s * 0.24f, y + cellH / 2 - s * 0.16f)
                }
                val m = PathMeasure().apply { setPath(path, false) }
                val seg = Path()
                m.getSegment(0f, m.length * tick.value, seg, true)
                drawPath(seg, Color.White, style = Stroke(s * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }
    }
}
