package com.ingetin.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TimePickerDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.ingetin.app.data.Category
import com.ingetin.app.data.Reminder
import com.ingetin.app.data.Repeat
import com.ingetin.app.ui.components.ChunkyButton
import com.ingetin.app.ui.components.ChunkyChip
import com.ingetin.app.ui.theme.LocalPalette
import java.time.LocalDate

private val OffsetChoices = listOf(7, 3, 1, 0)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun EditScreen(
    existing: Reminder?,
    onSave: (Reminder) -> Unit,
    onDelete: (Long) -> Unit,
    onBack: () -> Unit,
) {
    val p = LocalPalette.current
    BackHandler(onBack = onBack)

    var category by rememberSaveable { mutableStateOf(existing?.category ?: Category.LISTRIK) }
    var title by rememberSaveable { mutableStateOf(existing?.title ?: Category.LISTRIK.template) }
    var amount by rememberSaveable { mutableStateOf(existing?.amount?.takeIf { it > 0 }?.toString() ?: "") }
    var dueDay by rememberSaveable { mutableLongStateOf((existing?.dueDate ?: LocalDate.now()).toEpochDay()) }
    var repeat by rememberSaveable { mutableStateOf(existing?.repeat ?: Repeat.MONTHLY) }
    var offsets by rememberSaveable { mutableStateOf(existing?.offsets?.sortedDescending() ?: listOf(3, 1, 0)) }
    var minute by rememberSaveable { mutableIntStateOf(existing?.notifyMinute ?: (8 * 60)) }
    var note by rememberSaveable { mutableStateOf(existing?.note ?: "") }
    var autoPay by rememberSaveable { mutableStateOf(existing?.autoPay ?: false) }

    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    val canSave = title.isNotBlank() && offsets.isNotEmpty()

    Column(Modifier.fillMaxSize().background(p.paper).imePadding()) {
        // Top bar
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
            Text(
                if (existing == null) "Pengingat baru" else "Ubah pengingat",
                style = MaterialTheme.typography.titleLarge,
                color = p.ink,
            )
        }

        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp),
        ) {
            Label("Jenis tagihan")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Category.entries.forEach { c ->
                    ChunkyChip(
                        text = c.label,
                        icon = c.icon,
                        selected = c == category,
                        onClick = {
                            // Follow the template name only while the user has not typed their own.
                            if (title.isBlank() || title == category.template) title = c.template
                            category = c
                        },
                    )
                }
            }

            Label("Nama")
            TextBox(
                value = title,
                onValueChange = { title = it.take(60) },
                placeholder = "Misalnya: Wifi rumah",
                keyboard = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            )

            Label("Nominal (opsional)")
            TextBox(
                value = amount,
                onValueChange = { v -> amount = v.filter { it.isDigit() }.trimStart('0').take(12) },
                placeholder = "0",
                prefix = "Rp",
                keyboard = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                transformation = Thousands,
            )

            Label("Tanggal tagihan")
            PickBox(Fmt.longDate(LocalDate.ofEpochDay(dueDay))) { showDate = true }

            Label("Ulangi")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Repeat.entries.forEach { r ->
                    ChunkyChip(r.label, selected = r == repeat, onClick = { repeat = r })
                }
            }

            Spacer(Modifier.height(14.dp))
            AutoPayRow(autoPay) { autoPay = it }

            Label(if (autoPay) "Ingetin aku sebelum terpotong" else "Ingetin aku")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OffsetChoices.forEach { d ->
                    val on = d in offsets
                    ChunkyChip(Fmt.offset(d), selected = on, onClick = {
                        offsets = if (on) offsets - d else (offsets + d).sortedDescending()
                    })
                }
            }
            if (offsets.isEmpty()) {
                Text("Pilih minimal satu.", style = MaterialTheme.typography.bodySmall, color = p.rose, modifier = Modifier.padding(top = 6.dp))
            }

            Label("Jam pengingat")
            PickBox(Fmt.time(minute)) { showTime = true }

            Label("Catatan (opsional)")
            TextBox(
                value = note,
                onValueChange = { note = it.take(200) },
                placeholder = "ID pelanggan, nomor akun, dll.",
                singleLine = false,
            )

            if (existing != null) {
                Spacer(Modifier.height(20.dp))
                Text(
                    "Hapus pengingat",
                    style = MaterialTheme.typography.labelLarge,
                    color = p.rose,
                    modifier = Modifier.clip(RoundedCornerShape(12.dp)).clickable { confirmDelete = true }.padding(vertical = 14.dp, horizontal = 4.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        Box(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp)) {
            ChunkyButton(
                text = if (existing == null) "Simpan" else "Simpan perubahan",
                enabled = canSave,
                fillWidth = true,
                onClick = {
                    val due = LocalDate.ofEpochDay(dueDay)
                    onSave(
                        Reminder(
                            id = existing?.id ?: 0,
                            title = title.trim(),
                            category = category,
                            amount = amount.toLongOrNull() ?: 0,
                            dueDate = due,
                            anchorDay = due.dayOfMonth,
                            repeat = repeat,
                            offsets = offsets,
                            notifyMinute = minute,
                            note = note.trim(),
                            autoPay = autoPay,
                        )
                    )
                },
            )
        }
    }

    if (showDate) {
        val state = rememberDatePickerState(initialSelectedDateMillis = dueDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { showDate = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { dueDay = it / 86_400_000L }
                    showDate = false
                }) { Text("Pilih", style = MaterialTheme.typography.labelLarge) }
            },
            dismissButton = { TextButton(onClick = { showDate = false }) { Text("Batal", style = MaterialTheme.typography.labelLarge) } },
            colors = DatePickerDefaults.colors(containerColor = p.surface),
        ) {
            DatePicker(state, colors = DatePickerDefaults.colors(containerColor = p.surface), showModeToggle = false)
        }
    }

    if (showTime) {
        val state = rememberTimePickerState(initialHour = minute / 60, initialMinute = minute % 60, is24Hour = true)
        Dialog(onDismissRequest = { showTime = false }) {
            Column(
                Modifier.clip(RoundedCornerShape(28.dp)).background(p.surface).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("Jam pengingat", style = MaterialTheme.typography.titleMedium, color = p.ink, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(20.dp))
                TimePicker(
                    state,
                    colors = TimePickerDefaults.colors(
                        clockDialColor = p.paper,
                        timeSelectorSelectedContainerColor = p.accent.copy(alpha = 0.16f),
                        timeSelectorSelectedContentColor = p.ink,
                        timeSelectorUnselectedContainerColor = p.paper,
                    ),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = { showTime = false }) { Text("Batal", style = MaterialTheme.typography.labelLarge) }
                    TextButton(onClick = {
                        minute = state.hour * 60 + state.minute
                        showTime = false
                    }) { Text("Pilih", style = MaterialTheme.typography.labelLarge) }
                }
            }
        }
    }

    if (confirmDelete && existing != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = p.surface,
            title = { Text("Hapus \"${existing.title}\"?", style = MaterialTheme.typography.titleLarge) },
            text = { Text("Pengingat dan jadwal notifikasinya akan dihapus. Ini tidak bisa dibatalkan.", style = MaterialTheme.typography.bodyMedium) },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; onDelete(existing.id) }) {
                    Text("Hapus", color = p.rose, style = MaterialTheme.typography.labelLarge)
                }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal", style = MaterialTheme.typography.labelLarge) } },
        )
    }
}

