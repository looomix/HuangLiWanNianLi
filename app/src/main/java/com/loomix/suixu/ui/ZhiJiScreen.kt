package com.loomix.suixu.ui

import android.widget.Toast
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.ZhiJi
import com.loomix.suixu.core.ZhiJiResult
import com.loomix.suixu.data.EventItem
import com.loomix.suixu.data.EventStore
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.JiRed
import com.loomix.suixu.ui.theme.YiGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class DayScore(val date: LocalDate, val result: ZhiJiResult?)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZhiJiScreen(
    prefs: Prefs,
    refresh: Int,
    today: LocalDate = LocalDate.now(),
    onOpenDetail: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val myZodiac = remember(refresh) { prefs.myZodiac }
    val isAppDarkThemeState = isAppDarkTheme()

    var selectedCsv by rememberSaveable { mutableStateOf("") }
    val selectedKeys = selectedCsv.split(',').filter { it.isNotEmpty() }.toSet()
    var rangeDays by rememberSaveable { mutableIntStateOf(30) }
    var startDateEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val startDate = LocalDate.ofEpochDay(startDateEpoch)
    var zodiac by rememberSaveable { mutableStateOf(prefs.avoidZodiac.ifEmpty { prefs.myZodiac }) }
    var heatMode by rememberSaveable { mutableStateOf(false) }

    var results by remember { mutableStateOf<List<ZhiJiResult>>(emptyList()) }
    var dayScores by remember { mutableStateOf<List<DayScore>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var prefill by remember { mutableStateOf<Pair<LocalDate, String>?>(null) }

    LaunchedEffect(selectedKeys, rangeDays, startDate, zodiac, byLiChun, refresh) {
        if (selectedKeys.isEmpty()) {
            results = emptyList()
            dayScores = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        val sel = ZhiJi.ITEMS.filter { it.key in selectedKeys }
        val end = startDate.plusDays(rangeDays.toLong() - 1)
        val avoid = zodiac.takeIf { it.isNotEmpty() }
        val outcome = withContext(Dispatchers.Default) {
            runCatching {
                val scores = ArrayList<DayScore>()
                var d = startDate
                while (!d.isAfter(end)) {
                    val a = AlmanacEngine.day(d, byLiChun)
                    val r = ZhiJi.evaluate(a, sel, avoid)
                    scores += DayScore(d, r)
                    d = d.plusDays(1)
                }
                val sorted = scores.mapNotNull { it.result }
                    .sortedWith(compareByDescending<ZhiJiResult> { it.score }.thenBy { it.almanac.date })
                    .take(30)
                scores.toList() to sorted
            }.getOrNull()
        }
        dayScores = outcome?.first ?: emptyList()
        results = outcome?.second ?: emptyList()
        searching = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(vertical = 8.dp)
    ) {
        item {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(
                    "择吉",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 4.dp, top = 4.dp)
                )
                Text(
                    "按传统黄历宜忌、黄道吉日、建除十二神与星宿综合评分",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp, top = 2.dp, bottom = 8.dp)
                )

                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Text("要办什么事（可多选）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(6.dp))
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            ZhiJi.ITEMS.forEach { item ->
                                FilterChip(
                                    selected = item.key in selectedKeys,
                                    onClick = {
                                        val next = if (item.key in selectedKeys) selectedKeys - item.key else selectedKeys + item.key
                                        selectedCsv = next.sorted().joinToString(",")
                                    },
                                    label = { Text(item.label, fontSize = 13.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Text("查找范围", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            listOf(7 to "7天内", 30 to "30天内", 90 to "90天内").forEach { (d, label) ->
                                FilterChip(
                                    selected = rangeDays == d,
                                    onClick = { rangeDays = d },
                                    label = { Text(label, fontSize = 13.sp) },
                                    modifier = Modifier.padding(end = 4.dp)
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    showAppDatePicker(ctx, startDate, isAppDarkThemeState) { d -> startDateEpoch = d.toEpochDay() }
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text("起始日期：", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${startDate.year}-${"%02d".format(startDate.monthValue)}-${"%02d".format(startDate.dayOfMonth)}", fontSize = 13.sp, color = Cinnabar, fontWeight = FontWeight.Medium)
                            Spacer(Modifier.width(6.dp))
                            Text("修改", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                        }

                        Spacer(Modifier.height(4.dp))
                        Text("回避生肖（冲生肖的日子不推荐）", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilterChip(
                                selected = zodiac.isEmpty(),
                                onClick = { zodiac = ""; prefs.avoidZodiac = "" },
                                label = { Text("不限", fontSize = 12.sp) }
                            )
                            ZhiJi.ZODIACS.forEach { z ->
                                FilterChip(
                                    selected = zodiac == z,
                                    onClick = {
                                        zodiac = if (zodiac == z) "" else z
                                        prefs.avoidZodiac = zodiac
                                    },
                                    label = { Text(z, fontSize = 12.sp) }
                                )
                            }
                        }
                        if (myZodiac.isNotEmpty() && zodiac != myZodiac) {
                            Text(
                                "提示：已按你的生肖「$myZodiac」优先回避相冲日" + if (zodiac.isNotEmpty() && zodiac != myZodiac) "（当前手动选择了「$zodiac」）" else "",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        when {
                            selectedKeys.isEmpty() -> "请先选择事项"
                            searching -> "正在推算…"
                            results.isEmpty() -> "范围内没有合适的吉日，可放宽范围或换事项"
                            else -> "推荐 ${results.size} 个吉日（按匹配度排序）"
                        },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    if (searching) CircularProgressIndicator(modifier = Modifier.width(18.dp).height(18.dp), strokeWidth = 2.dp)
                }
                Spacer(Modifier.height(4.dp))

                if (selectedKeys.isNotEmpty() && !searching && results.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilterChip(selected = !heatMode, onClick = { heatMode = false }, label = { Text("列表", fontSize = 12.sp) })
                        Spacer(Modifier.width(6.dp))
                        FilterChip(selected = heatMode, onClick = { heatMode = true }, label = { Text("热力图", fontSize = 12.sp) })
                        Spacer(Modifier.width(8.dp))
                        Text("色块越深表示匹配度越高，灰格为相冲或命中忌", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(6.dp))
                }
            }
        }

        if (selectedKeys.isNotEmpty() && heatMode && !searching && dayScores.isNotEmpty()) {
            item {
                HeatMapCard(
                    scores = dayScores,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp),
                    onPick = onOpenDetail
                )
            }
        }

        if (selectedKeys.isNotEmpty() && !searching && results.isEmpty()) {
            item {
                EmptyState(
                    title = "这段时间没有合适的吉日",
                    subtitle = "可以试试：\n· 把查找范围放宽到 90 天\n· 减少或更换所选事项\n· 调整回避生肖或起始日期"
                )
            }
        }

        if (!heatMode) {
            items(results, key = { it.almanac.date.toEpochDay() }) { r ->
                ResultCard(
                    r = r,
                    onClick = { onOpenDetail(r.almanac.date) },
                    onRemind = { prefill = r.almanac.date to "吉日 · " + selectedKeys.mapNotNull { k -> ZhiJi.itemByKey(k)?.label }.joinToString("/") }
                )
            }
        }

        item {
            Text(
                "择吉结果依据传统通书规则计算，仅供传统文化参考",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                textAlign = TextAlign.Center
            )
        }
    }

    prefill?.let { (date, title) ->
        AddEventDialog(
            onDismiss = { prefill = null },
            initialTitle = title,
            initialDate = date,
            onSave = { item ->
                val toSave = if (item.type == EventStore.TYPE_BIRTHDAY && item.lunar) {
                    val (m, d) = AlmanacEngine.solarToLunar(item.parsedDate())
                    item.copy(lunarMonth = kotlin.math.abs(m), lunarDay = d)
                } else item
                runCatching { EventStore.upsert(ctx, toSave) }
                    .onSuccess {
                        runCatching { ReminderScheduler.rescheduleAll(ctx) }
                        prefill = null
                        Toast.makeText(ctx, "已加入日程", Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { Toast.makeText(ctx, "保存失败：${it.message ?: "存储异常"}", Toast.LENGTH_SHORT).show() }
            }
        )
    }
}

/** 择吉热力图：按天显示色块，越深越吉，灰色 = 相冲/命中忌 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeatMapCard(scores: List<DayScore>, modifier: Modifier = Modifier, onPick: (LocalDate) -> Unit) {
    val maxScore = remember(scores) { scores.mapNotNull { it.result?.score }.maxOrNull() ?: 1 }
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(12.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                scores.forEach { ds ->
                    val r = ds.result
                    val bg: Color
                    val fg: Color
                    if (r == null) {
                        bg = MaterialTheme.colorScheme.surfaceVariant
                        fg = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    } else {
                        val ratio = (r.score.toFloat() / maxScore.coerceAtLeast(1)).coerceIn(0f, 1f)
                        bg = when {
                            r.score >= 8 -> Color(0xFF1F6B48)
                            r.score >= 5 -> Color(0xFF3E8A63).copy(alpha = 0.55f + 0.45f * ratio)
                            r.score >= 2 -> Color(0xFF6FAE88).copy(alpha = 0.45f + 0.4f * ratio)
                            else -> Color(0xFFA9C9B4).copy(alpha = 0.45f)
                        }
                        fg = if (r.score >= 5) Color.White else MaterialTheme.colorScheme.onBackground
                    }
                    Column(
                        modifier = Modifier
                            .width(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(bg)
                            .semantics(mergeDescendants = true) {
                                role = Role.Button
                                contentDescription = "${ds.date.year}年${ds.date.monthValue}月${ds.date.dayOfMonth}日，" + if (r == null) "不推荐，相冲或命中忌" else "择吉评分 ${r.score}"
                            }
                            .clickable { onPick(ds.date) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("${ds.date.monthValue}/${ds.date.dayOfMonth}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = fg)
                        Text(if (r == null) "—" else r.score.toString(), fontSize = 10.sp, color = fg)
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultCard(r: ZhiJiResult, onClick: () -> Unit, onRemind: () -> Unit) {
    val d = r.almanac.date
    val week = r.almanac.weekCn.removePrefix("星期")
    val goodHours = r.almanac.hours.filter { it.luck == "吉" }.take(2)
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clickable { onClick() }
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text("${d.monthValue}月", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Text("${d.dayOfMonth}", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Cinnabar)
                Text("周$week", fontSize = 11.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(r.almanac.lunarShort, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.onBackground)
                    Spacer(Modifier.width(6.dp))
                    Text("${r.almanac.zhiXing}日 · ${r.almanac.tianShen}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(3.dp))
                val good = r.hits.joinToString("、") { it.item.label }
                if (good.isNotEmpty()) {
                    Text("宜：$good", fontSize = 12.sp, color = YiGreen, lineHeight = 16.sp)
                }
                if (goodHours.isNotEmpty()) {
                    Text(
                        "吉时：" + goodHours.joinToString(" · ") { "${it.zhi}时 ${it.timeRange.substring(0, 5)}" },
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.tertiary,
                        lineHeight = 16.sp
                    )
                }
                val warn = r.warnings.firstOrNull()
                if (warn != null) {
                    Text(warn, fontSize = 11.sp, color = if (warn.contains("黑道") || warn.contains("冲破")) JiRed else MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp)
                }
                TextButton(onClick = onRemind, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 0.dp), modifier = Modifier.height(28.dp)) {
                    Text("设为提醒", fontSize = 12.sp)
                }
            }
            Spacer(Modifier.width(8.dp))
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${r.score}", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = if (r.score >= 6) YiGreen else MaterialTheme.colorScheme.onBackground)
                Text("匹配分", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
