package com.ingetin.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ingetin.app.data.FinanceMonth
import com.ingetin.app.data.Spend
import com.ingetin.app.ui.theme.LocalPalette
import java.time.LocalDate

private sealed interface Line {
    data class Day(val date: LocalDate?, val total: Long) : Line
    data class Item(val spend: Spend) : Line
}

/**
 * The month's transactions in a bottom sheet, so the list opens under the thumb and closes with a
 * swipe down. Type chips switch the list in place; sort flips between newest and largest.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TransactionSheet(month: FinanceMonth, initial: SheetFilter, onDismiss: () -> Unit) {
    val p = LocalPalette.current
    val place = (initial as? SheetFilter.Place)?.name
    var type by remember(initial) { mutableStateOf((initial as? SheetFilter.Type)?.type) }
    var byAmount by remember { mutableStateOf(false) }

    val types = remember(month) {
        month.rows.groupBy { it.type }.mapValues { (_, r) -> r.sumOf { it.amount } }.toList().sortedByDescending { it.second }.map { it.first }
    }
    val rows = month.rows.filter { r ->
        (place == null || r.name.trim().equals(place, ignoreCase = true)) && (type == null || r.type == type)
    }
    val counted = rows.filterNot { it.type == FinanceMonth.TOP_UP }.sumOf { it.amount }
    val title = place ?: type ?: "Semua transaksi"
    val limit = type?.let { month.limits[it] }

    val lines: List<Line> = remember(rows, byAmount) {
        if (byAmount) rows.sortedByDescending { it.amount }.map { Line.Item(it) }
        else rows.groupBy { it.date }
            .toList()
            .sortedWith(compareByDescending<Pair<LocalDate?, List<Spend>>> { it.first != null }.thenByDescending { it.first })
            .flatMap { (d, list) ->
                listOf<Line>(Line.Day(d, list.filterNot { it.type == FinanceMonth.TOP_UP }.sumOf { it.amount })) + list.map { Line.Item(it) }
            }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(),
        containerColor = p.surface,
        contentColor = p.ink,
    ) {
        Column(Modifier.padding(horizontal = 20.dp)) {
            Text(Fmt.monthYear(month.month.atDay(1)), style = MaterialTheme.typography.bodyMedium, color = p.muted)
            Text(title, style = MaterialTheme.typography.titleLarge, color = p.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(Fmt.rupiah(counted), style = MaterialTheme.typography.headlineSmall, color = p.moneyText)
                Spacer(Modifier.width(8.dp))
                Text("${rows.size} transaksi", style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.padding(bottom = 3.dp))
            }
            if (limit != null) {
                val over = counted > limit
                Spacer(Modifier.height(8.dp))
                androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().height(8.dp)) {
                    val r = CornerRadius(size.height / 2)
                    drawRoundRect(p.line, size = size, cornerRadius = r)
                    val f = (counted.toFloat() / limit).coerceIn(0f, 1f)
                    drawRoundRect(if (over) p.rose else p.money, size = Size(maxOf(size.height, size.width * f), size.height), cornerRadius = r)
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    if (over) "Lewat ${Fmt.rupiah(counted - limit)} dari limit ${Fmt.rupiah(limit)}" else "Sisa ${Fmt.rupiah(limit - counted)} dari limit ${Fmt.rupiah(limit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (over) p.rose else p.muted,
                )
            }
        }
        Spacer(Modifier.height(12.dp))

        if (place == null) {
            LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") { Chip("Semua", type == null) { type = null } }
                items(types, key = { it }) { t -> Chip(t, type == t) { type = t } }
            }
            Spacer(Modifier.height(8.dp))
        }
        Row(Modifier.padding(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Terbaru", !byAmount, quiet = true) { byAmount = false }
            Chip("Terbesar", byAmount, quiet = true) { byAmount = true }
        }
        Spacer(Modifier.height(4.dp))

        LazyColumn(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 24.dp),
        ) {
            if (lines.isEmpty()) {
                item { Text("Tidak ada transaksi di sini.", style = MaterialTheme.typography.bodyMedium, color = p.muted, modifier = Modifier.padding(vertical = 24.dp)) }
            }
            items(lines.size) { i ->
                when (val line = lines[i]) {
                    is Line.Day -> Row(
                        Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp).semantics { heading() },
                        verticalAlignment = Alignment.Bottom,
                    ) {
                        Text(line.date?.let { Fmt.date(it) } ?: "Tanpa tanggal", style = MaterialTheme.typography.labelLarge, color = p.ink, modifier = Modifier.weight(1f))
                        Text(Fmt.rupiah(line.total), style = MaterialTheme.typography.labelMedium, color = p.muted)
                    }
                    is Line.Item -> SpendRow(line.spend, showType = type == null, showDate = byAmount)
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** What the sheet opens on. */
internal sealed interface SheetFilter {
    data object All : SheetFilter
    data class Type(val type: String) : SheetFilter
    data class Place(val name: String) : SheetFilter
}

@Composable
private fun SpendRow(s: Spend, showType: Boolean, showDate: Boolean) {
    val p = LocalPalette.current
    val topUp = s.type == FinanceMonth.TOP_UP
    val details = buildList {
        if (showType) add(if (topUp) "Top up, tidak dihitung" else s.type)
        if (s.qty != 1.0) add("${if (s.qty % 1.0 == 0.0) s.qty.toLong() else s.qty} × ${Fmt.rupiah(s.price)}")
        if (s.discount > 0) add("diskon ${Fmt.rupiah(s.discount)}")
        if (showDate) add(s.date?.let { Fmt.dayMonth(it) } ?: "tanpa tanggal")
    }
    Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(s.name, style = MaterialTheme.typography.bodyLarge, color = p.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (details.isNotEmpty()) {
                Text(details.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        Spacer(Modifier.width(12.dp))
        Text(Fmt.rupiah(s.amount), style = MaterialTheme.typography.titleSmall, color = if (topUp) p.muted else p.ink)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, quiet: Boolean = false, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    val face = when {
        selected && !quiet -> p.money
        selected -> p.money.copy(alpha = if (p.isDark) 0.22f else 0.12f)
        else -> Color.Transparent
    }
    Box(
        Modifier
            .clip(shape)
            .background(face)
            .then(if (selected) Modifier else Modifier.border(1.5.dp, p.line, shape))
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = when {
                selected && !quiet -> Color.White
                selected -> p.moneyText
                else -> p.ink
            },
            maxLines = 1,
        )
    }
}
