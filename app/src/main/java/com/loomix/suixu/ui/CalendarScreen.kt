package com.loomix.suixu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.DayLite
import com.loomix.suixu.core.FestivalCountdown
import com.loomix.suixu.core.Festivals
import com.loomix.suixu.core.HolidayRepo
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.ui.theme.Cinnabar
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val START_YEAR = 1900
private const val END_YEAR = 2100
private const val TOTAL_MONTHS = (END_YEAR - START_YEAR + 1) * 12

private fun monthIndexOf(year: Int, month: Int): Int = (year - START_YEAR) * 12 + (month - 1)

/** 42 格月历的轻量摘要缓存，避免翻页重复计算 */
private object LiteCache {
    private val map = object : LinkedHashMap<LocalDate, DayLite>(512, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LocalDate, DayLite>?): Boolean = size > 900
    }

    @Synchronized
    fun get(date: LocalDate): DayLite = map.getOrPut(date) { AlmanacEngine.lite(date) }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun CalendarScreen(
    prefs: Prefs,
    refresh: Int,
    initialPage: Int,
    today: LocalDate = LocalDate.now(),
    onPageChanged: (Int) -> Unit,
    onOpenDetail: (LocalDate) -> Unit,
    onOpenSearch: () -> Unit
) {
    val weekStart = remember(refresh) { prefs.weekStart }
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val showHoliday = remember(refresh) { prefs.showHoliday }
    val cellMode = remember(refresh) { prefs.cellMode }

    val startPage = remember { if (initialPage in 0 until TOTAL_MONTHS) initialPage else monthIndexOf(today.year, today.monthValue) }
    val pagerState = rememberPagerState(initialPage = startPage, pageCount = { TOTAL_MONTHS })
    val scope = rememberCoroutineScope()
    var yearView by rememberSaveable { mutableStateOf(false) }
    var yearViewYear by rememberSaveable { mutableIntStateOf(today.year) }

    LaunchedEffect(pagerState.currentPage) { onPageChanged(pagerState.currentPage) }

    val page = pagerState.currentPage
    val year = START_YEAR + page / 12
    val month = page % 12 + 1
    val subtitle = remember(page, byLiChun) {
        runCatching {
            val mid = LocalDate.of(year, month, 15)
            val a = AlmanacEngine.day(mid, byLiChun)
            "${a.ganZhiYear}年 · ${a.ganZhiMonth}月"
        }.getOrDefault("")
    }
    val countdowns: List<FestivalCountdown> = remember(refresh, today) {
        runCatching { Festivals.upcoming(today, 120).filter { it.kind == "jieqi" || it.kind == "festival" }.distinctBy { it.name }.take(3) }
            .getOrDefault(emptyList())
    }

    if (yearView) {
        BackHandler { yearView = false }
        YearView(
            year = yearViewYear,
            onYearChange = { yearViewYear = it.coerceIn(START_YEAR, END_YEAR) },
            today = today,
            weekStart = weekStart,
            showHoliday = showHoliday,
            onPickMonth = { m ->
                val targetMonthPage = monthIndexOf(yearViewYear, m)
                yearView = false
                scope.launch { pagerState.scrollToPage(targetMonthPage) }
            },
            onPickDate = onOpenDetail,
            onClose = { yearView = false }
        )
        return
    }

    Column(Modifier.fillMaxSize()) {
        // 顶部：上月 / 年月 / 搜索 / 今天 / 下月
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = {
                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage - 1).coerceIn(0, TOTAL_MONTHS - 1)) }
            }) {
                Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上一月")
            }
            Column(Modifier.weight(1f)) {
                Text(
                    "${year}年${month}月",
                    style = MaterialTheme.typography.headlineSmall,
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            IconButton(onClick = onOpenSearch) {
                Icon(Icons.Filled.Search, contentDescription = "搜索", tint = MaterialTheme.colorScheme.onBackground)
            }
            FilledTonalButton(onClick = {
                scope.launch {
                    pagerState.animateScrollToPage(monthIndexOf(today.year, today.monthValue))
                }
            }) { Text("今天") }
            IconButton(onClick = {
                scope.launch { pagerState.animateScrollToPage((pagerState.currentPage + 1).coerceIn(0, TOTAL_MONTHS - 1)) }
            }) {
                Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下一月")
            }
        }

        // 节气 / 节日倒计时条 + 年视图入口
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                countdowns.forEach { c ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (c.kind == "jieqi") MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            )
                            .clickable { onOpenDetail(c.date) }
                            .padding(horizontal = 7.dp, vertical = 3.dp)
                            .semantics { contentDescription = "距${c.name}${c.days}天，点击查看当天黄历" }
                    ) {
                        Text(
                            if (c.days == 0L) "${c.name}·今天" else "距${c.name} ${c.days}天",
                            fontSize = 11.sp,
                            color = if (c.kind == "jieqi") MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            FilterChip(
                selected = false,
                onClick = { yearViewYear = year; yearView = true },
                label = { Text("年视图", fontSize = 11.sp) },
                modifier = Modifier.height(28.dp)
            )
        }

        // 星期栏
        val weekLabels = if (weekStart == 7) listOf("日", "一", "二", "三", "四", "五", "六")
        else listOf("一", "二", "三", "四", "五", "六", "日")
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp)) {
            weekLabels.forEachIndexed { i, label ->
                val isWeekend = (weekStart == 7 && (i == 0 || i == 6)) ||
                    (weekStart == 1 && (i == 5 || i == 6))
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (isWeekend) Cinnabar else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 月历翻页（支持双指缩放切到年视图）
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 6.dp, vertical = 4.dp)
                .pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ ->
                        if (zoom < 0.88f) yearView = true
                    }
                },
            beyondViewportPageCount = 1
        ) { p ->
            val y = START_YEAR + p / 12
            val m = p % 12 + 1
            MonthGrid(
                year = y,
                month = m,
                today = today,
                weekStart = weekStart,
                showHoliday = showHoliday,
                cellMode = cellMode,
                seniorMode = remember(refresh) { prefs.seniorMode },
                onClick = onOpenDetail
            )
        }

        Text(
            "点击日期看黄历 · 左右滑动翻月 · 双指捏合查看全年",
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun YearView(
    year: Int,
    onYearChange: (Int) -> Unit,
    today: LocalDate,
    weekStart: Int,
    showHoliday: Boolean,
    onPickMonth: (Int) -> Unit,
    onPickDate: (LocalDate) -> Unit,
    onClose: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "${year}年 · 年视图",
                        style = MaterialTheme.typography.headlineSmall,
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text("点月份或日期看黄历", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                IconButton(onClick = { onYearChange(year - 1) }, enabled = year > START_YEAR) {
                    Icon(Icons.Filled.KeyboardArrowLeft, contentDescription = "上一年")
                }
                IconButton(onClick = { onYearChange(year + 1) }, enabled = year < END_YEAR) {
                    Icon(Icons.Filled.KeyboardArrowRight, contentDescription = "下一年")
                }
                FilledTonalButton(onClick = onClose) { Text("月历") }
            }
            if (year != today.year) {
                Text(
                    "回到今年（${today.year}年）",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { onYearChange(today.year) }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .semantics { contentDescription = "回到 ${today.year} 年" }
                )
            }
        }
        LazyColumn(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp)) {
            items(4) { rowIdx ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (col in 0..2) {
                        val m = rowIdx * 3 + col + 1
                        if (m <= 12) {
                            MiniMonthCard(
                                year = year,
                                month = m,
                                today = today,
                                weekStart = weekStart,
                                showHoliday = showHoliday,
                                modifier = Modifier.weight(1f),
                                onPickMonth = onPickMonth,
                                onPickDate = onPickDate
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun MiniMonthCard(
    year: Int,
    month: Int,
    today: LocalDate,
    weekStart: Int,
    showHoliday: Boolean,
    modifier: Modifier = Modifier,
    onPickMonth: (Int) -> Unit,
    onPickDate: (LocalDate) -> Unit
) {
    val first = remember(year, month) { LocalDate.of(year, month, 1) }
    val dow = first.dayOfWeek.value
    val offset = if (weekStart == 7) dow % 7 else dow - 1
    val gridStart = remember(first, offset) { first.minusDays(offset.toLong()) }
    val rows = ((offset + first.lengthOfMonth() + 6) / 7)
    Card(
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        modifier = modifier.clickable { onPickMonth(month) }.semantics { contentDescription = "${year}年${month}月，进入月历" }
    ) {
        Column(Modifier.padding(horizontal = 4.dp, vertical = 6.dp)) {
            Text(
                "${month}月",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.fillMaxWidth().padding(start = 3.dp, bottom = 2.dp)
            )
            for (r in 0 until rows) {
                Row(Modifier.fillMaxWidth()) {
                    for (c in 0 until 7) {
                        val date = gridStart.plusDays((r * 7 + c).toLong())
                        val inMonth = date.monthValue == month
                        val lite = remember(date) { LiteCache.get(date) }
                        val isToday = date == today
                        val holiday = if (showHoliday) remember(date) { HolidayRepo.get(date) } else null
                        val isFest = inMonth && (!lite.festival.isNullOrEmpty() || !lite.jieQi.isNullOrEmpty())
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(25.dp)
                                .padding(0.5.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (isToday) Cinnabar else Color.Transparent)
                                .clickable(enabled = inMonth) { onPickDate(date) }
                                .semantics { contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日，查看黄历" },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                date.dayOfMonth.toString(),
                                fontSize = 10.sp,
                                lineHeight = 10.sp,
                                fontWeight = if (isToday || isFest) FontWeight.Bold else FontWeight.Normal,
                                color = when {
                                    isToday -> Color.White
                                    !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f)
                                    isFest -> Cinnabar
                                    holiday != null && !holiday.isOffDay -> Color(0xFF8B7F70)
                                    else -> MaterialTheme.colorScheme.onBackground
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MonthGrid(
    year: Int,
    month: Int,
    today: LocalDate,
    weekStart: Int,
    showHoliday: Boolean,
    cellMode: String,
    seniorMode: Boolean = false,
    onClick: (LocalDate) -> Unit
) {
    val first = remember(year, month) { LocalDate.of(year, month, 1) }
    val dow = first.dayOfWeek.value // 周一=1 ... 周日=7
    val offset = if (weekStart == 7) dow % 7 else dow - 1
    val gridStart = remember(first, offset) { first.minusDays(offset.toLong()) }

    Column(Modifier.fillMaxSize()) {
        for (row in 0 until 6) {
            Row(Modifier.fillMaxWidth().weight(1f)) {
                for (col in 0 until 7) {
                    val date = remember(gridStart, row, col) { gridStart.plusDays((row * 7 + col).toLong()) }
                    DayCell(
                        date = date,
                        today = today,
                        inMonth = date.monthValue == month,
                        showHoliday = showHoliday,
                        cellMode = cellMode,
                        seniorMode = seniorMode,
                        modifier = Modifier.weight(1f).fillMaxHeight().padding(2.dp),
                        onClick = onClick
                    )
                }
            }
        }
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    today: LocalDate,
    inMonth: Boolean,
    showHoliday: Boolean,
    cellMode: String,
    seniorMode: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: (LocalDate) -> Unit
) {
    val lite = remember(date) { LiteCache.get(date) }
    val holiday = if (showHoliday) remember(date) { HolidayRepo.get(date) } else null
    val isToday = date == today
    val isWeekend = date.dayOfWeek.value >= 6

    val subText: String
    val subColor: Color
    when {
        cellMode == "minimal" -> {
            subText = ""
            subColor = Color.Transparent
        }
        cellMode == "lunar" -> {
            if (lite.lunarDayText == "初一") {
                subText = lite.lunarMonthText + "月"
                subColor = if (isToday) Color.White.copy(alpha = 0.9f) else MaterialTheme.colorScheme.onSurfaceVariant
            } else {
                subText = lite.lunarDayText
                subColor = if (isToday) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
            }
        }
        !lite.festival.isNullOrEmpty() -> {
            subText = lite.festival!!
            subColor = if (isToday) Color.White.copy(alpha = 0.92f) else Cinnabar
        }
        !lite.jieQi.isNullOrEmpty() -> {
            subText = lite.jieQi!!
            subColor = if (isToday) Color.White.copy(alpha = 0.92f) else MaterialTheme.colorScheme.tertiary
        }
        lite.lunarDayText == "初一" -> {
            subText = lite.lunarMonthText + "月"
            subColor = if (isToday) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
        }
        else -> {
            subText = lite.lunarDayText
            subColor = if (isToday) Color.White.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant
        }
    }

    val bg = if (isToday) Cinnabar else Color.Transparent
    val dayColor = when {
        isToday -> Color.White
        !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        isWeekend -> Cinnabar
        else -> MaterialTheme.colorScheme.onBackground
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable { onClick(date) }
            .semantics {
                val extra = subText.takeIf { it.isNotEmpty() }?.let { " $it" } ?: ""
                contentDescription = "${date.year}年${date.monthValue}月${date.dayOfMonth}日 星期${"一二三四五六日"[date.dayOfWeek.value - 1]} 农历${lite.lunarMonthText}月${lite.lunarDayText}$extra"
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                date.dayOfMonth.toString(),
                fontSize = 17.sp,
                fontFamily = FontFamily.Serif,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                color = dayColor,
                textAlign = TextAlign.Center
            )
            if (subText.isNotEmpty()) {
                Text(
                    subText,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (!inMonth) subColor.copy(alpha = 0.5f) else subColor,
                    textAlign = TextAlign.Center
                )
            }
        }
        if (isToday && !seniorMode) {
            Text(
                "今",
                fontSize = 8.sp,
                lineHeight = 9.sp,
                color = Color.White,
                modifier = Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 3.dp)
            )
        }
        if (holiday != null) {
            val badgeBg = if (holiday.isOffDay) Cinnabar else Color(0xFF8B7F70)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (isToday) Color.White.copy(alpha = 0.9f) else badgeBg)
            ) {
                Text(
                    if (holiday.isOffDay) "休" else "班",
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    color = if (isToday) Cinnabar else Color.White,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}
