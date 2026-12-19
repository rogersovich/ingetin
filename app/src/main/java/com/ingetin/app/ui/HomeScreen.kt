package com.ingetin.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ingetin.app.data.MonthStats
import com.ingetin.app.data.Reminder
import com.ingetin.app.data.Schedule
import com.ingetin.app.ui.components.CalendarIllustration
import com.ingetin.app.ui.components.CategoryTile
import com.ingetin.app.ui.components.ChunkyButton
import com.ingetin.app.ui.components.PayCheck
import com.ingetin.app.ui.components.ProgressRing
import com.ingetin.app.ui.theme.LocalPalette
import java.time.LocalDate

data class Perms(
    val notifications: Boolean = true,
    val exact: Boolean = true,
    val battery: Boolean = true,
    val batteryDismissed: Boolean = false,
)

class HomeActions(
    val add: () -> Unit,
    val history: () -> Unit,
    val open: (Long) -> Unit,
    val pay: (Long) -> Unit,
    val askNotifications: () -> Unit,
    val openExact: () -> Unit,
    val openBattery: () -> Unit,
    val dismissBattery: () -> Unit,
)

private sealed interface ListRow {
    val key: String
    data class Header(val title: String, val count: Int) : ListRow { override val key = "h-$title" }
    data class Item(val r: Reminder, val order: Int) : ListRow { override val key = "r-${r.id}" }
}

@Composable
fun HomeScreen(
    reminders: List<Reminder>,
    stats: MonthStats,
    perms: Perms,
    seen: MutableSet<Long>,
    actions: HomeActions,
) {
    val p = LocalPalette.current
    val today = LocalDate.now()

    val rows = remember(reminders, today) {
        val overdue = reminders.filter { it.dueDate < today }
        val soon = reminders.filter { it.dueDate >= today && it.dueDate <= today.plusDays(7) }
        val later = reminders.filter { it.dueDate > today.plusDays(7) }
        var n = 0
        buildList<ListRow> {
            if (overdue.isNotEmpty()) { add(ListRow.Header("Telat", overdue.size)); overdue.forEach { add(ListRow.Item(it, n++)) } }
            if (soon.isNotEmpty()) { add(ListRow.Header("7 hari ke depan", soon.size)); soon.forEach { add(ListRow.Item(it, n++)) } }
            if (later.isNotEmpty()) { add(ListRow.Header("Nanti", later.size)); later.forEach { add(ListRow.Item(it, n++)) } }
        }
    }

    Box(Modifier.fillMaxSize().background(p.paper)) {
        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "top") {
                Column(Modifier.statusBarsPadding().padding(top = 20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Ingetin", style = MaterialTheme.typography.headlineMedium, color = p.accent)
                            Text(Fmt.longDate(today), style = MaterialTheme.typography.bodyMedium, color = p.muted)
                        }
                        val pill = RoundedCornerShape(12.dp)
                        Text(
                            "Riwayat",
                            style = MaterialTheme.typography.labelMedium,
                            color = p.ink,
                            modifier = Modifier
                                .clip(pill)
                                .background(p.surface)
                                .border(1.5.dp, p.line, pill)
                                .clickable(role = Role.Button, onClick = actions.history)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        )
                    }
                    Spacer(Modifier.height(16.dp))
                    SummaryCard(stats, today)
                }
            }

            if (reminders.isNotEmpty()) {
                if (!perms.notifications) item(key = "p-notif") {
                    NoticeCard(
                        "Notifikasi masih mati",
                        "Tanpa izin notifikasi, Ingetin nggak bisa ngingetin tagihan.",
                        "Izinkan", actions.askNotifications, Modifier.animateItem(),
                    )
                }
                if (perms.notifications && !perms.exact) item(key = "p-exact") {
                    NoticeCard(
                        "Biar tepat waktu",
                        "Izinkan alarm tepat waktu. Tanpa ini, pengingat bisa telat beberapa menit.",
                        "Buka pengaturan", actions.openExact, Modifier.animateItem(),
                    )
                }
                if (perms.notifications && perms.exact && !perms.battery && !perms.batteryDismissed) item(key = "p-batt") {
                    NoticeCard(
                        "Optimasi baterai",
                        "Beberapa HP mematikan app di latar belakang. Keluarkan Ingetin dari optimasi baterai biar pengingat tetap muncul.",
                        "Buka pengaturan", actions.openBattery, Modifier.animateItem(), dismiss = actions.dismissBattery,
                    )
                }
            }

            if (reminders.isEmpty()) {
                item(key = "empty") { EmptyState(Modifier.animateItem()) }
            }

            items(rows, key = { it.key }) { row ->
                when (row) {
                    is ListRow.Header -> SectionHeader(row, Modifier.animateItem())
                    is ListRow.Item -> {
                        ReminderCard(
                            r = row.r,
                            today = today,
                            enter = row.r.id !in seen,
                            order = row.order,
                            onSeen = { seen += row.r.id },
                            onOpen = { actions.open(row.r.id) },
                            onPaid = { actions.pay(row.r.id) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = null,
                                placementSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessMediumLow),
                            ),
                        )
                    }
                }
            }
        }

        // Soft fade so cards scroll under the button instead of being cut.
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(140.dp)
                .background(Brush.verticalGradient(listOf(p.paper.copy(alpha = 0f), p.paper)))
        )
        // Paper behind the pinned button: the list fades out under it instead of showing through the gap.
        EdgeFade(Modifier.align(Alignment.BottomCenter), height = 108.dp, solidFrom = 0.3f)
        ChunkyButton(
            text = "Tambah pengingat",
            onClick = actions.add,
            fillWidth = true,
            modifier = Modifier.align(Alignment.BottomCenter).padding(horizontal = 20.dp, vertical = 16.dp),
            leading = { PlusIcon() },
        )
    }
}