@Composable
private fun AutoPayRow(checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(p.surface).border(1.5.dp, if (checked) p.accent else p.line, shape)
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("Bayar otomatis", style = MaterialTheme.typography.titleSmall, color = p.ink)
            Spacer(Modifier.height(2.dp))
            Text(
                "Untuk langganan yang terpotong sendiri. Diingatkan sebelum tanggalnya, lalu otomatis lunas di hari H.",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = p.accent,
                checkedThumbColor = p.onAccent,
                uncheckedTrackColor = p.paper,
                uncheckedBorderColor = p.line,
                uncheckedThumbColor = p.muted,
            ),
        )
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.labelMedium,
        color = LocalPalette.current.muted,
        modifier = Modifier.padding(top = 22.dp, bottom = 8.dp, start = 2.dp),
    )
}

@Composable
private fun TextBox(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    prefix: String? = null,
    singleLine: Boolean = true,
    keyboard: KeyboardOptions = KeyboardOptions.Default,
    transformation: VisualTransformation = VisualTransformation.None,
) {
    val p = LocalPalette.current
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val shape = RoundedCornerShape(12.dp)
    val style = MaterialTheme.typography.bodyLarge.copy(color = p.ink)
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        singleLine = singleLine,
        textStyle = style,
        cursorBrush = SolidColor(p.accent),
        keyboardOptions = keyboard,
        visualTransformation = transformation,
        interactionSource = source,
        modifier = Modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(p.surface)
                    .border(if (focused) 2.dp else 1.5.dp, if (focused) p.accent else p.line, shape)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (prefix != null) {
                    Text(prefix, style = style.copy(color = p.muted))
                    Spacer(Modifier.width(8.dp))
                }
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) Text(placeholder, style = style.copy(color = p.muted.copy(alpha = 0.7f)))
                    inner()
                }
            }
        },
    )
}

@Composable
private fun PickBox(value: String, onClick: () -> Unit) {
    val p = LocalPalette.current
    val shape = RoundedCornerShape(12.dp)
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(shape).background(p.surface).border(1.5.dp, p.line, shape)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(value, style = MaterialTheme.typography.bodyLarge, color = p.ink, modifier = Modifier.weight(1f))
        Text("Ubah", style = MaterialTheme.typography.labelMedium, color = p.accentDeep.takeIf { !p.isDark } ?: p.accent)
    }
}

/** Shows 1250000 as 1.250.000 while the field keeps raw digits. */
private object Thousands : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val raw = text.text
        if (raw.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val out = StringBuilder()
        val toOut = IntArray(raw.length + 1)
        raw.forEachIndexed { i, c ->
            if (i > 0 && (raw.length - i) % 3 == 0) out.append('.')
            toOut[i] = out.length
            out.append(c)
        }
        toOut[raw.length] = out.length
        val toRaw = IntArray(out.length + 1)
        var r = 0
        for (o in 0..out.length) {
            while (r < raw.length && toOut[r] < o) r++
            toRaw[o] = r
        }
        return TransformedText(AnnotatedString(out.toString()), object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = toOut[offset.coerceIn(0, raw.length)]
            override fun transformedToOriginal(offset: Int) = toRaw[offset.coerceIn(0, out.length)]
        })
    }
}
