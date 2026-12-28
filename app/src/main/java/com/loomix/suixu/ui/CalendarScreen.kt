package com.loomix.suixu.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.loomix.suixu.core.AlmanacEngine
import com.loomix.suixu.core.DayLite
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
    onOpenDetail: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val weekStart = remember(refresh) { prefs.weekStart }
    val byLiChun = remember(refresh) { prefs.byLiChun }
    val showHoliday = remember(refresh) { prefs.showHoliday }

    val pagerState = rememberPagerState(
        initialPage = monthIndexOf(today.year, today.monthValue),
        pageCount = { TOTAL_MONTHS }
    )
    val scope = rememberCoroutineScope()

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

    Column(Modifier.fillMaxSize()) {
        // 顶部：上月 / 年月 / 下月 / 今天
        Row(
            modifier = Modifier.fillMaxWidth().padding(start = 8.dp, end = 12.dp, top = 8.dp, bottom = 4.dp),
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
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground
                )
                if (subtitle.isNotEmpty()) {
                    Text(subtitle, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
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

        // 月历翻页
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth().weight(1f).padding(horizontal = 6.dp, vertical = 4.dp),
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
                onClick = onOpenDetail
            )
        }

        Text(
            "点击任意日期查看当天黄历 · 数据完全离线",
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            textAlign = TextAlign.Center,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MonthGrid(
    year: Int,
    month: Int,
    today: LocalDate,
    weekStart: Int,
    showHoliday: Boolean,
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
    modifier: Modifier = Modifier,
    onClick: (LocalDate) -> Unit
) {
    val ctx = LocalContext.current
    val lite = remember(date) { LiteCache.get(date) }
    val holiday = if (showHoliday) remember(date) { HolidayRepo.get(date) } else null
    val isToday = date == today
    val isWeekend = date.dayOfWeek.value >= 6

    val subText: String
    val subColor: Color
    when {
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
    ) {
        Column(
            modifier = Modifier.fillMaxSize().padding(top = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                date.dayOfMonth.toString(),
                fontSize = 17.sp,
                fontWeight = if (isToday) FontWeight.Bold else FontWeight.Medium,
                color = dayColor,
                textAlign = TextAlign.Center
            )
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
        if (holiday != null) {
            val badgeBg = if (holiday.isOffDay) Cinnabar else Color(0xFF8B7F70)
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(badgeBg)
            ) {
                Text(
                    if (holiday.isOffDay) "休" else "班",
                    fontSize = 8.sp,
                    lineHeight = 10.sp,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
            }
        }
    }
}
