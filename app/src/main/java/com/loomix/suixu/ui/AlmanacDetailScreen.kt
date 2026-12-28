package com.loomix.suixu.ui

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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.DayAlmanac
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.HourFortune
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.Gold
import com.loomix.suixu.ui.theme.JiRed
import com.loomix.suixu.ui.theme.YiGreen
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlmanacDetailScreen(
    date: LocalDate,
    prefs: Prefs,
    refresh: Int,
    onBack: () -> Unit,
    onOpenDate: (LocalDate) -> Unit
) {
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val a = remember(date, refresh) {
        AlmanacEngine.day(date, byLiChun, LocalDateTime.now())
    }
    var dialogTerm by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Filled.ArrowBack, contentDescription = "返回", tint = MaterialTheme.colorScheme.onBackground)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        "${date.year}年${date.monthValue}月${date.dayOfMonth}日",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        "${a.weekCn} · 农历${a.lunarShort}",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = { onOpenDate(date.minusDays(1)) }) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "前一天")
                }
                IconButton(onClick = { onOpenDate(date.plusDays(1)) }) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "后一天")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            HeaderCard(a = a, onTerm = { dialogTerm = it })
            YiJiCard(a = a, onTerm = { dialogTerm = it })
            ShenShaCard(a = a, onTerm = { dialogTerm = it })
            MiscCard(a = a, onTerm = { dialogTerm = it })
            HoursCard(a = a, onTerm = { dialogTerm = it })
            Text(
                "黄历内容为传统文化参考，不构成任何决策依据",
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp),
                textAlign = TextAlign.Center,
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    dialogTerm?.let { term ->
        GlossaryDialog(term = term, onDismiss = { dialogTerm = null })
    }
}

@Composable
fun GlossaryDialog(term: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(term, fontWeight = FontWeight.Bold) },
        text = {
            Text(
                Glossary.explain(term) ?: "这是传统黄历中的用语，本地词典暂未收录详细释义。",
                lineHeight = 22.sp
            )
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("知道了") } }
    )
}

@Composable
private fun SectionCard(title: String? = null, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.fillMaxWidth().padding(14.dp)) {
            if (title != null) {
                Text(
                    title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(8.dp))
            }
            content()
        }
    }
}

@Composable
private fun TermChip(
    text: String,
    textColor: Color = MaterialTheme.colorScheme.onBackground,
    bg: Color = MaterialTheme.colorScheme.surfaceVariant,
    onClick: (() -> Unit)? = null
) {
    val base = Modifier
        .clip(RoundedCornerShape(8.dp))
        .background(bg)
    Box(
        modifier = (if (onClick != null) base.clickable { onClick() } else base)
            .padding(horizontal = 9.dp, vertical = 4.dp)
    ) {
        Text(text, fontSize = 13.sp, color = textColor, lineHeight = 16.sp)
    }
}

