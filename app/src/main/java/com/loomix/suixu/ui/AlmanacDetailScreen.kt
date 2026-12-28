package com.loomix.suixu.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.DayAlmanac
import com.loomix.suixu.core.Glossary
import com.loomix.suixu.core.HourFortune
import com.loomix.suixu.core.WuHou
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.ui.theme.Cinnabar
import com.loomix.suixu.ui.theme.Gold
import com.loomix.suixu.ui.theme.JiRed
import com.loomix.suixu.ui.theme.YiGreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.LocalDateTime

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AlmanacDetailScreen(
    date: LocalDate,
    prefs: Prefs,
    refresh: Int,
    initialAnchor: String? = null,
    onBack: () -> Unit,
    onOpenDate: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val myZodiac = remember(refresh) { prefs.myZodiac }
    val familyZodiacs = remember(refresh) { prefs.familyZodiacs.split(",").map { it.trim() }.filter { it.isNotEmpty() }.toSet() }
    var clockNow by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000L)
            clockNow = LocalDateTime.now()
        }
    }
    val a = remember(date, refresh, clockNow) {
        AlmanacEngine.day(date, byLiChun, clockNow)
    }
    var dialogTerm by remember { mutableStateOf<String?>(null) }
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var anchors by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var anchorScrolled by remember(date) { mutableStateOf(false) }
    var lastDate by remember { mutableStateOf(date) }
    var sharing by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val anchorKeys = remember { listOf("yiji", "shensha", "wuhou", "hours", "misc") }
    val activeKey by remember {
        derivedStateOf {
            val offset = scrollState.value + with(density) { 72.dp.toPx().toInt() }
            val atBottom = scrollState.maxValue > 0 && scrollState.value >= scrollState.maxValue - 8
            val ordered = anchorKeys.mapNotNull { k -> anchors[k]?.let { k to it } }.sortedBy { it.second }
            when {
                ordered.isEmpty() -> null
                atBottom -> ordered.last().first
                else -> ordered.lastOrNull { it.second <= offset }?.first ?: ordered.first().first
            }
        }
    }

    // 锚点跳转只在进入时执行一次，避免后续布局刷新把用户拉回顶部锚点
    LaunchedEffect(initialAnchor, initialAnchor?.let { anchors[it] }) {
        val key = initialAnchor
        if (!anchorScrolled && !key.isNullOrEmpty()) {
            val target = anchors[key]
            if (target != null) {
                anchorScrolled = true
                scrollState.scrollTo(target.coerceIn(0, scrollState.maxValue))
            }
        }
    }

    // 前一天 / 后一天切换日期后回到顶部
    LaunchedEffect(date) {
        if (lastDate != date) {
            lastDate = date
            scrollState.scrollTo(0)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Column(Modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            "${a.weekCn} · 农历${a.lunarShort}",
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        enabled = !sharing,
                        onClick = {
                            sharing = true
                            scope.launch {
                                try {
                                    val uri = withContext(Dispatchers.IO) { PosterShare.generateShareUri(ctx, a) }
                                    PosterShare.openShare(ctx, uri, a)
                                } catch (e: Exception) {
                                    Toast.makeText(ctx, "生成分享图片失败：${e.message ?: "未知原因"}", Toast.LENGTH_SHORT).show()
                                } finally {
                                    sharing = false
                                }
                            }
                        }
                    ) {
                        if (sharing) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.Share, contentDescription = "分享黄历卡片", tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    IconButton(onClick = { onOpenDate(date.minusDays(1)) }) {
                        Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "前一天")
                    }
                    IconButton(onClick = { onOpenDate(date.plusDays(1)) }) {
                        Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "后一天")
                    }
                }
                // 锚点胶囊导航
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 2.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("yiji" to "宜忌", "shensha" to "神煞", "wuhou" to "物候", "hours" to "时辰", "misc" to "其他").forEach { (key, label) ->
                        val active = activeKey == key
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (active) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    val target = anchors[key] ?: 0
                                    scope.launch { scrollState.animateScrollTo(target.coerceIn(0, scrollState.maxValue)) }
                                }
                                .padding(horizontal = 12.dp, vertical = 5.dp)
                        ) {
                            Text(
                                label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .border(1.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(20.dp))
                            .clickable { dialogTerm = "黄历" }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text("词典", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(scrollState)
                .padding(bottom = 24.dp)
        ) {
            fun anchorMod(key: String): Modifier = Modifier.onGloballyPositioned { coords ->
                val absY = (coords.positionInParent().y + scrollState.value).toInt()
                if (anchors[key] != absY) anchors = anchors + (key to absY)
            }
            PersonalAlertCard(a = a, myZodiac = myZodiac, familyZodiacs = familyZodiacs)
            Box(anchorMod("top")) {
                HeaderCard(a = a, onTerm = { dialogTerm = it })
            }
            Box(anchorMod("yiji")) {
                YiJiCard(a = a, onTerm = { dialogTerm = it })
            }
            Box(anchorMod("shensha")) {
                ShenShaCard(a = a, onTerm = { dialogTerm = it })
            }
            Box(anchorMod("wuhou")) {
                WuHouCard(a = a, onTerm = { dialogTerm = it })
            }
            Box(anchorMod("hours")) {
                HoursCard(a = a, onTerm = { dialogTerm = it })
            }
            Box(anchorMod("misc")) {
                MiscCard(a = a, onTerm = { dialogTerm = it })
            }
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

/** 个人生肖冲煞提醒：今日冲我 / 冲家人 */
@Composable
private fun PersonalAlertCard(a: DayAlmanac, myZodiac: String, familyZodiacs: Set<String>) {
    val chong = a.chongShengXiao
    if (chong.isEmpty()) return
    val hitMe = myZodiac.isNotEmpty() && myZodiac == chong
    val hitFamily = chong in familyZodiacs
    if (!hitMe && !hitFamily) return
    val dayWord = if (a.date == LocalDate.now()) "今日" else "${a.date.monthValue}月${a.date.dayOfMonth}日"
    val msg = when {
        hitMe && hitFamily -> "${dayWord}冲${chong}：既冲你本人，也冲属${chong}的家人，重大事项建议另择吉日。"
        hitMe -> "${dayWord}冲${chong}，正冲你本人。行事宜稳妥，重大决策可参考「择吉」另选日子。"
        else -> "${dayWord}冲${chong}，冲属${chong}的家人，记得提醒 TA 行事宜稳。"
    }
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f))
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("冲", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp,
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(JiRed).padding(horizontal = 8.dp, vertical = 4.dp))
            Spacer(Modifier.width(10.dp))
            Text(msg, fontSize = 13.sp, lineHeight = 19.sp, color = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.weight(1f))
        }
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
                fontFamily = androidx.compose.ui.text.font.FontFamily.Serif,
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

/** 七十二候 · 每日物候卡片 */
@Composable
private fun WuHouCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    val jq = remember(a.date) { WuHou.currentJieQi(a.date) }
    val hou = a.wuHou
    if (hou.isEmpty() && jq.isEmpty()) return
    SectionCard(title = "物候" + if (jq.isNotEmpty()) " · $jq" else "") {
        if (hou.isNotEmpty()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.tertiaryContainer)
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text(hou, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onTertiaryContainer)
                }
                Spacer(Modifier.width(10.dp))
                Text("七十二候", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.height(8.dp))
            Text(
                WuHou.explain(hou) ?: "古人以五日为一候，用身边的草木鸟兽变化记录节气更替。",
                fontSize = 13.sp,
                lineHeight = 20.sp,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (jq.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    "当前节气：$jq（点击查看释义）",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onTerm(jq) }
                )
            }
        } else if (jq.isNotEmpty()) {
            Text("当前节气：$jq", fontSize = 13.sp, color = MaterialTheme.colorScheme.onBackground)
        }
    }
}

@Composable
private fun MiscCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    SectionCard(title = "其他") {
        InfoRow("胎神占方", a.taiShen, onClick = { onTerm("胎神") })
        InfoRow("彭祖百忌", listOf(a.pengZuGan, a.pengZuZhi).filter { it.isNotEmpty() }.joinToString("；"), onClick = { onTerm("彭祖百忌") })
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HoursCard(a: DayAlmanac, onTerm: (String) -> Unit) {
    val goodHours = a.hours.filter { it.luck == "吉" }
    SectionCard(title = "时辰吉凶") {
        // 今日吉时速览
        Row(verticalAlignment = Alignment.Top) {
            Text("当日吉时", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
            if (goodHours.isEmpty()) {
                Text("当日无标注吉时", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
            } else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    goodHours.take(4).forEach { h ->
                        TermChip(
                            text = "${h.zhi}时 ${h.timeRange.substring(0, 5)}",
                            textColor = MaterialTheme.colorScheme.tertiary,
                            bg = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.85f)
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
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
