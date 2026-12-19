package com.ingetin.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.drawText
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.unit.dp
import com.ingetin.app.data.FinanceMonth
import com.ingetin.app.data.FinanceRepo
import com.ingetin.app.data.FinanceState
import com.ingetin.app.ui.components.ChunkyButton
import com.ingetin.app.ui.theme.LocalPalette
import kotlinx.coroutines.launch
import java.time.YearMonth
import kotlin.math.abs

private const val STALE_MS = 60 * 60 * 1000L

/** Keuangan space: a read-only view of the user's monthly spending sheet. */
@Composable
fun FinanceScreen() {
    val state by FinanceRepo.state.collectAsState()
    val scope = rememberCoroutineScope()
    val refresh: () -> Unit = { scope.launch { FinanceRepo.refresh() } }

    LaunchedEffect(state.connected) {
        if (state.connected && System.currentTimeMillis() - state.syncedAt > STALE_MS) FinanceRepo.refresh()
    }

    when {
        !state.connected -> ConnectScreen(state)
        state.months.isEmpty() -> NoData(state, refresh)
        else -> Overview(state, refresh)
    }
}

@Composable
private fun SpaceHeader(subtitle: String?, alert: String? = null, trailing: @Composable () -> Unit = {}) {
    val p = LocalPalette.current
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(start = 20.dp, end = 8.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Keuangan", style = MaterialTheme.typography.headlineMedium, color = p.moneyText)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = p.muted) }
            // Sync failures live in the header, always on screen, not as a list item that can sit above the scroll.
            alert?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = p.rose) }
        }
        trailing()
    }
}

// ---------------------------------------------------------------- connect / empty / error

