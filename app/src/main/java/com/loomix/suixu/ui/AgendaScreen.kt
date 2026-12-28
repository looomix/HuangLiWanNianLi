package com.loomix.suixu.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.data.EventItem
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.YiGreen
import java.time.LocalDate
import kotlin.math.abs

@Composable
fun AgendaScreen(
    prefs: Prefs,
    refresh: Int,
    onOpenDetail: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    var events by remember { mutableStateOf(EventStore.load(ctx)) }
    var showAdd by remember { mutableStateOf(false) }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 授权与否都不阻塞保存 */ }

    fun reload() {
        events = EventStore.load(ctx)
    }

    val sorted = remember(events) {
        events.sortedWith(
            compareBy<EventItem> { it.type != EventStore.TYPE_SCHEDULE }
                .thenBy { EventStore.daysDiff(it, today) ?: Long.MAX_VALUE }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "日程",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalButton(onClick = { showAdd = true }) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.width(18.dp).height(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("添加")
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "日程提醒 · 纪念日 · 倒数日 · 生日（农历可换算）",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(4.dp))
        }

        if (sorted.isEmpty()) {
            item {
                Text(
                    "还没有日程。\n点击右上角「添加」，记录日程提醒、纪念日、倒数日或农历生日。",
                    fontSize = 13.sp,
                    lineHeight = 20.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 48.dp)
                )
            }
        }

        items(sorted, key = { it.id }) { item ->
            EventCard(
                item = item,
                today = today,
                onClick = {
                    val d = EventStore.nextOccurrence(item, today)
                    if (d != null) onOpenDetail(d)
                },
                onDelete = {
                    EventStore.delete(ctx, item.id)
                    ReminderScheduler.cancel(ctx, item.id)
                    ReminderScheduler.rescheduleAll(ctx)
                    reload()
                }
            )
        }
    }

    if (showAdd) {
        AddEventDialog(
            onDismiss = { showAdd = false },
            onSave = { item ->
                val toSave = if (item.type == EventStore.TYPE_BIRTHDAY && item.lunar) {
                    // 农历生日：把所选公历日期换算成农历月/日存下来
                    val (m, d) = absLunar(AlmanacEngine.solarToLunar(item.parsedDate()))
                    item.copy(lunarMonth = m, lunarDay = d)
                } else item
                EventStore.upsert(ctx, toSave)
                ReminderScheduler.cancel(ctx, toSave.id)
                ReminderScheduler.rescheduleAll(ctx)
                if (toSave.timeHm.isNotBlank() && prefs.remindersEnabled &&
                    Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                showAdd = false
                reload()
            }
        )
    }
}

private fun absLunar(p: Pair<Int, Int>): Pair<Int, Int> = abs(p.first) to p.second

