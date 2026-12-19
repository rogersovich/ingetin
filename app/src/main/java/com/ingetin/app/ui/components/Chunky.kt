package com.ingetin.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.material3.MaterialTheme
import com.ingetin.app.data.Category
import com.ingetin.app.ui.theme.LocalPalette

private val Lip = 4.dp

/**
 * Primary action with a darker lip under the face. Pressing sinks the face onto the lip:
 * the tactile signature of the app, used for primary actions only.
 */
@Composable
fun ChunkyButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    face: Color = LocalPalette.current.accent,
    lip: Color = LocalPalette.current.accentDeep,
    content: Color = LocalPalette.current.onAccent,
    fillWidth: Boolean = false,
    enabled: Boolean = true,
    leading: (@Composable RowScope.() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val sink by animateDpAsState(if (pressed && enabled) Lip else 0.dp, spring(stiffness = Spring.StiffnessHigh), label = "sink")
    val shape = RoundedCornerShape(16.dp)
    val faceColor = if (enabled) face else p.line
    val lipColor = if (enabled) lip else p.line.copy(alpha = 0.6f)

    Box(
        modifier.clickable(source, indication = null, enabled = enabled, role = Role.Button, onClick = onClick)
    ) {
        Box(Modifier.matchParentSize().padding(top = Lip).clip(shape).background(lipColor))
        Row(
            Modifier
                .padding(bottom = Lip)
                .offset(y = sink)
                .then(if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .heightIn(min = 52.dp)
                .clip(shape)
                .background(faceColor)
                .padding(horizontal = 22.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading?.invoke(this)
            Text(text, style = MaterialTheme.typography.labelLarge, color = if (enabled) content else p.muted)
        }
    }
}

/** Selectable chip. Selected state uses the accent with the same lip language, scaled down. */
@Composable
fun ChunkyChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: Int? = null,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val lipH = 3.dp
    val sink by animateDpAsState(if (pressed) lipH else 0.dp, spring(stiffness = Spring.StiffnessHigh), label = "chip")
    val face by animateColorAsState(if (selected) p.accent.copy(alpha = if (p.isDark) 0.22f else 0.12f) else p.surface, label = "chipFace")
    val edge by animateColorAsState(if (selected) p.accent else p.line, label = "chipEdge")
    val shape = RoundedCornerShape(12.dp)

    Box(modifier.clickable(source, indication = null, role = Role.Checkbox, onClick = onClick)) {
        Box(Modifier.matchParentSize().padding(top = lipH).clip(shape).background(edge))
        Row(
            Modifier
                .padding(bottom = lipH)
                .offset(y = sink)
                .clip(shape)
                .background(p.surface)
                .background(face)
                .border(1.5.dp, edge, shape)
                .heightIn(min = 44.dp)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) Image(painterResource(icon), null, Modifier.size(20.dp))
            Text(text, style = MaterialTheme.typography.labelMedium, color = if (selected) p.accentDeep.takeIf { !p.isDark } ?: p.accent else p.ink)
        }
    }
}

@Composable
fun CategoryTile(category: Category, size: Dp = 48.dp, modifier: Modifier = Modifier) {
    val tint = Color(category.tint)
    val alpha = if (LocalPalette.current.isDark) 0.20f else 0.13f
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(tint.copy(alpha = alpha)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(category.icon), contentDescription = category.label, modifier = Modifier.size(size * 0.56f))
    }
}