@Composable
private fun ConnectScreen(state: FinanceState) {
    val p = LocalPalette.current
    val scope = rememberCoroutineScope()
    var url by rememberSaveable { mutableStateOf("") }
    var key by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(Modifier.fillMaxSize().background(p.paper).imePadding()) {
        SpaceHeader("Belum terhubung ke Google Sheets")
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)) {
            Text(
                "Ingetin cuma membaca sheet bulanan kamu, tidak pernah mengubahnya. Datanya disimpan di HP ini.",
                style = MaterialTheme.typography.bodyMedium,
                color = p.ink,
            )
            Spacer(Modifier.height(20.dp))
            listOf(
                "Di spreadsheet, buka Extensions, lalu Apps Script. Tempel skrip Ingetin dan simpan.",
                "Jalankan fungsi buatKunci sekali. Salin kunci dari log.",
                "Deploy sebagai Web app. Execute as: Me, Who has access: Anyone. Salin URL yang berakhiran /exec.",
            ).forEachIndexed { i, step ->
                Row(Modifier.padding(bottom = 14.dp)) {
                    Text("${i + 1}", style = MaterialTheme.typography.titleMedium, color = p.moneyText, modifier = Modifier.width(24.dp))
                    Text(step, style = MaterialTheme.typography.bodyMedium, color = p.ink)
                }
            }
            Spacer(Modifier.height(6.dp))
            Field("URL Web App", url, { url = it; error = null }, "https://script.google.com/macros/s/…/exec", KeyboardType.Uri)
            Spacer(Modifier.height(12.dp))
            Field("Kunci", key, { key = it; error = null }, "Tempel kunci dari log", KeyboardType.Ascii)
            error?.let {
                Spacer(Modifier.height(10.dp))
                Text(it, style = MaterialTheme.typography.bodyMedium, color = p.rose)
            }
            Spacer(Modifier.height(16.dp))
        }
        // The one action of this screen sits where the thumb is.
        ChunkyButton(
            text = if (state.loading) "Menghubungkan…" else "Hubungkan",
            onClick = { scope.launch { error = FinanceRepo.connect(url, key) } },
            enabled = !state.loading && url.isNotBlank() && key.isNotBlank(),
            fillWidth = true,
            face = p.money,
            lip = p.moneyDeep,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, hint: String, type: KeyboardType) {
    val p = LocalPalette.current
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        placeholder = { Text(hint, color = p.muted, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = type, autoCorrectEnabled = false),
        shape = RoundedCornerShape(12.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = p.money,
            unfocusedBorderColor = p.line,
            focusedLabelColor = p.moneyText,
            unfocusedLabelColor = p.muted,
            cursorColor = p.money,
            focusedContainerColor = p.surface,
            unfocusedContainerColor = p.surface,
            focusedTextColor = p.ink,
            unfocusedTextColor = p.ink,
        ),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun NoData(state: FinanceState, refresh: () -> Unit) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxSize().background(p.paper)) {
        SpaceHeader(null)
        Column(Modifier.weight(1f).padding(horizontal = 20.dp), verticalArrangement = Arrangement.Center) {
            when {
                state.loading -> {
                    CircularProgressIndicator(color = p.money, strokeWidth = 3.dp, modifier = Modifier.size(32.dp))
                    Spacer(Modifier.height(16.dp))
                    Text("Mengambil data dari Google Sheets…", style = MaterialTheme.typography.titleMedium, color = p.ink)
                }
                state.error != null -> {
                    Text("Gagal mengambil data", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(state.error, style = MaterialTheme.typography.bodyMedium, color = p.rose)
                }
                else -> {
                    Text("Belum ada sheet bulanan yang terbaca", style = MaterialTheme.typography.titleLarge, color = p.ink)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Tiap sheet bulanan butuh kolom Nama dan Harga di baris pertama, dan nama sheet berisi bulan dan tahun, misalnya \"Okt 2026\".",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.muted,
                    )
                }
            }
        }
        if (!state.loading) {
            ChunkyButton(
                text = "Ambil ulang data",
                onClick = refresh,
                fillWidth = true,
                face = p.money,
                lip = p.moneyDeep,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

// ---------------------------------------------------------------- overview

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Overview(state: FinanceState, refresh: () -> Unit) {
    val p = LocalPalette.current
    val months = state.months
    var selected by rememberSaveable { mutableStateOf<String?>(null) }
    val current = months.firstOrNull { it.month.toString() == selected } ?: months.last()
    val index = months.indexOf(current)
    val previous = months.getOrNull(index - 1)
    val average = months.map { it.total }.average().toLong()
    var sheet by remember { mutableStateOf<SheetFilter?>(null) }
    val pull = rememberPullToRefreshState()

    Column(Modifier.fillMaxSize().background(p.paper)) {
        SpaceHeader(syncLabel(state), alert = state.error?.let { "$it. Yang tampil data terakhir." }) {
            if (state.loading) {
                CircularProgressIndicator(Modifier.padding(14.dp).size(20.dp), color = p.money, strokeWidth = 2.5.dp)
            } else {
                TextButton(onClick = refresh) { Text("Perbarui", color = p.moneyText, style = MaterialTheme.typography.labelLarge) }
            }
        }

        PullToRefreshBox(
            isRefreshing = state.loading,
            onRefresh = refresh,
            state = pull,
            modifier = Modifier.weight(1f),
            indicator = {
                PullToRefreshDefaults.Indicator(
                    state = pull,
                    isRefreshing = state.loading,
                    modifier = Modifier.align(Alignment.TopCenter),
                    containerColor = p.surface,
                    color = p.money,
                )
            },
        ) {
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "hero") { Hero(current, previous, average) }
                item(key = "trend") {
                    Card {
                        Text("Pengeluaran 12 bulan", style = MaterialTheme.typography.titleMedium, color = LocalPalette.current.ink)
                        Text("Ketuk batang untuk lihat bulannya", style = MaterialTheme.typography.bodySmall, color = LocalPalette.current.muted)
                        Spacer(Modifier.height(12.dp))
                        TrendChart(months, current.month, average) { selected = it.toString() }
                    }
                }
                item(key = "types") {
                    Card(padded = false) {
                        TypeBreakdown(current, open = { sheet = SheetFilter.Type(it) }, openAll = { sheet = SheetFilter.All })
                    }
                }
                item(key = "places") { Card(padded = false) { TopPlaces(current) { sheet = SheetFilter.Place(it) } } }
                val dated = current.rows.count { it.date != null }
                if (dated * 2 >= current.rows.size && dated > 0) {
                    item(key = "daily") { Card { DailyChart(current) } }
                }
            }
            EdgeFade(Modifier.align(Alignment.BottomCenter))
        }

        MonthStrip(months, current.month) { selected = it.toString() }
    }

    sheet?.let { f -> TransactionSheet(current, f, onDismiss = { sheet = null }) }
}

private fun syncLabel(state: FinanceState): String? {
    if (state.syncedAt <= 0) return null
    val at = java.time.Instant.ofEpochMilli(state.syncedAt).atZone(java.time.ZoneId.systemDefault())
    return "Sinkron ${Fmt.dayMonth(at.toLocalDate())}, ${Fmt.time(at.hour * 60 + at.minute)}"
}

/**
 * Every month in one row, pinned above the tab bar: jumping five months back is one tap, not five.
 * The selected month scrolls to the middle.
 */
@Composable
private fun MonthStrip(months: List<FinanceMonth>, selected: YearMonth, onSelect: (YearMonth) -> Unit) {
    val p = LocalPalette.current
    val list = rememberLazyListState(initialFirstVisibleItemIndex = maxOf(0, months.size - 1))
    val index = months.indexOfFirst { it.month == selected }
    val density = LocalDensity.current
    LaunchedEffect(index, list.layoutInfo.viewportSize.width) {
        val viewport = list.layoutInfo.viewportSize.width
        if (index < 0 || viewport == 0) return@LaunchedEffect
        val item = with(density) { 60.dp.roundToPx() }
        list.animateScrollToItem(index, -(viewport - item) / 2)
    }
    LazyRow(
        state = list,
        modifier = Modifier.fillMaxWidth().background(p.paper),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        itemsIndexed(months, key = { _, m -> m.month.toString() }) { i, m ->
            val isSel = m.month == selected
            val newYear = i == 0 || months[i - 1].month.year != m.month.year
            val name = Fmt.month(m.month.atDay(1))
            Column(
                Modifier
                    .width(56.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isSel) p.money else Color.Transparent)
                    .selectable(selected = isSel, role = Role.Tab) { onSelect(m.month) }
                    .semantics { contentDescription = "$name ${m.month.year}" }
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    name.take(3),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSel) Color.White else p.ink,
                )
                Text(
                    if (newYear || isSel) "${m.month.year}" else "'${m.month.year % 100}",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSel) Color.White else p.muted,
                    fontWeight = if (newYear) FontWeight.Bold else FontWeight.Normal,
                )
            }
        }
    }
}

