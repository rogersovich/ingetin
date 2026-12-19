package com.ingetin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ingetin.app.ui.theme.LocalPalette

enum class Tab { BILLS, MONEY }

/**
 * Two separate spaces behind a bottom bar, where the thumb already rests: Tagihan (warm, tangerine)
 * and Keuangan (cool, cobalt). Each space owns its own accent so the two never read as one screen.
 */
@Composable
fun AppShell(tab: Tab, onTab: (Tab) -> Unit, bills: @Composable () -> Unit, money: @Composable () -> Unit) {
    val p = LocalPalette.current
    // Back from Keuangan returns to Tagihan, the app's home space, instead of closing the app.
    BackHandler(enabled = tab == Tab.MONEY) { onTab(Tab.BILLS) }

    Column(Modifier.fillMaxSize().background(p.paper)) {
        AnimatedContent(
            targetState = tab,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
            label = "tab",
            modifier = Modifier.weight(1f),
        ) { t -> if (t == Tab.BILLS) bills() else money() }
        BottomBar(tab, onTab)
    }
}

@Composable
private fun BottomBar(tab: Tab, onTab: (Tab) -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().background(p.surface)) {
        Box(Modifier.fillMaxWidth().height(1.5.dp).background(p.line))
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            BarItem("Tagihan", tab == Tab.BILLS, p.accent, p.accentDeep, Modifier.weight(1f), { onTab(Tab.BILLS) }) { c -> billsGlyph(c) }
            BarItem("Keuangan", tab == Tab.MONEY, p.money, p.moneyText, Modifier.weight(1f), { onTab(Tab.MONEY) }) { c -> moneyGlyph(c) }
        }
    }
}

@Composable
private fun BarItem(
    label: String,
    selected: Boolean,
    accent: Color,
    accentText: Color,
    modifier: Modifier,
    onClick: () -> Unit,
    glyph: DrawScope.(Color) -> Unit,
) {
    val p = LocalPalette.current
    val tint by animateColorAsState(if (selected) (if (p.isDark) accent else accentText) else p.muted, tween(180), label = "tint")
    val pill by animateColorAsState(if (selected) accent.copy(alpha = if (p.isDark) 0.22f else 0.13f) else Color.Transparent, tween(180), label = "pill")
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.width(60.dp).height(32.dp).clip(RoundedCornerShape(12.dp)).background(pill), contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(22.dp)) { glyph(tint) }
        }
        Spacer(Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, color = tint)
    }
}

/**
 * A short paper-coloured fade over the bottom of scrolling content, so a list ends softly under a
 * pinned control instead of being sliced by a hard edge or showing through the gap around it.
 */
@Composable
fun EdgeFade(modifier: Modifier = Modifier, height: androidx.compose.ui.unit.Dp = 20.dp, solidFrom: Float = 1f) {
    val paper = LocalPalette.current.paper
    Box(
        modifier.fillMaxWidth().height(height).background(
            androidx.compose.ui.graphics.Brush.verticalGradient(0f to paper.copy(alpha = 0f), solidFrom to paper),
        ),
    )
}

/** Calendar sheet with a checked day: the same motif as the empty state, so the tab names its space. */
private fun DrawScope.billsGlyph(c: Color) {
    val s = 2.dp.toPx()
    val w = size.width
    val h = size.height
    drawRoundRect(c, Offset(w * 0.1f, h * 0.18f), Size(w * 0.8f, h * 0.72f), CornerRadius(w * 0.16f), style = Stroke(s))
    drawLine(c, Offset(w * 0.32f, h * 0.06f), Offset(w * 0.32f, h * 0.28f), s, StrokeCap.Round)
    drawLine(c, Offset(w * 0.68f, h * 0.06f), Offset(w * 0.68f, h * 0.28f), s, StrokeCap.Round)
    drawLine(c, Offset(w * 0.34f, h * 0.58f), Offset(w * 0.46f, h * 0.7f), s, StrokeCap.Round)
    drawLine(c, Offset(w * 0.46f, h * 0.7f), Offset(w * 0.68f, h * 0.46f), s, StrokeCap.Round)
}

/** Three bars on a baseline: Keuangan is where spending is read as charts. */
private fun DrawScope.moneyGlyph(c: Color) {
    val s = 2.dp.toPx()
    val w = size.width
    val h = size.height
    val bw = w * 0.17f
    listOf(0.16f to 0.5f, 0.415f to 0.25f, 0.67f to 0.62f).forEach { (x, top) ->
        drawRoundRect(c, Offset(w * x, h * top), Size(bw, h * (0.84f - top)), CornerRadius(bw / 2.5f))
    }
    drawLine(c, Offset(w * 0.06f, h * 0.92f), Offset(w * 0.94f, h * 0.92f), s, StrokeCap.Round)
}
