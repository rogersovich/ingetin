package com.ingetin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ingetin.app.data.Payment
import com.ingetin.app.ui.components.CalendarIllustration
import com.ingetin.app.ui.components.CategoryTile
import com.ingetin.app.ui.theme.LocalPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private data class MonthGroup(val month: LocalDate, val items: List<Payment>) {
    val total = items.sumOf { it.amount }
}

private fun Payment.paidDate(): LocalDate = Instant.ofEpochMilli(paidAt).atZone(ZoneId.systemDefault()).toLocalDate()

@Composable
fun HistoryScreen(
    history: List<Payment>,
    canUndo: (Payment) -> Boolean,
    onUndo: (Payment) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    BackHandler(onBack = onBack)
    var pending by remember { mutableStateOf<Payment?>(null) }

    val groups = remember(history) {
        history.groupBy { it.paidDate().withDayOfMonth(1) }
            .map { (m, list) -> MonthGroup(m, list) }
            .sortedByDescending { it.month }
    }

    Column(Modifier.fillMaxSize().background(p.paper)) {
        Row(
            Modifier.statusBarsPadding().padding(start = 8.dp, end = 20.dp, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(48.dp).clip(RoundedCornerShape(14.dp))
                    .clickable(role = Role.Button, onClick = onBack)
                    .semantics { contentDescription = "Kembali" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(Modifier.size(20.dp)) {
                    val s = 2.6.dp.toPx()
                    drawLine(p.ink, Offset(size.width * 0.65f, size.height * 0.15f), Offset(size.width * 0.3f, size.height * 0.5f), s, StrokeCap.Round)
                    drawLine(p.ink, Offset(size.width * 0.3f, size.height * 0.5f), Offset(size.width * 0.65f, size.height * 0.85f), s, StrokeCap.Round)
                }
            }
            Spacer(Modifier.width(4.dp))
            Text("Riwayat bayar", style = MaterialTheme.typography.titleLarge, color = p.ink)
        }

        if (groups.isEmpty()) {
            Column(
                Modifier.fillMaxWidth().padding(top = 48.dp, start = 32.dp, end = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CalendarIllustration(Modifier.size(150.dp))
                Spacer(Modifier.height(20.dp))
                Text("Belum ada riwayat", style = MaterialTheme.typography.titleLarge, color = p.ink)
                Spacer(Modifier.height(6.dp))
                Text(
                    "Tagihan yang kamu tandai lunas, atau yang terbayar otomatis, akan tercatat di sini.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.muted,
                    textAlign = TextAlign.Center,
                )
            }
            return@Column
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            items(groups, key = { it.month.toEpochDay() }) { g ->
                Column {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 4.dp).semantics { heading() },
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(Fmt.monthYear(g.month), style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
                        Text(
                            if (g.total > 0) Fmt.rupiah(g.total) else "${g.items.size} tagihan",
                            style = MaterialTheme.typography.titleSmall,
                            color = p.muted,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    val shape = RoundedCornerShape(20.dp)
                    Column(Modifier.fillMaxWidth().clip(shape).background(p.surface).border(1.5.dp, p.line, shape)) {
                        g.items.forEachIndexed { i, pay ->
                            if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 70.dp).height(1.dp).background(p.line))
                            PaymentRow(pay, undoable = canUndo(pay), onClick = { pending = pay })
                        }
                    }
                }
            }
            if (history.any(canUndo)) item(key = "foot") {
                Text(
                    "Ketuk pembayaran terakhir sebuah tagihan untuk membatalkan lunas kalau salah tekan.",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.muted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp),
                )
            }
        }
    }

    pending?.let { pay ->
        AlertDialog(
            onDismissRequest = { pending = null },
            containerColor = p.surface,
            title = { Text("Batalkan lunas?", style = MaterialTheme.typography.titleLarge) },
            text = {
                Text(
                    "\"${pay.title}\" kembali belum lunas dengan tanggal tagihan ${Fmt.date(pay.dueDate)}, dan pengingatnya aktif lagi.",
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            confirmButton = {
                TextButton(onClick = { onUndo(pay); pending = null }) {
                    Text("Batalkan lunas", color = p.rose, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) { Text("Tutup", style = MaterialTheme.typography.labelLarge) }
            },
        )
    }
}

@Composable
private fun PaymentRow(pay: Payment, undoable: Boolean, onClick: () -> Unit) {
    val p = LocalPalette.current
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (undoable) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CategoryTile(pay.category, size = 42.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(pay.title, style = MaterialTheme.typography.titleSmall, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            val paid = pay.paidDate()
            Text(
                if (paid == pay.dueDate) "Dibayar ${Fmt.date(paid)}" else "Dibayar ${Fmt.dayMonth(paid)} · tagihan ${Fmt.dayMonth(pay.dueDate)}",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            if (pay.amount > 0) Fmt.rupiah(pay.amount) else "-",
            style = MaterialTheme.typography.titleSmall,
            color = p.ink,
        )
    }
}