@Composable
private fun Card(padded: Boolean = true, content: @Composable () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(p.surface).border(1.5.dp, p.line, shape)
            .then(if (padded) Modifier.padding(18.dp) else Modifier.padding(vertical = 8.dp)),
    ) { content() }
}

@Composable
private fun SectionTitle(title: String, aside: String? = null, modifier: Modifier = Modifier) {
    val p = LocalPalette.current
    Row(modifier, verticalAlignment = Alignment.Bottom) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.weight(1f))
        aside?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = p.muted) }
    }
}

@Composable
private fun Hero(m: FinanceMonth, previous: FinanceMonth?, average: Long) {
    val p = LocalPalette.current
    Column(Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 4.dp)) {
        Text("Pengeluaran ${Fmt.monthYear(m.month.atDay(1))}", style = MaterialTheme.typography.bodyMedium, color = p.muted)
        Text(Fmt.rupiah(m.total), style = MaterialTheme.typography.displaySmall, color = p.ink)
        Spacer(Modifier.height(4.dp))
        if (previous != null && previous.total > 0) {
            val diff = m.total - previous.total
            val prevName = Fmt.month(previous.month.atDay(1))
            val text = when {
                abs(diff) < 1_000 -> "Sama dengan $prevName"
                diff < 0 -> "${Fmt.short(-diff)} lebih hemat dari $prevName"
                else -> "${Fmt.short(diff)} lebih boros dari $prevName"
            }
            Text(text, style = MaterialTheme.typography.titleSmall, color = if (diff <= 0) p.moneyText else p.rose)
        }
        Text(
            "${m.rows.size} transaksi · ${if (m.total <= average) "di bawah" else "di atas"} rata-rata ${Fmt.short(average)}",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
    }
}

