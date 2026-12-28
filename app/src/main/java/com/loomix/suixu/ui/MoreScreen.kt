package com.loomix.suixu.ui

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.BuildConfig
import com.loomix.suixu.R
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.BaZi
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.HolidayRepo
import com.loomix.suixu.core.ZhiJi
import com.loomix.suixu.data.BackupManager
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.PALETTES
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

@Composable
fun MoreScreen(
    prefs: Prefs,
    refresh: Int,
    today: LocalDate = LocalDate.now(),
    onChanged: () -> Unit,
    onOpenDetail: (LocalDate) -> Unit,
    onOpenGlossary: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 8.dp, horizontal = 12.dp)
    ) {
        Text(
            "工具与设置",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.padding(start = 4.dp, top = 4.dp, bottom = 8.dp)
        )

        GlossaryEntryCard(onOpenGlossary)
        Spacer(Modifier.height(10.dp))
        DateToolsCard(today = today)
        Spacer(Modifier.height(10.dp))
        BaZiCard()
        Spacer(Modifier.height(10.dp))
        SettingsCard(prefs = prefs, refresh = refresh, onChanged = onChanged)
        Spacer(Modifier.height(10.dp))
        BackupCard(prefs = prefs, onChanged = onChanged)
        Spacer(Modifier.height(10.dp))
        AboutCard()
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun Block(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

@Composable
private fun GlossaryEntryCard(onOpen: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable { onOpen() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("黄历词典", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("内置 ${Glossary.entries().size} 条黄历用语释义 · 支持搜索与收藏", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text("进入 ›", fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun DateToolsCard(today: LocalDate) {
    val ctx = LocalContext.current
    val darkPicker = isAppDarkTheme()

    var start by rememberSaveable { mutableStateOf(today) }
    var end by rememberSaveable { mutableStateOf(today.plusDays(30)) }
    var base by rememberSaveable { mutableStateOf(today) }
    var nText by rememberSaveable { mutableStateOf("100") }
    var lYear by rememberSaveable { mutableStateOf(today.year.toString()) }
    var lMonth by rememberSaveable { mutableStateOf("1") }
    var lDay by rememberSaveable { mutableStateOf("1") }

    fun showPicker(initial: LocalDate, onPick: (LocalDate) -> Unit) {
        showAppDatePicker(ctx, initial, darkPicker, onPick)
    }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Block(title = "日期计算 · 两个日期相差") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DatePickChip(start) { showPicker(start) { start = it } }
                Text("至", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                DatePickChip(end) { showPicker(end) { end = it } }
            }
            Spacer(Modifier.height(6.dp))
            val diff = abs(ChronoUnit.DAYS.between(start, end))
            Text(
                "相差 $diff 天（${diff / 7} 周 ${diff % 7} 天）",
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = Cinnabar
            )
        }

        Block(title = "日期计算 · N 天后是几号") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DatePickChip(base) { showPicker(base) { base = it } }
                OutlinedTextField(
                    value = nText,
                    onValueChange = { v -> nText = v.filter { it.isDigit() }.take(5) },
                    label = { Text("天数") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(100.dp)
                )
            }
            Spacer(Modifier.height(4.dp))
            val n = nText.toLongOrNull()
            when {
                nText.isBlank() -> Text("请输入天数（0–36500）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                n == null || n < 0 || n > 36500L -> Text("天数需在 0–36500 之间", fontSize = 12.sp, color = MaterialTheme.colorScheme.error)
                else -> {
                    val r = base.plusDays(n)
                    val lite = remember(r) { runCatching { AlmanacEngine.lite(r) }.getOrNull() }
                    val week = "星期" + "日一二三四五六"[r.dayOfWeek.value % 7]
                    val lunarPart = lite?.let { " · 农历${it.lunarMonthText}月${it.lunarDayText}" } ?: "（超出农历换算范围，仅显示公历）"
                    Text(
                        "${r.year}年${r.monthValue}月${r.dayOfMonth}日 $week$lunarPart",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = Cinnabar
                    )
                }
            }
        }

        Block(title = "日期计算 · 农历转公历") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedTextField(
                    value = lYear,
                    onValueChange = { v -> lYear = v.filter { it.isDigit() }.take(4) },
                    label = { Text("农历年") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1.2f)
                )
                OutlinedTextField(
                    value = lMonth,
                    onValueChange = { v -> lMonth = v.filter { it.isDigit() }.take(2) },
                    label = { Text("月") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = lDay,
                    onValueChange = { v -> lDay = v.filter { it.isDigit() }.take(2) },
                    label = { Text("日") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(4.dp))
            val result = remember(lYear, lMonth, lDay) {
                val y = lYear.toIntOrNull()
                val m = lMonth.toIntOrNull()
                val d = lDay.toIntOrNull()
                if (y != null && m != null && d != null && m in 1..12 && d in 1..30 && y in 1900..2100) {
                    runCatching { AlmanacEngine.lunarBirthdayToSolar(y, m, d) }.getOrNull()
                } else null
            }
            if (result != null) {
                val week = "星期" + "日一二三四五六"[result.dayOfWeek.value % 7]
                Text(
                    "公历 ${result.year}年${result.monthValue}月${result.dayOfMonth}日 $week",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Cinnabar
                )
            } else {
                Text("请输入有效的农历日期（1900–2100 年）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BaZiCard() {
    val ctx = LocalContext.current
    val darkPicker = isAppDarkTheme()
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var time by rememberSaveable { mutableStateOf(LocalTime.of(12, 0)) }
    val result = remember(date, time) {
        runCatching { BaZi.calc(date, time.hour, time.minute) }.getOrNull()
    }
    Block(title = "四柱五行简盘（传统文化参考）") {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("出生", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "${date.year}-${"%02d".format(date.monthValue)}-${"%02d".format(date.dayOfMonth)}",
                fontSize = 13.sp, color = Cinnabar, fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .clickable {
                        showAppDatePicker(ctx, date, darkPicker) { d -> date = d }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Text(
                "%02d:%02d".format(time.hour, time.minute),
                fontSize = 13.sp, color = Cinnabar, fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
                    .clickable {
                        showAppTimePicker(ctx, time.hour, time.minute, darkPicker) { h, m -> time = LocalTime.of(h, m) }
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            )
            Text("时辰", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (result == null) {
            Text("请输入有效的出生日期", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@Block
        }
        Spacer(Modifier.height(8.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("年柱" to result.yearPillar, "月柱" to result.monthPillar, "日柱" to result.dayPillar, "时柱" to result.timePillar).forEach { (label, pillar) ->
                Column(
                    modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)).padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(label, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(pillar, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            BaZi.ELEMENTS.forEach { e ->
                val count = result.wuXing[e] ?: 0
                Text(
                    "$e $count",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "日主 ${result.dayMaster}${result.dayMasterElement} · 属${result.zodiac} · 农历${result.lunarText}",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "纳音：" + result.naYin.joinToString(" · ") { "${it.first}${it.second}" },
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(4.dp))
        Text("仅按历法换算展示干支与五行个数，不代表任何吉凶判断。", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun DatePickChip(date: LocalDate, onClick: () -> Unit) {
    Text(
        "${date.year}-${"%02d".format(date.monthValue)}-${"%02d".format(date.dayOfMonth)}",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = Cinnabar,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 9.dp)
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsCard(prefs: Prefs, refresh: Int, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    val remindPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) runCatching { ReminderScheduler.rescheduleAll(ctx) }
    }
    fun requestNotifIfNeeded() {
        if (Build.VERSION.SDK_INT >= 33 && !ReminderScheduler.isNotificationGranted(ctx)) {
            runCatching { remindPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
        }
    }
    val weekStart = remember(refresh) { prefs.weekStart }
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val themeMode = remember(refresh) { prefs.themeMode }
    val palette = remember(refresh) { prefs.palette }
    val senior = remember(refresh) { prefs.seniorMode }
    val cellMode = remember(refresh) { prefs.cellMode }
    val remindersEnabled = remember(refresh) { prefs.remindersEnabled }
    val showHoliday = remember(refresh) { prefs.showHoliday }
    val myZodiac = remember(refresh) { prefs.myZodiac }
    val family = remember(refresh) { prefs.familyZodiacs.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet() }
    val remindFestival = remember(refresh) { prefs.remindFestival }
    val leapCelebrate = remember(refresh) { prefs.leapMonthCelebrate }

    Block(title = "设置") {
        SettingRow(label = "每周起始日") {
            FilterChip(selected = weekStart == 1, onClick = { prefs.weekStart = 1; onChanged() }, label = { Text("周一", fontSize = 12.sp) })
            FilterChip(selected = weekStart == 7, onClick = { prefs.weekStart = 7; onChanged() }, label = { Text("周日", fontSize = 12.sp) })
        }
        SettingRow(label = "干支年切点") {
            FilterChip(selected = !byLiChun, onClick = { prefs.byLiChun = false; onChanged() }, label = { Text("正月初一", fontSize = 12.sp) })
            FilterChip(selected = byLiChun, onClick = { prefs.byLiChun = true; onChanged() }, label = { Text("立春", fontSize = 12.sp) })
        }
        SettingRow(label = "主题外观") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FilterChip(selected = themeMode == "system", onClick = { prefs.themeMode = "system"; onChanged() }, label = { Text("跟随系统", fontSize = 12.sp) })
                FilterChip(selected = themeMode == "light", onClick = { prefs.themeMode = "light"; onChanged() }, label = { Text("浅色", fontSize = 12.sp) })
                FilterChip(selected = themeMode == "dark", onClick = { prefs.themeMode = "dark"; onChanged() }, label = { Text("深色", fontSize = 12.sp) })
            }
        }
        SettingRow(label = "主题配色") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                PALETTES.forEach { p ->
                    FilterChip(selected = palette == p.id, onClick = { prefs.palette = p.id; onChanged() }, label = { Text(p.label, fontSize = 12.sp) })
                }
            }
        }
        Text(
            PALETTES.firstOrNull { it.id == palette }?.desc ?: "",
            fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp)
        )
        SettingRow(label = "长辈模式（放大字体 + 高对比度）") {
            Switch(checked = senior, onCheckedChange = { prefs.seniorMode = it; onChanged() })
        }
        SettingRow(label = "日历格显示") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FilterChip(selected = cellMode == "festival", onClick = { prefs.cellMode = "festival"; onChanged() }, label = { Text("节日节气优先", fontSize = 12.sp) })
                FilterChip(selected = cellMode == "lunar", onClick = { prefs.cellMode = "lunar"; onChanged() }, label = { Text("农历优先", fontSize = 12.sp) })
                FilterChip(selected = cellMode == "minimal", onClick = { prefs.cellMode = "minimal"; onChanged() }, label = { Text("仅公历", fontSize = 12.sp) })
            }
        }
        SettingRow(label = "显示休/班角标") {
            Switch(checked = showHoliday, onCheckedChange = { prefs.showHoliday = it; onChanged() })
        }
        SettingRow(label = "我的生肖（黄历自动提示「今日冲你」）") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                FilterChip(selected = myZodiac.isEmpty(), onClick = { prefs.myZodiac = ""; onChanged() }, label = { Text("不设置", fontSize = 12.sp) })
                ZhiJi.ZODIACS.forEach { z ->
                    FilterChip(selected = myZodiac == z, onClick = { prefs.myZodiac = if (myZodiac == z) "" else z; onChanged() }, label = { Text(z, fontSize = 12.sp) })
                }
            }
        }
        SettingRow(label = "家人生肖（可多选，冲煞时一并提醒）") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                ZhiJi.ZODIACS.forEach { z ->
                    FilterChip(
                        selected = z in family,
                        onClick = {
                            val next = if (z in family) family - z else family + z
                            prefs.familyZodiacs = next.joinToString(",")
                            onChanged()
                        },
                        label = { Text(z, fontSize = 12.sp) }
                    )
                }
            }
        }
        SettingRow(label = "农历生日遇闰月") {
            FilterChip(selected = leapCelebrate, onClick = { prefs.leapMonthCelebrate = true; onChanged() }, label = { Text("闰月年按闰月过", fontSize = 12.sp) })
            FilterChip(selected = !leapCelebrate, onClick = { prefs.leapMonthCelebrate = false; onChanged() }, label = { Text("一律按平月过", fontSize = 12.sp) })
        }
        SettingRow(label = "节气 / 传统节日 / 法定假日提前一天提醒（每天 9:00 检查）") {
            Switch(checked = remindFestival, onCheckedChange = {
                prefs.remindFestival = it
                if (it) { requestNotifIfNeeded(); ReminderScheduler.scheduleFestivalCheck(ctx) } else ReminderScheduler.cancelFestivalCheck(ctx)
                onChanged()
            })
        }
        SettingRow(label = "日程提醒总开关") {
            Switch(checked = remindersEnabled, onCheckedChange = {
                prefs.remindersEnabled = it
                if (it) requestNotifIfNeeded()
                ReminderScheduler.rescheduleAll(ctx)
                onChanged()
            })
        }
        SettingRow(label = "提醒可靠性") {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(onClick = { ReminderScheduler.openNotificationSettings(ctx) }) { Text("通知设置", fontSize = 12.sp) }
                OutlinedButton(onClick = { ReminderScheduler.openBatterySettings(ctx) }) { Text("电池优化", fontSize = 12.sp) }
                OutlinedButton(onClick = { ReminderScheduler.openExactAlarmSettings(ctx) }) { Text("精准闹钟", fontSize = 12.sp) }
            }
        }
        Text(
            "节假日数据覆盖：" + HolidayRepo.yearRange().let { if (it.isEmpty()) "暂无" else "$it 年" },
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SettingRow(label: String, controls: @Composable () -> Unit) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(label, fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            controls()
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f), modifier = Modifier.padding(top = 6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackupCard(prefs: Prefs, onChanged: () -> Unit) {
    val ctx = LocalContext.current
    var pendingImport by remember { mutableStateOf<BackupManager.BackupPayload?>(null) }
    var confirmRestore by remember { mutableStateOf(false) }
    var hasSnap by remember { mutableStateOf(BackupManager.hasSnapshot(ctx)) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            runCatching {
                val data = BackupManager.exportJson(ctx).toByteArray(Charsets.UTF_8)
                val out = ctx.contentResolver.openOutputStream(uri) ?: throw java.io.IOException("无法打开目标位置写入")
                out.use { stream ->
                    stream.write(data)
                    stream.flush()
                }
            }.onSuccess { Toast.makeText(ctx, "备份已导出，请妥善保管文件", Toast.LENGTH_SHORT).show() }
                .onFailure { Toast.makeText(ctx, "导出失败：${it.message ?: "未知原因"}", Toast.LENGTH_SHORT).show() }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                val input = ctx.contentResolver.openInputStream(uri) ?: throw java.io.IOException("无法读取所选文件")
                val text = input.bufferedReader(Charsets.UTF_8).use { it.readText() }
                BackupManager.parseBackup(text)
            }.onSuccess { payload ->
                pendingImport = payload
            }.onFailure {
                Toast.makeText(ctx, "无法导入：${it.message ?: "备份文件无效"}", Toast.LENGTH_LONG).show()
            }
        }
    }

    Block(title = "本地备份与恢复（不联网）") {
        Text(
            "把日程、纪念日、倒数日、生日与全部设置导出为一个 JSON 文件，换机或重装后可恢复。本应用不参与系统云备份。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilledTonalButton(onClick = {
                val d = LocalDate.now()
                exportLauncher.launch("huangli-backup-${d.year}${"%02d".format(d.monthValue)}${"%02d".format(d.dayOfMonth)}.json")
            }) { Text("导出备份") }
            OutlinedButton(onClick = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) }) { Text("导入备份") }
            if (hasSnap) {
                OutlinedButton(onClick = { confirmRestore = true }) { Text("撤销上次导入", fontSize = 12.sp) }
            }
        }
    }

    pendingImport?.let { payload ->
        val curCount = remember(pendingImport) { EventStore.load(ctx).size }
        val timeText = payload.exportedAt?.let {
            runCatching { SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date(it)) }.getOrNull()
        }
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            title = { Text("确认导入备份？", fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    buildString {
                        append("当前共有 $curCount 条日程，备份中有 ${payload.events.size} 条日程。")
                        if (timeText != null) append("\n备份导出时间：$timeText")
                        if (payload.hasPrefs) append("\n同时恢复备份内的应用设置。")
                        append("\n\n导入会覆盖现有日程与设置；系统会先自动保存当前数据的快照，导入后可在「本地备份」点「撤销上次导入」恢复。")
                    },
                    lineHeight = 21.sp
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val n = BackupManager.importPayload(ctx, payload)
                        ReminderScheduler.rescheduleAll(ctx)
                        n
                    }.onSuccess { n ->
                        hasSnap = true
                        pendingImport = null
                        onChanged()
                        Toast.makeText(ctx, "已导入 $n 条日程与设置", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        pendingImport = null
                        Toast.makeText(ctx, "导入失败，已恢复原数据：${it.message ?: ""}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("确认导入") }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("取消") } }
        )
    }

    if (confirmRestore) {
        AlertDialog(
            onDismissRequest = { confirmRestore = false },
            title = { Text("恢复到上次导入前的数据？", fontWeight = FontWeight.Bold) },
            text = { Text("将把日程与设置恢复为最近一次导入备份前的快照，当前在导入后新增或修改的日程会被覆盖。") },
            confirmButton = {
                TextButton(onClick = {
                    runCatching {
                        val n = BackupManager.restoreSnapshot(ctx)
                        ReminderScheduler.rescheduleAll(ctx)
                        n
                    }.onSuccess { n ->
                        confirmRestore = false
                        onChanged()
                        Toast.makeText(ctx, "已恢复导入前数据（$n 条日程）", Toast.LENGTH_SHORT).show()
                    }.onFailure {
                        confirmRestore = false
                        Toast.makeText(ctx, "恢复失败：${it.message ?: ""}", Toast.LENGTH_LONG).show()
                    }
                }) { Text("确认恢复") }
            },
            dismissButton = { TextButton(onClick = { confirmRestore = false }) { Text("取消") } }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutCard() {
    val uri = LocalUriHandler.current
    var dialog by remember { mutableStateOf<String?>(null) }
    Block(title = "关于${AppInfo.APP_CN}") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_logo),
                contentDescription = "${AppInfo.APP_CN} LOGO",
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(15.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(AppInfo.APP_CN, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                Text("${AppInfo.APP_EN} · 离线万年历与传统黄历", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）· 构建于 ${AppInfo.BUILD_DATE}", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "一款完全离线的开源万年历：公历/农历/干支/节气/法定节假日、每日黄历、十二时辰吉凶、择吉、日程提醒、农历生日与桌面小组件。不申请网络权限、不参与云端备份，日程与设置仅保存在本机；换机或重装请使用上方「本地备份与恢复」。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text("联系邮箱（点击发邮件）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            AppInfo.EMAIL,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { runCatching { uri.openUri("mailto:${AppInfo.EMAIL}") } }
        )
        Spacer(Modifier.height(6.dp))
        Text("开源地址（点击在浏览器打开）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            AppInfo.REPO,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { runCatching { uri.openUri(AppInfo.REPO) } }
        )
        Spacer(Modifier.height(6.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            OutlinedButton(onClick = { dialog = "changelog" }) { Text("更新日志", fontSize = 12.sp) }
            OutlinedButton(onClick = { dialog = "license" }) { Text("开源许可", fontSize = 12.sp) }
            OutlinedButton(onClick = { runCatching { uri.openUri(AppInfo.ISSUES) } }) { Text("问题反馈", fontSize = 12.sp) }
        }
        Spacer(Modifier.height(6.dp))
        Text("开源致谢", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "· lunar-java（Copyright 6tail，MIT License）— 农历、黄历、干支、节气、时辰吉凶\n" +
                "· holiday-cn（Copyright NateScarlet，MIT License）— 中国法定节假日与调休数据\n" +
                "· Jetpack Compose / AndroidX（Apache-2.0）\n" +
                "· 本应用以 Apache-2.0 协议开源",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Text("免责声明", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "本应用永久免费、无广告、无内购、无账号。黄历、宜忌、冲煞、时辰吉凶、择吉结果、四柱五行简盘等均来源于传统民俗文化与公开历法算法，仅供传统文化参考与娱乐，不构成医疗、法律、投资、婚嫁、出行等任何现实决策依据，请理性看待、切勿迷信。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    when (dialog) {
        "changelog" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("更新日志", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(AppInfo.CHANGELOG, fontSize = 12.sp, lineHeight = 19.sp)
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("关闭") } }
        )
        "license" -> AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("开源许可", fontWeight = FontWeight.Bold) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        "${AppInfo.APP_CN} ${AppInfo.APP_EN}\nCopyright 2026 looomix\n\n" +
                            "本应用以 ${AppInfo.LICENSE} 开源。你可以在遵守该协议的前提下自由使用、修改与分发。\n\n" +
                            "第三方组件：\n· lunar-java（Copyright 6tail，MIT License）\n· holiday-cn（Copyright NateScarlet，MIT License）\n· AndroidX / Jetpack Compose / Material Components（Apache-2.0）\n\n" +
                            "本应用为干净室（clean-room）独立实现：未使用、未反编译、未复制任何第三方闭源应用的代码、资源、字体、文案或界面素材。\n\n" +
                            "LOGO 采用字体轮廓转矢量绘制（Noto Serif CJK，SIL Open Font License 1.1）。",
                        fontSize = 12.sp, lineHeight = 19.sp
                    )
                }
            },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("关闭") } }
        )
    }
}
