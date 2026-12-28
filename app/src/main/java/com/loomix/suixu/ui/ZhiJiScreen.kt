package com.loomix.suixu.ui

import android.app.DatePickerDialog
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.ZhiJi
import com.loomix.suixu.core.ZhiJiResult
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.JiRed
import com.loomix.suixu.ui.theme.YiGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ZhiJiScreen(
    prefs: Prefs,
    refresh: Int,
    onOpenDetail: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val byLiChun = remember(refresh) { prefs.byLiChun }

    var selectedKeys by remember { mutableStateOf(setOf<String>()) }
    var rangeDays by remember { mutableIntStateOf(30) }
    var startDate by remember { mutableStateOf(today) }
    var zodiac by remember(refresh) { mutableStateOf(prefs.avoidZodiac) }

    var results by remember { mutableStateOf<List<ZhiJiResult>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }

    LaunchedEffect(selectedKeys, rangeDays, startDate, zodiac, byLiChun, refresh) {
        if (selectedKeys.isEmpty()) {
            results = emptyList()
            searching = false
            return@LaunchedEffect
        }
        searching = true
        val sel = ZhiJi.ITEMS.filter { it.key in selectedKeys }
        val end = startDate.plusDays(rangeDays.toLong() - 1)
        results = withContext(Dispatchers.Default) {
            runCatching { ZhiJi.search(startDate, end, sel, zodiac.takeIf { it.isNotEmpty() }, byLiChun, 30) }
                .getOrDefault(emptyList())
        }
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
                                        selectedKeys = if (item.key in selectedKeys) selectedKeys - item.key else selectedKeys + item.key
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
                                    DatePickerDialog(
                                        ctx,
                                        { _, y, m, day -> startDate = LocalDate.of(y, m + 1, day) },
                                        startDate.year,
                                        startDate.monthValue - 1,
                                        startDate.dayOfMonth
                                    ).show()
                                }
                                .padding(vertical = 4.dp)
                        ) {
                            Text("起始日期：", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("${startDate.year}-${String.format("%02d", startDate.monthValue)}-${String.format("%02d", startDate.dayOfMonth)}", fontSize = 13.sp, color = Cinnabar, fontWeight = FontWeight.Medium)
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
            }
        }

        items(results, key = { it.almanac.date.toEpochDay() }) { r ->
            ResultCard(r = r, onClick = { onOpenDetail(r.almanac.date) })
        }

        item {
            Text(
                "择吉结果依据传统通书规则计算，仅供传统文化参考",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(12.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ResultCard(r: ZhiJiResult, onClick: () -> Unit) {
    val d = r.almanac.date
    val week = r.almanac.weekCn.removePrefix("星期")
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
                val warn = r.warnings.firstOrNull()
                if (warn != null) {
                    Text(warn, fontSize = 11.sp, color = if (warn.contains("黑道") || warn.contains("冲破")) JiRed else MaterialTheme.colorScheme.onSurfaceVariant, lineHeight = 15.sp)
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