/**
 * Twelve bars around the selected month. Only two values are written on the plot: the selected month
 * and the highest month, so the numbers can be read on a phone without crowding. The dashed line is the
 * all-time average, labelled on the side away from the selected bar. Tapping a bar opens that month.
 */
@Composable
private fun TrendChart(months: List<FinanceMonth>, selected: YearMonth, average: Long, onSelect: (YearMonth) -> Unit) {
    val p = LocalPalette.current
    val selIndex = months.indexOfFirst { it.month == selected }
    val end = (maxOf(selIndex + 6, 11)).coerceAtMost(months.lastIndex) + 1
    val shown = months.subList(maxOf(0, end - 12), end)
    val max = (shown.maxOfOrNull { it.total } ?: 1L).coerceAtLeast(maxOf(1L, average)).toFloat()
    val peak = shown.indices.maxByOrNull { shown[it].total } ?: -1
    val sel = shown.indexOfFirst { it.month == selected }
    val rest = p.muted.copy(alpha = 0.32f)
    val measurer = rememberTextMeasurer()
    val small = MaterialTheme.typography.labelSmall
    val summary = shown.joinToString(", ") { "${Fmt.monthYear(it.month.atDay(1))} ${Fmt.short(it.total)}" }

    Canvas(
        Modifier.fillMaxWidth().height(176.dp).pointerInput(shown) {
            // A tap only when the finger did not travel: a pull-to-refresh that starts on the chart must not change month.
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                if ((up.position - down.position).getDistance() > viewConfiguration.touchSlop) return@awaitEachGesture
                val i = (up.position.x / (size.width / shown.size)).toInt().coerceIn(0, shown.lastIndex)
                onSelect(shown[i].month)
            }
        }.semantics { contentDescription = "Pengeluaran per bulan, rata-rata ${Fmt.short(average)}: $summary" },
    ) {
        val top = 24.dp.toPx()
        val plotH = size.height - top
        val slot = size.width / shown.size
        val barW = slot * 0.6f
        val r = minOf(6.dp.toPx(), barW / 2)
        fun barTop(total: Long) = size.height - maxOf(3.dp.toPx(), (total / max) * plotH)

        shown.forEachIndexed { i, m ->
            val x = i * slot + (slot - barW) / 2
            val y = barTop(m.total)
            // Rounded at the data end only; the base sits flat on the baseline.
            val path = Path().apply {
                addRoundRect(
                    RoundRect(
                        left = x, top = y, right = x + barW, bottom = size.height,
                        topLeftCornerRadius = CornerRadius(r), topRightCornerRadius = CornerRadius(r),
                    ),
                )
            }
            drawPath(path, if (i == sel) p.money else rest)
        }

        fun label(i: Int, color: Color, bold: Boolean) {
            val t = measurer.measure(
                Fmt.short(shown[i].total),
                small.copy(color = color, fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium),
            )
            val pad = 4.dp.toPx()
            val cx = i * slot + slot / 2
            val x = (cx - t.size.width / 2).coerceIn(pad, size.width - t.size.width - pad)
            val y = barTop(shown[i].total) - t.size.height - 4.dp.toPx()
            drawRoundRect(p.surface, Offset(x - pad, y), Size(t.size.width + pad * 2, t.size.height.toFloat()), CornerRadius(pad))
            drawText(t, topLeft = Offset(x, y))
        }

        val y = size.height - (average / max) * plotH
        drawLine(
            p.muted, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
        )
        // Value labels sit on top of the line, each on a surface chip, so a dash never runs through a number.
        if (peak >= 0 && peak != sel) label(peak, p.muted, bold = false)
        if (sel >= 0) label(sel, p.ink, bold = true)
    }
    Spacer(Modifier.height(8.dp))
    Row(Modifier.fillMaxWidth()) {
        shown.forEachIndexed { i, m ->
            val isSel = m.month == selected
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    Fmt.month(m.month.atDay(1)).take(3),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isSel) p.moneyText else p.muted,
                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.Normal,
                    maxLines = 1,
                )
                // The year is written where it changes, so a 12-month window that crosses January stays readable.
                if (i == 0 || m.month.monthValue == 1) {
                    Text("'" + (m.month.year % 100).toString().padStart(2, '0'), style = MaterialTheme.typography.labelSmall, color = p.muted, maxLines = 1)
                }
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    // Key for the dashed line, drawn with the same dash so the two are matched at a glance.
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(width = 17.dp, height = 8.dp)) {
            drawLine(
                p.muted, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx())),
            )
        }
        Spacer(Modifier.width(8.dp))
        Text("Rata-rata ${Fmt.short(average)} per bulan", style = MaterialTheme.typography.bodySmall, color = p.muted)
    }
}