@Composable
private fun PlusIcon() {
    val c = LocalPalette.current.onAccent
    Canvas(Modifier.size(18.dp)) {
        val s = 3.dp.toPx()
        drawLine(c, Offset(size.width / 2, s / 2), Offset(size.width / 2, size.height - s / 2), s, StrokeCap.Round)
        drawLine(c, Offset(s / 2, size.height / 2), Offset(size.width - s / 2, size.height / 2), s, StrokeCap.Round)
    }
}

@Composable
private fun SummaryCard(stats: MonthStats, today: LocalDate) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(p.surface).border(1.5.dp, p.line, shape).padding(18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(84.dp), contentAlignment = Alignment.Center) {
            val frac = if (stats.dueCount == 0) 0f else stats.paidCount.toFloat() / stats.dueCount
            ProgressRing(frac, Modifier.size(84.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${stats.paidCount}/${stats.dueCount}", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Text("lunas", style = MaterialTheme.typography.labelSmall, color = p.muted)
            }
        }
        Spacer(Modifier.width(18.dp))
        Column(Modifier.weight(1f)) {
            Text("Tagihan ${Fmt.month(today)}", style = MaterialTheme.typography.labelMedium, color = p.muted)
            Spacer(Modifier.height(2.dp))
            when {
                stats.dueCount == 0 -> Text("Belum ada tagihan bulan ini", style = MaterialTheme.typography.titleMedium, color = p.ink)
                stats.unpaidAmount > 0 -> {
                    Text(Fmt.rupiah(stats.unpaidAmount), style = MaterialTheme.typography.headlineSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("belum dibayar", style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
                stats.paidCount >= stats.dueCount -> {
                    Text("Semua beres", style = MaterialTheme.typography.headlineSmall, color = p.mintDeep.takeIf { !p.isDark } ?: p.mint)
                    if (stats.paidAmount > 0) Text("${Fmt.rupiah(stats.paidAmount)} sudah dibayar", style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
                else -> {
                    Text("${stats.dueCount - stats.paidCount} belum lunas", style = MaterialTheme.typography.headlineSmall, color = p.ink)
                    Text("nominal belum diisi", style = MaterialTheme.typography.bodySmall, color = p.muted)
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(h: ListRow.Header, modifier: Modifier) {
    val p = LocalPalette.current
    Row(modifier.padding(top = 14.dp, start = 4.dp).semantics { heading() }, verticalAlignment = Alignment.CenterVertically) {
        Text(h.title, style = MaterialTheme.typography.titleMedium, color = if (h.title == "Telat") p.rose else p.ink)
        Spacer(Modifier.width(8.dp))
        Text("${h.count}", style = MaterialTheme.typography.labelMedium, color = p.muted)
    }
}

@Composable
private fun ReminderCard(
    r: Reminder,
    today: LocalDate,
    enter: Boolean,
    order: Int,
    onSeen: () -> Unit,
    onOpen: () -> Unit,
    onPaid: () -> Unit,
    modifier: Modifier,
) {
    val p = LocalPalette.current
    val days = Schedule.daysUntil(r, today)
    val overdue = days < 0
    val shape = RoundedCornerShape(20.dp)

    // Rise in once per session, staggered by position.
    val rise = remember { Animatable(if (enter) 0f else 1f) }
    LaunchedEffect(Unit) {
        if (enter) {
            kotlinx.coroutines.delay(60L * order.coerceAtMost(6))
            rise.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
        onSeen()
    }
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val press by animateFloatAsState(if (pressed) 0.98f else 1f, spring(stiffness = Spring.StiffnessHigh), label = "card")

    Row(
        modifier
            .graphicsLayer {
                alpha = rise.value
                translationY = (1f - rise.value) * 24.dp.toPx()
                scaleX = press; scaleY = press
            }
            .fillMaxWidth()
            .clip(shape)
            .background(if (overdue) p.roseSoft else p.surface)
            .border(1.5.dp, if (overdue) p.rose.copy(alpha = 0.35f) else p.line, shape)
            .clickable(source, indication = null, onClick = onOpen)
            .padding(start = 14.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryTile(r.category)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(r.title, style = MaterialTheme.typography.titleMedium, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                if (r.autoPay) "Terpotong ${Fmt.relative(days).lowercase()} · ${Fmt.date(r.dueDate)}"
                else "${Fmt.relative(days)} · ${Fmt.date(r.dueDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = when {
                    overdue -> p.rose
                    days == 0L -> p.accentDeep.takeIf { !p.isDark } ?: p.accent
                    else -> p.muted
                },
                maxLines = 1,
            )
            if (r.amount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(Fmt.rupiah(r.amount), style = MaterialTheme.typography.titleSmall, color = p.ink)
            }
        }
        if (r.autoPay) {
            // Nothing to press: it settles itself on the date.
            Text(
                "Otomatis",
                style = MaterialTheme.typography.labelSmall,
                color = p.muted,
                modifier = Modifier.padding(horizontal = 10.dp),
            )
        } else {
            // Keyed by due date: after paying a repeating bill the check resets for the next period.
            key(r.dueDate) {
                PayCheck(label = "Tandai ${r.title} lunas", onDone = onPaid)
            }
        }
    }
}

@Composable
private fun NoticeCard(
    title: String,
    body: String,
    action: String,
    onAction: () -> Unit,
    modifier: Modifier,
    dismiss: (() -> Unit)? = null,
) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(p.surface).border(1.5.dp, p.accent.copy(alpha = 0.45f), shape).padding(18.dp)
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink)
        Spacer(Modifier.height(4.dp))
        Text(body, style = MaterialTheme.typography.bodyMedium, color = p.muted)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            ChunkyButton(action, onAction)
            if (dismiss != null) {
                Spacer(Modifier.width(8.dp))
                Text(
                    "Nanti saja",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.muted,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable(onClick = dismiss).padding(horizontal = 14.dp, vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun EmptyState(modifier: Modifier) {
    val p = LocalPalette.current
    Column(modifier.fillMaxWidth().padding(top = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        CalendarIllustration(Modifier.size(168.dp))
        Spacer(Modifier.height(20.dp))
        Text("Belum ada pengingat", style = MaterialTheme.typography.titleLarge, color = p.ink)
        Spacer(Modifier.height(6.dp))
        Text(
            "Tambahkan tagihan pertamamu, misalnya listrik atau wifi. Ingetin akan kasih tahu sebelum jatuh tempo.",
            style = MaterialTheme.typography.bodyMedium,
            color = p.muted,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 12.dp),
        )
    }
}
