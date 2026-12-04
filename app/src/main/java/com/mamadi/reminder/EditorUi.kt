package com.mamadi.reminder

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorSheet(initial: Reminder?, onDismiss: () -> Unit, onSave: (Reminder) -> Unit) {
    val baseDt = remember {
        if (initial != null) LocalDateTime.ofInstant(Instant.ofEpochMilli(initial.time), ZoneId.systemDefault())
        else LocalDateTime.now().plusHours(1).withMinute(0).withSecond(0).withNano(0)
    }
    var date by remember { mutableStateOf(baseDt.toLocalDate()) }
    var hour by remember { mutableIntStateOf(baseDt.hour) }
    var minute by remember { mutableIntStateOf(baseDt.minute) }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var kind by remember { mutableStateOf(initial?.kind ?: Kind.NOTIFICATION) }
    var repeat by remember { mutableStateOf(initial?.repeat ?: Repeat.NONE) }
    var showDate by remember { mutableStateOf(false) }
    var showTime by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            Modifier
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (initial == null) "یادآور جدید" else "ویرایش یادآور",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it; error = null },
                label = { Text("عنوان") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("توضیحات (اختیاری)") },
                minLines = 2,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PickCard(
                    "تاریخ",
                    Fa.weekday(date.dayOfWeek) + " " + Fa.dateText(date),
                    Modifier.weight(1f)
                ) { showDate = true }
                PickCard("ساعت", Fa.timeText(hour, minute), Modifier.weight(0.6f)) { showTime = true }
            }

            Text("نوع یادآوری", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = kind == Kind.NOTIFICATION,
                    onClick = { kind = Kind.NOTIFICATION },
                    label = { Text("🔔 اعلان") }
                )
                FilterChip(
                    selected = kind == Kind.ALARM,
                    onClick = { kind = Kind.ALARM },
                    label = { Text("⏰ آلارم (با صدا)") }
                )
            }

            Text("تکرار", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Repeat.values().forEach { rp ->
                    FilterChip(
                        selected = repeat == rp,
                        onClick = { repeat = rp },
                        label = { Text(rp.label()) }
                    )
                }
            }

            error?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
            }

            Button(
                onClick = {
                    val t = title.trim()
                    if (t.isEmpty()) {
                        error = "عنوان را وارد کنید"
                        return@Button
                    }
                    val millis = LocalDateTime.of(date, LocalTime.of(hour, minute))
                        .atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    if (millis <= System.currentTimeMillis() && repeat == Repeat.NONE) {
                        error = "زمان انتخاب‌شده گذشته است"
                        return@Button
                    }
                    val id = initial?.id ?: (System.currentTimeMillis() and 0x7FFFFFFFL)
                    onSave(Reminder(id, t, note.trim(), millis, kind, repeat, true))
                },
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("ذخیره", fontWeight = FontWeight.Bold) }
        }
    }

    if (showDate) {
        JalaliDateDialog(date, onDismiss = { showDate = false }) { date = it; showDate = false; error = null }
    }
    if (showTime) {
        TimeDialog(hour, minute, onDismiss = { showTime = false }) { h, m ->
            hour = h; minute = m; showTime = false; error = null
        }
    }
}

@Composable
private fun PickCard(label: String, value: String, modifier: Modifier, onClick: () -> Unit) {
    OutlinedCard(onClick = onClick, modifier = modifier, shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeDialog(hour: Int, minute: Int, onDismiss: () -> Unit, onOk: (Int, Int) -> Unit) {
    val st = rememberTimePickerState(initialHour = hour, initialMinute = minute, is24Hour = true)
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = { onOk(st.hour, st.minute) }) { Text("تأیید") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        text = {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                TimePicker(state = st)
            }
        }
    )
}

@Composable
private fun Pick(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Box(
        modifier.clip(RoundedCornerShape(50)).background(bg).clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = fg, fontSize = 13.sp, maxLines = 1)
    }
}

@Composable
fun JalaliDateDialog(initial: LocalDate, onDismiss: () -> Unit, onOk: (LocalDate) -> Unit) {
    val (iy, im, id) = Fa.g2j(initial.year, initial.monthValue, initial.dayOfMonth)
    var jy by remember { mutableIntStateOf(iy) }
    var jm by remember { mutableIntStateOf(im) }
    var jd by remember { mutableIntStateOf(id) }
    val len = Fa.monthLength(jy, jm)
    val day = minOf(jd, len)

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val g = Fa.j2g(jy, jm, day)
                onOk(LocalDate.of(g.first, g.second, g.third))
            }) { Text("تأیید") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("انصراف") } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalIconButton(onClick = { jy -= 1 }) { Text("−", fontSize = 20.sp) }
                    Text(
                        Fa.digits(jy.toString()),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    FilledTonalIconButton(onClick = { jy += 1 }) { Text("+", fontSize = 20.sp) }
                }
                Spacer(Modifier.height(12.dp))
                Fa.months.chunked(3).forEachIndexed { r, row ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        row.forEachIndexed { c, name ->
                            val m = r * 3 + c + 1
                            Pick(name, m == jm, Modifier.weight(1f).height(40.dp)) { jm = m }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                (1..len).chunked(7).forEach { week ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 1.dp)) {
                        week.forEach { d ->
                            Pick(Fa.digits(d.toString()), d == day, Modifier.weight(1f).height(38.dp)) { jd = d }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    )
}