/** Small chevron that marks a row as opening something. */
@Composable
private fun Chevron() {
    val c = LocalPalette.current.muted
    Canvas(Modifier.size(14.dp)) {
        val s = 2.dp.toPx()
        drawLine(c, Offset(size.width * 0.35f, size.height * 0.18f), Offset(size.width * 0.7f, size.height * 0.5f), s, StrokeCap.Round)
        drawLine(c, Offset(size.width * 0.7f, size.height * 0.5f), Offset(size.width * 0.35f, size.height * 0.82f), s, StrokeCap.Round)
    }
}

@Composable
private fun TypeBreakdown(m: FinanceMonth, open: (String) -> Unit, openAll: () -> Unit) {
    val p = LocalPalette.current
    val byType = m.rows.groupBy { it.type }.mapValues { (_, r) -> r.sumOf { it.amount } to r.size }
    val counted = byType.filterKeys { it != FinanceMonth.TOP_UP }.toList().sortedByDescending { it.second.first }
    val over = counted.count { (type, v) -> m.limits[type]?.let { v.first > it } == true }

    SectionTitle(
        "Per tipe",
        when {
            over > 0 -> "$over lewat limit"
            m.limits.isNotEmpty() -> "semua dalam limit"
            else -> null
        },
        Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 2.dp),
    )
    counted.forEach { (type, v) ->
        val (amount, count) = v
        val limit = m.limits[type]
        val ratio = if (limit != null && limit > 0) amount.toFloat() / limit else if (m.total > 0) amount.toFloat() / m.total else 0f
        val overLimit = limit != null && ratio > 1f
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open(type) }.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(type, style = MaterialTheme.typography.titleSmall, color = p.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(Fmt.rupiah(amount), style = MaterialTheme.typography.titleSmall, color = if (overLimit) p.rose else p.ink)
                }
                Spacer(Modifier.height(6.dp))
                Bar(ratio.coerceIn(0f, 1f), if (limit == null) p.muted.copy(alpha = 0.5f) else if (overLimit) p.rose else p.money)
                Spacer(Modifier.height(4.dp))
                Text(
                    when {
                        limit == null -> "$count transaksi · ${(ratio * 100).toInt()}% dari total"
                        overLimit -> "$count transaksi · lewat ${Fmt.short(amount - limit)} dari limit ${Fmt.short(limit)}"
                        else -> "$count transaksi · sisa ${Fmt.short(limit - amount)} dari ${Fmt.short(limit)}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overLimit) p.rose else p.muted,
                )
            }
            Spacer(Modifier.width(10.dp))
            Chevron()
        }
    }
    byType[FinanceMonth.TOP_UP]?.let { (amount, count) ->
        Text(
            "Top up ${Fmt.rupiah(amount)} ($count×) tidak dihitung ke total",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
        )
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(p.line))
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = openAll).padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Lihat semua ${m.rows.size} transaksi", style = MaterialTheme.typography.titleSmall, color = p.moneyText, modifier = Modifier.weight(1f))
        Chevron()
    }
}

