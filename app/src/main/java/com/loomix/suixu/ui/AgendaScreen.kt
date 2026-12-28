package com.loomix.suixu.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.Recurrence
import com.loomix.suixu.data.EventItem
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.Gold
import com.loomix.suixu.ui.theme.YiGreen
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import kotlin.math.abs

val TAG_COLORS = listOf(
    Color(0xFFB5432A), // 朱砂
    Color(0xFF2E7D57), // 青绿
    Color(0xFFB98A2E), // 鎏金
    Color(0xFF7B5EA7), // 黛紫
    Color(0xFF2F6F9E)  // 靛蓝
)

fun remindLabel(min: Int): String = when {
    min <= 0 -> "准时"
    min % 1440 == 0 -> "${min / 1440}天前"
    min >= 60 -> "${min / 60}小时前"
    else -> "${min}分钟前"
}

@Composable
fun AgendaScreen(
    prefs: Prefs,
    refresh: Int,
    addSignal: Int,
    today: LocalDate = LocalDate.now(),
    focusEventId: Long? = null,
    onFocusEventHandled: () -> Unit = {},
    onOpenDetail: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val leap = remember(refresh) { prefs.leapMonthCelebrate }
    var events by remember(refresh, today.toEpochDay()) { mutableStateOf<List<EventItem>>(EventStore.load(ctx).toList()) }
    var showAdd by rememberSaveable { mutableStateOf(false) }
    val snackbarHost = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 授权与否都不阻塞保存 */ }

    // 从系统设置返回或回到前台时刷新权限状态，授权后自动重排提醒
    var permTick by remember { mutableStateOf(0) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permTick += 1
                runCatching { ReminderScheduler.rescheduleAll(ctx) }
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val notifGranted = remember(permTick, refresh) { ReminderScheduler.isNotificationGranted(ctx) }
    val exactOk = remember(permTick, refresh) { ReminderScheduler.canScheduleExact(context = ctx) }
    val remindersOn = remember(refresh) { prefs.remindersEnabled }
    val showPermBanner = remindersOn && (!notifGranted || !exactOk)
    val bannerCount = if (showPermBanner) 1 else 0

    val listState = rememberLazyListState()
    var highlightId by remember { mutableStateOf<Long?>(null) }

    // 从自动备份恢复时给出明确提示
    LaunchedEffect(Unit) {
        if (EventStore.lastLoadUsedBackup) {
            scope.launch { snackbarHost.showSnackbar("检测到日程文件异常，已从自动备份恢复日程") }
        }
    }

    // 快捷方式「添加日程」/ 择吉跳转：直接弹出添加对话框
    LaunchedEffect(addSignal) {
        if (addSignal > 0) showAdd = true
    }

    fun reload() {
        events = EventStore.load(ctx).toList()
    }

    val sorted = remember(events, today, leap) {
        events.sortedWith(
            compareByDescending<EventItem> { it.pinned }
                .thenBy { it.done }
                .thenBy { it.type != EventStore.TYPE_SCHEDULE }
                .thenBy { EventStore.daysDiff(it, today, leap) ?: Long.MAX_VALUE }
        )
    }

    // 点通知直达对应日程：滚动定位并短暂高亮
    LaunchedEffect(focusEventId, sorted.size, bannerCount) {
        val fid = focusEventId ?: return@LaunchedEffect
        val idxInSorted = sorted.indexOfFirst { it.id == fid }
        if (idxInSorted >= 0) {
            highlightId = fid
            listState.animateScrollToItem(1 + bannerCount + idxInSorted)
        }
        onFocusEventHandled()
    }

    LaunchedEffect(highlightId) {
        val h = highlightId ?: return@LaunchedEffect
        delay(2600)
        if (highlightId == h) highlightId = null
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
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

            if (showPermBanner) {
                item(key = "remind_perm_banner") {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
                    ) {
                        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                if (!notifGranted) "通知权限未开启，日程到点无法弹出提醒" else "未开启「精准闹钟」权限，提醒可能延迟",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                if (!notifGranted) {
                                    FilledTonalButton(onClick = {
                                        if (Build.VERSION.SDK_INT >= 33) {
                                            runCatching { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                                        } else {
                                            ReminderScheduler.openNotificationSettings(ctx)
                                        }
                                    }) { Text("开启通知权限", fontSize = 12.sp) }
                                }
                                if (!exactOk) {
                                    FilledTonalButton(onClick = { ReminderScheduler.openExactAlarmSettings(ctx) }) {
                                        Text("开启精准闹钟", fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sorted.isEmpty()) {
                item {
                    EmptyState(
                        title = "还没有日程",
                        subtitle = "记录日程提醒、纪念日、倒数日或农历生日。\n支持农历生日、每月/每周重复和多个提前提醒。",
                        action = {
                            FilledTonalButton(onClick = { showAdd = true }) {
                                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.width(18.dp).height(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("添加第一条日程")
                            }
                        }
                    )
                }
            }

            items(sorted, key = { it.id }) { item ->
                EventCard(
                    item = item,
                    highlighted = highlightId == item.id,
                    today = today,
                    leap = leap,
                    onClick = {
                        val d = EventStore.nextOccurrence(item, today, leap)
                        if (d != null) onOpenDetail(d)
                    },
                    onToggleDone = {
                        val next = item.copy(done = !item.done)
                        runCatching { EventStore.upsert(ctx, next) }
                            .onSuccess {
                                runCatching { ReminderScheduler.rescheduleAll(ctx) }
                                if (next.done) runCatching { ReminderScheduler.clearNotifications(ctx, item.id) }
                            }
                            .onFailure { Toast.makeText(ctx, "保存失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show() }
                        reload()
                    },
                    onTogglePin = {
                        runCatching { EventStore.upsert(ctx, item.copy(pinned = !item.pinned)) }
                            .onFailure { Toast.makeText(ctx, "保存失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show() }
                        reload()
                    },
                    onDelete = {
                        val deleted = runCatching {
                            EventStore.delete(ctx, item.id)
                            ReminderScheduler.cancel(ctx, item.id)
                            ReminderScheduler.clearNotifications(ctx, item.id)
                            ReminderScheduler.rescheduleAll(ctx)
                            true
                        }.getOrElse {
                            Toast.makeText(ctx, "删除失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show()
                            false
                        }
                        reload()
                        if (deleted) scope.launch {
                            snackbarHost.currentSnackbarData?.dismiss()
                            val r = snackbarHost.showSnackbar(
                                message = "已删除「${item.title}」",
                                actionLabel = "撤销",
                                duration = androidx.compose.material3.SnackbarDuration.Short
                            )
                            if (r == SnackbarResult.ActionPerformed) {
                                runCatching { EventStore.upsert(ctx, item) }
                                    .onFailure { Toast.makeText(ctx, "撤销失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show() }
                                runCatching { ReminderScheduler.rescheduleAll(ctx) }
                                reload()
                            }
                        }
                    }
                )
            }
        }
        SnackbarHost(hostState = snackbarHost, modifier = Modifier.align(Alignment.BottomCenter))
    }

    if (showAdd) {
        AddEventDialog(
            onDismiss = { showAdd = false },
            onSave = onSaveEvent@{ item ->
                val toSave = if (item.type == EventStore.TYPE_BIRTHDAY && item.lunar) {
                    // 农历生日：把所选公历日期换算成农历月/日存下来
                    val (m, d) = absLunar(AlmanacEngine.solarToLunar(item.parsedDate()))
                    item.copy(lunarMonth = m, lunarDay = d)
                } else item
                val saved = runCatching { EventStore.upsert(ctx, toSave); true }.getOrElse {
                    Toast.makeText(ctx, "保存失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show()
                    false
                }
                if (!saved) {
                    showAdd = false
                    reload()
                    return@onSaveEvent
                }
                runCatching { ReminderScheduler.cancel(ctx, toSave.id) }
                runCatching { ReminderScheduler.rescheduleAll(ctx) }
                if (toSave.timeHm.isNotBlank() && prefs.remindersEnabled &&
                    Build.VERSION.SDK_INT >= 33 &&
                    ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                ) {
                    runCatching { permLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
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
    highlighted: Boolean = false,
    leap: Boolean,
    onClick: () -> Unit,
    onToggleDone: () -> Unit,
    onTogglePin: () -> Unit,
    onDelete: () -> Unit
) {
    val typeColor = when (item.type) {
        EventStore.TYPE_SCHEDULE -> MaterialTheme.colorScheme.tertiary
        EventStore.TYPE_ANNIVERSARY -> Cinnabar
        EventStore.TYPE_COUNTDOWN -> Gold
        else -> Color(0xFF7B5EA7)
    }
    val diff = EventStore.daysDiff(item, today, leap)
    val rule = item.effectiveRule()
    val base = item.parsedDate()
    val dateText = when {
        item.type == EventStore.TYPE_BIRTHDAY && item.lunar ->
            "农历${item.lunarMonth}月${item.lunarDay}日 · ${EventStore.ruleLabel(rule)}"
        rule != Recurrence.NONE -> "${item.date} · ${EventStore.ruleLabel(rule)}"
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
    val tagColor = if (item.colorTag in TAG_COLORS.indices) TAG_COLORS[item.colorTag] else null

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        border = if (highlighted) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().clickable { onClick() },
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 颜色标签左侧色条
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(74.dp)
                    .background(tagColor ?: Color.Transparent)
            )
            // 完成勾选
            Box(
                modifier = Modifier
                    .padding(start = 10.dp)
                    .width(48.dp)
                    .height(48.dp)
                    .toggleable(value = item.done, role = Role.Checkbox, onValueChange = { onToggleDone() }),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(22.dp)
                        .height(22.dp)
                        .clip(CircleShape)
                        .background(if (item.done) YiGreen else Color.Transparent)
                        .border(1.5.dp, if (item.done) YiGreen else MaterialTheme.colorScheme.outline, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    if (item.done) {
                        Text("✓", fontSize = 13.sp, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(start = 8.dp, top = 10.dp, bottom = 10.dp)) {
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
                    Text(
                        item.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (item.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onBackground,
                        textDecoration = if (item.done) TextDecoration.LineThrough else TextDecoration.None
                    )
                    if (item.pinned) {
                        Spacer(Modifier.width(6.dp))
                        Text("置顶", fontSize = 10.sp, color = Cinnabar, fontWeight = FontWeight.Medium)
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(dateText + extra, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (countdownText.isNotEmpty() && !item.done) {
                        Text(countdownText, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = if (diff != null && diff <= 3 && diff >= 0) Cinnabar else YiGreen)
                        Spacer(Modifier.width(8.dp))
                    }
                    val years = EventStore.yearsSince(item, today)
                    if (years > 0 && item.type == EventStore.TYPE_BIRTHDAY) {
                        Text("满 $years 岁", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else if (years > 0 && item.type == EventStore.TYPE_ANNIVERSARY && rule == Recurrence.YEARLY) {
                        Text("第 $years 周年", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                if (item.timeHm.isNotBlank()) {
                    Text(
                        "提醒：" + item.remindMinutesList().joinToString("、") { remindLabel(it) },
                        fontSize = 11.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (item.note.isNotBlank()) {
                    Text(item.note, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                TextButton(onClick = onTogglePin, contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)) {
                    Text(if (item.pinned) "取消置顶" else "置顶", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Filled.Delete, contentDescription = "删除", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddEventDialog(
    onDismiss: () -> Unit,
    onSave: (EventItem) -> Unit,
    initialTitle: String = "",
    initialDate: LocalDate = LocalDate.now(),
    initialType: String = EventStore.TYPE_SCHEDULE
) {
    val ctx = LocalContext.current
    val darkPicker = isAppDarkTheme()
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    var type by rememberSaveable { mutableStateOf(initialType) }
    var dateStr by rememberSaveable { mutableStateOf(initialDate.toString()) }
    val date = runCatching { LocalDate.parse(dateStr) }.getOrDefault(LocalDate.now())
    var lunarBirthday by rememberSaveable { mutableStateOf(false) }
    var timeHm by rememberSaveable { mutableStateOf("") }
    var rule by rememberSaveable { mutableStateOf(if (initialType == EventStore.TYPE_BIRTHDAY || initialType == EventStore.TYPE_ANNIVERSARY) Recurrence.YEARLY else Recurrence.NONE) }
    var remindCsv by rememberSaveable { mutableStateOf("10") }
    val remindSet = remindCsv.split(",").mapNotNull { it.toIntOrNull() }.toSet().ifEmpty { setOf(10) }
    var colorTag by rememberSaveable { mutableIntStateOf(0) }
    var note by rememberSaveable { mutableStateOf("") }
    var error by rememberSaveable { mutableStateOf("") }

    val isBirthday = type == EventStore.TYPE_BIRTHDAY
    val isRecurring = isBirthday || type == EventStore.TYPE_ANNIVERSARY
    val ruleOptions = if (isRecurring) {
        listOf(Recurrence.YEARLY to "每年", Recurrence.MONTHLY to "每月", Recurrence.WEEKLY to "每周", Recurrence.NONE to "不重复")
    } else {
        listOf(Recurrence.NONE to "不重复", Recurrence.YEARLY to "每年", Recurrence.MONTHLY to "每月", Recurrence.WEEKLY to "每周")
    }
    val remindOptions = listOf(0, 10, 30, 60, 180, 1440, 2880)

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
                            onClick = {
                                type = t
                                if ((t == EventStore.TYPE_BIRTHDAY || t == EventStore.TYPE_ANNIVERSARY) && rule == Recurrence.NONE) {
                                    rule = Recurrence.YEARLY
                                }
                            },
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
                            showAppDatePicker(ctx, date, darkPicker) { d -> dateStr = d.toString() }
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

                Text("重复", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    ruleOptions.forEach { (r, label) ->
                        FilterChip(selected = rule == r, onClick = { rule = r }, label = { Text(label, fontSize = 12.sp) })
                    }
                }

                Text("提醒时间（不设置则只记录不提醒）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = {
                        showAppTimePicker(ctx, 9, 0, darkPicker) { h, m ->
                        timeHm = "%02d:%02d".format(h, m)
                    }
                    }) { Text(if (timeHm.isBlank()) "设置时间" else "时间 $timeHm") }
                    if (timeHm.isNotBlank()) {
                        TextButton(onClick = { timeHm = "" }) { Text("清除", fontSize = 12.sp) }
                    }
                }
                if (timeHm.isNotBlank()) {
                    Text("提前提醒（可多选）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        remindOptions.forEach { min ->
                            FilterChip(
                                selected = min in remindSet,
                                onClick = {
                                    val next = if (min in remindSet) {
                                        if (remindSet.size == 1) remindSet else remindSet - min
                                    } else {
                                        if (remindSet.size >= 4) remindSet else remindSet + min
                                    }
                                    remindCsv = next.sorted().joinToString(",")
                                },
                                label = { Text(remindLabel(min), fontSize = 12.sp) }
                            )
                        }
                    }
                }
                Text("颜色标签", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    TAG_COLORS.forEachIndexed { idx, c ->
                        Box(
                            modifier = Modifier
                                .width(32.dp)
                                .height(32.dp)
                                .clickable { colorTag = idx },
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(22.dp)
                                    .height(22.dp)
                                    .clip(CircleShape)
                                    .background(c)
                                    .border(if (colorTag == idx) 2.5.dp else 0.dp, if (colorTag == idx) c else Color.Transparent, CircleShape)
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
                val sortedReminds = remindSet.sorted()
                onSave(
                    EventItem(
                        id = EventStore.newId(),
                        title = title.trim(),
                        type = type,
                        date = date.toString(),
                        lunar = isBirthday && lunarBirthday,
                        repeatYearly = rule == Recurrence.YEARLY,
                        timeHm = timeHm,
                        remindMinutes = sortedReminds.firstOrNull() ?: 10,
                        note = note.trim(),
                        repeatRule = rule,
                        remindList = if (timeHm.isNotBlank()) sortedReminds.joinToString(",") else "",
                        colorTag = colorTag
                    )
                )
            }) { Text("保存") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )
}
