package com.loomix.suixu.ui

import android.app.DatePickerDialog
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.BuildConfig
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.HolidayRepo
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.ui.theme.Cinnabar
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

@Composable
fun MoreScreen(
    prefs: Prefs,
    refresh: Int,
    onChanged: () -> Unit,
    onOpenDetail: (LocalDate) -> Unit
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

        DateToolsCard()
        Spacer(Modifier.height(10.dp))
        SettingsCard(prefs = prefs, refresh = refresh, onChanged = onChanged)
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
private fun DateToolsCard() {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }

    // 1. 两日期相差
    var start by remember { mutableStateOf(today) }
    var end by remember { mutableStateOf(today.plusDays(30)) }
    // 2. N 天后
    var base by remember { mutableStateOf(today) }
    var nText by remember { mutableStateOf("100") }
    // 3. 农历转公历
    var lYear by remember { mutableStateOf(today.year.toString()) }
    var lMonth by remember { mutableStateOf("1") }
    var lDay by remember { mutableStateOf("1") }

    fun showPicker(initial: LocalDate, onPick: (LocalDate) -> Unit) {
        DatePickerDialog(
            ctx,
            { _, y, m, d -> onPick(LocalDate.of(y, m + 1, d)) },
            initial.year, initial.monthValue - 1, initial.dayOfMonth
        ).show()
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
            if (n != null) {
                val r = base.plusDays(n)
                val lite = remember(r) { AlmanacEngine.lite(r) }
                val week = "星期" + "日一二三四五六"[r.dayOfWeek.value % 7]
                Text(
                    "${r.year}年${r.monthValue}月${r.dayOfMonth}日 $week · 农历${lite.lunarMonthText}月${lite.lunarDayText}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Cinnabar
                )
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
                    color = Cinnabar,
                    modifier = Modifier.clickable { /* 结果直接展示 */ }
                )
            } else {
                Text("请输入有效的农历日期（1900–2100 年）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun DatePickChip(date: LocalDate, onClick: () -> Unit) {
    Text(
        "${date.year}-${String.format("%02d", date.monthValue)}-${String.format("%02d", date.dayOfMonth)}",
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = Cinnabar,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 6.dp)
    )
}

@Composable
private fun SettingsCard(prefs: Prefs, refresh: Int, onChanged: () -> Unit) {
    val weekStart = remember(refresh) { prefs.weekStart }
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val themeMode = remember(refresh) { prefs.themeMode }
    val remindersEnabled = remember(refresh) { prefs.remindersEnabled }
    val showHoliday = remember(refresh) { prefs.showHoliday }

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
            FilterChip(selected = themeMode == "system", onClick = { prefs.themeMode = "system"; onChanged() }, label = { Text("跟随系统", fontSize = 12.sp) })
            FilterChip(selected = themeMode == "light", onClick = { prefs.themeMode = "light"; onChanged() }, label = { Text("浅色", fontSize = 12.sp) })
            FilterChip(selected = themeMode == "dark", onClick = { prefs.themeMode = "dark"; onChanged() }, label = { Text("深色", fontSize = 12.sp) })
        }
        SettingRow(label = "显示休/班角标") {
            Switch(checked = showHoliday, onCheckedChange = { prefs.showHoliday = it; onChanged() })
        }
        SettingRow(label = "日程提醒") {
            Switch(checked = remindersEnabled, onCheckedChange = {
                prefs.remindersEnabled = it
                onChanged()
            })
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

@Composable
private fun AboutCard() {
    val uri = LocalUriHandler.current
    Block(title = "关于岁序") {
        Text("岁序 SuiXu · 离线万年历与传统黄历", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
        Text("版本 ${BuildConfig.VERSION_NAME}（${BuildConfig.VERSION_CODE}）", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(6.dp))
        Text(
            "一款完全离线的开源万年历：公历/农历/干支/节气/法定节假日、每日黄历、十二时辰吉凶、择吉、日程提醒、农历生日与桌面小组件。不申请网络权限，不收集任何数据，日程与设置仅保存在本机。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onBackground
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "开源地址（点击在浏览器打开）",
            fontSize = 12.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            "https://github.com/looomix/suixu",
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.clickable { runCatching { uri.openUri("https://github.com/looomix/suixu") } }
        )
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
            "本应用永久免费、无广告、无内购、无账号。黄历、宜忌、冲煞、时辰吉凶、择吉结果等均来源于传统民俗文化与公开历法算法，仅供传统文化参考与娱乐，不构成医疗、法律、投资、婚嫁、出行等任何现实决策依据，请理性看待、切勿迷信。",
            fontSize = 12.sp,
            lineHeight = 18.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