@Composable
private fun Bar(fraction: Float, color: Color) {
    val track = LocalPalette.current.line
    Canvas(Modifier.fillMaxWidth().height(8.dp)) {
        val r = CornerRadius(size.height / 2)
        drawRoundRect(track, size = size, cornerRadius = r)
        if (fraction > 0f) drawRoundRect(color, size = Size(maxOf(size.height, size.width * fraction), size.height), cornerRadius = r)
    }
}

@Composable
private fun TopPlaces(m: FinanceMonth, open: (String) -> Unit) {
    val p = LocalPalette.current
    val top = m.rows.filter { it.type != FinanceMonth.TOP_UP }
        .groupBy { it.name.trim().lowercase() }
        .map { (_, r) -> Triple(r.first().name.trim(), r.size, r.sumOf { it.amount }) }
        .sortedWith(compareByDescending<Triple<String, Int, Long>> { it.second }.thenByDescending { it.third })
        .take(5)

    SectionTitle("Paling sering", modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 10.dp, bottom = 2.dp))
    top.forEach { (name, count, total) ->
        Row(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { open(name) }.padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("${count}×", style = MaterialTheme.typography.labelLarge, color = p.moneyText, modifier = Modifier.width(38.dp))
            Text(name, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(8.dp))
            Text(Fmt.rupiah(total), style = MaterialTheme.typography.bodyMedium, color = p.muted)
            Spacer(Modifier.width(10.dp))
            Chevron()
        }
    }
}

@Composable
private fun DailyChart(m: FinanceMonth) {
    val p = LocalPalette.current
    val days = m.month.lengthOfMonth()
    val perDay = LongArray(days)
    m.rows.forEach { r ->
        val d = r.date ?: return@forEach
        if (r.type != FinanceMonth.TOP_UP && YearMonth.from(d) == m.month) perDay[d.dayOfMonth - 1] += r.amount
    }
    val peak = perDay.indices.maxBy { perDay[it] }
    val max = perDay[peak].coerceAtLeast(1L).toFloat()
    val rest = p.muted.copy(alpha = 0.35f)

    SectionTitle("Per hari", "paling boros tgl ${peak + 1} · ${Fmt.short(perDay[peak])}")
    Spacer(Modifier.height(14.dp))
    Canvas(Modifier.fillMaxWidth().height(76.dp).semantics { contentDescription = "Grafik pengeluaran per hari" }) {
        val slot = size.width / days
        val barW = slot * 0.6f
        perDay.forEachIndexed { i, v ->
            val h = if (v == 0L) 2.dp.toPx() else maxOf(3.dp.toPx(), v / max * size.height)
            drawRoundRect(
                color = if (i == peak) p.money else rest,
                topLeft = Offset(i * slot + (slot - barW) / 2, size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    Row(Modifier.fillMaxWidth()) {
        listOf("1" to TextAlign.Start, "${(days + 1) / 2}" to TextAlign.Center, "$days" to TextAlign.End).forEach { (label, align) ->
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted, modifier = Modifier.weight(1f), textAlign = align)
        }
    }
}