@Composable
private fun EventCard(
    item: EventItem,
    today: LocalDate,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val typeColor = when (item.type) {
        EventStore.TYPE_SCHEDULE -> MaterialTheme.colorScheme.tertiary
        EventStore.TYPE_ANNIVERSARY -> Cinnabar
        EventStore.TYPE_COUNTDOWN -> Color(0xFFB98A2E)
        else -> Color(0xFF7B5EA7)
    }
    val diff = EventStore.daysDiff(item, today)
    val dateText = when {
        item.type == EventStore.TYPE_BIRTHDAY && item.lunar ->
            "农历${item.lunarMonth}月${item.lunarDay}日 · 每年"
        item.type == EventStore.TYPE_BIRTHDAY -> "${item.parsedDate().monthValue}月${item.parsedDate().dayOfMonth}日 · 每年"
        item.type == EventStore.TYPE_ANNIVERSARY && item.repeatYearly -> "${item.date} · 每年"
        else -> item.date
    }
    val countdownText = when {
        diff == null -> ""
        item.type == EventStore.TYPE_SCHEDULE -> when {
            diff > 0 -> "还有 $diff 天"
            diff == 0L -> "就是今天"
            else -> "已过 ${-diff} 天"
        }
        item.type == EventStore.TYPE_COUNTDOWN -> if (diff >= 0) "还有 $diff 天" else "已过 ${-diff} 天"
        else -> when {
            diff == 0L -> "就是今天"
            diff > 0 -> "还有 $diff 天"
            else -> "已过 ${-diff} 天"
        }
    }
    val extra = if (item.timeHm.isNotBlank()) "  ⏰ ${item.timeHm}" else ""

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable { onClick() }
    ) {
        Row(Modifier.padding(start = 12.dp, top = 10.dp, bottom = 10.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(typeColor.copy(alpha = 0.15f))
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(EventStore.typeLabel(item.type), fontSize = 11.sp, color = typeColor, fontWeight = FontWeight.Medium)
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(item.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(Modifier.height(3.dp))
                Text(dateText + extra, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (countdownText.isNotEmpty()) {
                        Text(countdownText, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (diff != null && diff <= 3 && diff >= 0) Cinnabar else YiGreen)
                        Spacer(Modifier.width(8.dp))
                    }
                    val years = EventStore.yearsSince(item, today)
                    if (years > 0 && item.type == EventStore.TYPE_BIRTHDAY) {
                        Text("满 $years 岁", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (years > 0 && item.type == EventStore.TYPE_ANNIVERSARY && item.repeatYearly) {
                        Text("第 $years 周年", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Filled.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddEventDialog(
    onDismiss: () -> Unit,
    onSave: (EventItem) -> Unit
) {
    val ctx = LocalContext.current
    var title by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(EventStore.TYPE_SCHEDULE) }
    var date by remember { mutableStateOf(LocalDate.now()) }
    var lunarBirthday by remember { mutableStateOf(false) }
    var timeHm by remember { mutableStateOf("") }
    var remindMinutes by remember { mutableStateOf(10) }
    var note by remember { mutableStateOf("") }
    var error by remember { mutableStateOf("") }

    val isBirthday = type == EventStore.TYPE_BIRTHDAY
    val isRecurring = isBirthday || type == EventStore.TYPE_ANNIVERSARY

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("添加条目", fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("标题") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Text("类型", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    listOf(
                        EventStore.TYPE_SCHEDULE,
                        EventStore.TYPE_ANNIVERSARY,
                        EventStore.TYPE_COUNTDOWN,
                        EventStore.TYPE_BIRTHDAY
                    ).forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            label = { Text(EventStore.typeLabel(t), fontSize = 12.sp) }
                        )
                    }
                }
                if (isBirthday) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("历法：", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FilterChip(selected = !lunarBirthday, onClick = { lunarBirthday = false }, label = { Text("阳历", fontSize = 12.sp) })
                        FilterChip(selected = lunarBirthday, onClick = { lunarBirthday = true }, label = { Text("农历", fontSize = 12.sp) }, modifier = Modifier.padding(start = 6.dp))
                    }
                }
                Text(
                    if (isBirthday) "出生日期" else if (type == EventStore.TYPE_COUNTDOWN) "目标日期" else "日期",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            DatePickerDialog(
                                ctx,
                                { _, y, m, d -> date = LocalDate.of(y, m + 1, d) },
                                date.year, date.monthValue - 1, date.dayOfMonth
                            ).show()
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Text(
                        "${date.year}年${date.monthValue}月${date.dayOfMonth}日",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Cinnabar
                    )
                    Spacer(Modifier.width(8.dp))
                    if (isBirthday && lunarBirthday) {
                        val (lm, ld) = absLunar(AlmanacEngine.solarToLunar(date))
                        Text("→ 农历${lm}月${ld}日", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.weight(1f))
                    Text("点击选择", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                }

                Text("提醒时间（不设置则只记录不提醒）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        TimePickerDialog(ctx, { _, h, m ->
                            timeHm = "%02d:%02d".format(h, m)
                        }, 9, 0, true).show()
                    }) { Text(if (timeHm.isBlank()) "设置时间" else "时间 $timeHm") }
                    if (timeHm.isNotBlank()) {
                        TextButton(onClick = { timeHm = "" }) { Text("清除", fontSize = 12.sp) }
                    }
                }
                if (timeHm.isNotBlank()) {
                    Text("提前提醒", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf(0 to "准时", 10 to "10分钟", 30 to "30分钟", 60 to "1小时", 1440 to "1天").forEach { (min, label) ->
                            FilterChip(
                                selected = remindMinutes == min,
                                onClick = { remindMinutes = min },
                                label = { Text(label, fontSize = 12.sp) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("备注（可选）") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
                )
                if (error.isNotEmpty()) {
                    Text(error, color = MaterialTheme.colorScheme.error, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isBlank()) {
                    error = "请填写标题"
                    return@TextButton
                }
                onSave(
                    EventItem(
                        id = EventStore.newId(),
                        title = title.trim(),
                        type = type,
                        date = date.toString(),
                        lunar = isBirthday && lunarBirthday,
                        repeatYearly = isRecurring,
                        timeHm = timeHm,
                        remindMinutes = remindMinutes,
                        note = note.trim()
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