@Composable
private fun InfoRow(label: String, value: String, onClick: (() -> Unit)? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            fontSize = 13.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(76.dp)
        )
        Text(
            value.ifEmpty { "—" },
            fontSize = 13.sp,
            lineHeight = 19.sp,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.weight(1f).let { m ->
                if (onClick != null) m.clickable { onClick() } else m
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeaderCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    SectionCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                a.date.dayOfMonth.toString(),
                fontSize = 46.sp,
                fontWeight = FontWeight.Bold,
                color = Cinnabar
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${a.date.year}年${a.date.monthValue}月 · ${a.weekCn}", fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "农历${a.lunarYearCn}${a.lunarShort}",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                Text(
                    "属${a.zodiac} · ${a.ganZhiYear}年 ${a.ganZhiMonth}月 ${a.ganZhiDay}日",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val tags = buildList {
            a.jieQi.takeIf { it.isNotEmpty() }?.let { add("$it 节气") }
            addAll(a.festivals)
        }
        if (tags.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                tags.forEach { tag ->
                    val isJq = tag.endsWith(" 节气")
                    TermChip(
                        text = tag,
                        textColor = if (isJq) MaterialTheme.colorScheme.tertiary else Cinnabar,
                        bg = if (isJq) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            StatBox(
                label = "值神",
                value = a.tianShen,
                accent = if (a.tianShenLuck == "吉") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                sub = "${a.tianShenType}·${a.tianShenLuck}",
                modifier = Modifier.weight(1f),
                onClick = { onTerm(a.tianShen) }
            )
            StatBox(
                label = "建除",
                value = "${a.zhiXing}日",
                accent = MaterialTheme.colorScheme.onBackground,
                sub = "十二建星",
                modifier = Modifier.weight(1f),
                onClick = { onTerm(a.zhiXing) }
            )
            StatBox(
                label = "星宿",
                value = "${a.xiu}宿",
                accent = if (a.xiuLuck == "吉") MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary,
                sub = a.xiuLuck.ifEmpty { "平" },
                modifier = Modifier.weight(1f),
                onClick = { onTerm(a.xiu) }
            )
        }

        Spacer(Modifier.height(8.dp))
        InfoRow("冲煞", "冲${a.chongDesc} 煞${a.sha}" + if (a.chongShengXiao.isNotEmpty()) "（冲${a.chongShengXiao}）" else "", onClick = { onTerm("冲煞") })
        InfoRow("纳音", a.naYin, onClick = { onTerm("纳音") })
    }
}

@Composable
private fun StatBox(
    label: String,
    value: String,
    accent: Color,
    sub: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
            .clickable { onClick() }
            .padding(vertical = 8.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(label, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = accent)
        Text(sub, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YiJiCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    SectionCard {
        YiJiRow(
            badge = "宜",
            badgeBg = YiGreen,
            items = a.yi,
            itemColor = MaterialTheme.colorScheme.tertiary,
            itemBg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f),
            emptyText = "诸事不宜",
            onTerm = onTerm
        )
        Spacer(Modifier.height(10.dp))
        YiJiRow(
            badge = "忌",
            badgeBg = JiRed,
            items = a.ji,
            itemColor = MaterialTheme.colorScheme.primary,
            itemBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
            emptyText = "百无禁忌",
            onTerm = onTerm
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun YiJiRow(
    badge: String,
    badgeBg: Color,
    items: List<String>,
    itemColor: Color,
    itemBg: Color,
    emptyText: String,
    onTerm: (String) -> Unit
) {
    Row(verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .background(badgeBg)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        ) {
            Text(badge, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
        Spacer(Modifier.width(10.dp))
        if (items.isEmpty()) {
            Text(emptyText, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
        } else {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                items.forEach { item ->
                    TermChip(text = item, textColor = itemColor, bg = itemBg, onClick = { onTerm(item) })
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShenShaCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    if (a.jiShen.isEmpty() && a.xiongSha.isEmpty()) return
    SectionCard(title = "神煞") {
        if (a.jiShen.isNotEmpty()) {
            Text("吉神宜趋", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                a.jiShen.forEach { TermChip(text = it, textColor = MaterialTheme.colorScheme.tertiary, bg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f), onClick = { onTerm(it) }) }
            }
            Spacer(Modifier.height(10.dp))
        }
        if (a.xiongSha.isNotEmpty()) {
            Text("凶煞宜忌", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                a.xiongSha.forEach { TermChip(text = it, textColor = MaterialTheme.colorScheme.primary, bg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f), onClick = { onTerm(it) }) }
            }
        }
    }
}

@Composable
private fun MiscCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    SectionCard(title = "其他") {
        InfoRow("胎神占方", a.taiShen, onClick = { onTerm("胎神") })
        InfoRow("彭祖百忌", listOf(a.pengZuGan, a.pengZuZhi).filter { it.isNotEmpty() }.joinToString("；"), onClick = { onTerm("彭祖百忌") })
        if (a.wuHou.isNotEmpty()) InfoRow("七十二候", a.wuHou, onClick = { onTerm("物候") })
        if (a.yueXiang.isNotEmpty()) InfoRow("月相", a.yueXiang, onClick = { onTerm("月相") })
        InfoRow(
            "吉神方位",
            buildList {
                if (a.xiDesc.isNotEmpty()) add("喜神 ${a.xiDesc}")
                if (a.fuDesc.isNotEmpty()) add("福神 ${a.fuDesc}")
                if (a.caiDesc.isNotEmpty()) add("财神 ${a.caiDesc}")
                if (a.yangGuiDesc.isNotEmpty()) add("阳贵 ${a.yangGuiDesc}")
                if (a.yinGuiDesc.isNotEmpty()) add("阴贵 ${a.yinGuiDesc}")
            }.joinToString(" · ")
        )
    }
}

@Composable
private fun HoursCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    SectionCard(title = "时辰吉凶") {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            a.hours.forEach { h -> HourRow(h, onTerm) }
        }
    }
}

@Composable
private fun HourRow(h: HourFortune, onTerm: (String) -> Unit) {
    val luckColor = if (h.luck == "吉") YiGreen else JiRed
    val bg = if (h.isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 7.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "${h.zhi}时",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (h.isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.width(44.dp)
            )
            Text(h.ganZhi, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(44.dp))
            Text(h.timeRange, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f))
            Text(h.tianShen, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.clickable { onTerm(h.tianShen) }.padding(horizontal = 4.dp))
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(luckColor)
                    .padding(horizontal = 7.dp, vertical = 2.dp)
            ) {
                Text(h.luck, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            if (h.isCurrent) {
                Spacer(Modifier.width(4.dp))
                Text("当前", fontSize = 10.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            }
        }
        val detail = buildString {
            if (h.yi.isNotEmpty()) append("宜 ").append(h.yi.take(5).joinToString(" "))
            if (h.ji.isNotEmpty()) {
                if (isNotEmpty()) append("  ")
                append("忌 ").append(h.ji.take(5).joinToString(" "))
            }
            if (h.chongDesc.isNotEmpty()) {
                if (isNotEmpty()) append("  ")
                append("冲").append(h.chongDesc)
            }
            if (h.sha.isNotEmpty()) append(" 煞").append(h.sha)
        }
        if (detail.isNotEmpty()) {
            Text(
                detail,
                fontSize = 11.sp,
                lineHeight = 15.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 3.dp)
            )
        }
    }
}
