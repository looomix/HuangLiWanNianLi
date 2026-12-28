package com.loomix.suixu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.loomix.suixu.BuildConfig
import com.loomix.suixu.R
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.widget.TodayWidgetProvider
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

private data class TabItem(val label: String, val iconRes: Int)

private val TABS = listOf(
    TabItem("日历", R.drawable.ic_tab_calendar),
    TabItem("择吉", R.drawable.ic_tab_zhiji),
    TabItem("日程", R.drawable.ic_tab_agenda),
    TabItem("更多", R.drawable.ic_tab_more)
)

@Composable
fun AppRoot(
    shortcut: String?,
    onShortcutHandled: () -> Unit,
    onThemeChanged: () -> Unit,
    focusEventId: Long? = null,
    onFocusEventHandled: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }
    val rootSaveableHolder = rememberSaveableStateHolder()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var calendarPage by rememberSaveable { mutableIntStateOf(-1) }
    var detailEpochDay by rememberSaveable { mutableLongStateOf(Long.MIN_VALUE) }
    var detailAnchor by rememberSaveable { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var today by remember { mutableStateOf(LocalDate.now()) }
    var agendaAddSignal by rememberSaveable { mutableIntStateOf(0) }
    var agendaFocusId by remember { mutableStateOf<Long?>(null) }
    var showSearch by rememberSaveable { mutableStateOf(false) }
    var showGlossary by rememberSaveable { mutableStateOf(false) }
    var showOnboarding by rememberSaveable { mutableStateOf(!prefs.onboarded) }
    var showWhatsNew by rememberSaveable { mutableStateOf(false) }
    val wasOnboardedAtStart = remember { prefs.onboarded }

    // 跨零点自动刷新「今天」与倒计时
    LaunchedEffect(Unit) {
        while (true) {
            val now = LocalDateTime.now()
            val next = now.toLocalDate().plusDays(1).atStartOfDay().plusSeconds(1)
            val waitMs = Duration.between(now, next).toMillis().coerceAtLeast(1000L)
            delay(waitMs)
            today = LocalDate.now()
            refresh += 1
        }
    }

    // 升级版本后首次进入弹一次更新日志（沿用已有 seenVersion 设置）
    LaunchedEffect(Unit) {
        if (wasOnboardedAtStart) {
            val cur = BuildConfig.VERSION_NAME
            if (prefs.seenVersion.isNotEmpty() && prefs.seenVersion != cur) {
                showWhatsNew = true
            }
            prefs.seenVersion = cur
        }
    }

    // 快捷方式跳转
    LaunchedEffect(shortcut) {
        when {
            shortcut == "almanac" || shortcut?.startsWith("almanac#") == true -> {
                detailEpochDay = LocalDate.now().toEpochDay()
                detailAnchor = shortcut.substringAfter("#", "").ifEmpty { null }
            }
            shortcut == "zhiji" -> { tab = 1; detailEpochDay = Long.MIN_VALUE; detailAnchor = null }
            shortcut == "agenda" -> { tab = 2; detailEpochDay = Long.MIN_VALUE; detailAnchor = null }
            shortcut == "agenda_add" -> { tab = 2; detailEpochDay = Long.MIN_VALUE; detailAnchor = null; agendaAddSignal += 1 }
        }
        if (shortcut != null) onShortcutHandled()
    }

    // 通知点击直达具体日程
    LaunchedEffect(focusEventId) {
        val fid = focusEventId ?: return@LaunchedEffect
        tab = 2
        detailEpochDay = Long.MIN_VALUE
        detailAnchor = null
        showSearch = false
        showGlossary = false
        agendaFocusId = fid
        onFocusEventHandled()
    }

    // 回到前台时：跨零点校正日期、重排提醒（补齐刚授予的通知权限）、刷新小组件与界面数据
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val cur = LocalDate.now()
                if (cur != today) {
                    today = cur
                    refresh += 1
                }
                runCatching { ReminderScheduler.rescheduleAll(ctx) }
                runCatching { TodayWidgetProvider.updateAll(ctx) }
                refresh += 1
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    if (showOnboarding) {
        OnboardingScreen(onDone = {
            prefs.onboarded = true
            prefs.seenVersion = BuildConfig.VERSION_NAME
            showOnboarding = false
        })
        return
    }

    // 详情置于最上层：从搜索/词典进入详情时保留下层页面，返回即回到原页面
    val dEpoch = detailEpochDay
    if (dEpoch != Long.MIN_VALUE) {
        val date = LocalDate.ofEpochDay(dEpoch)
        BackHandler { detailEpochDay = Long.MIN_VALUE; detailAnchor = null }
        rootSaveableHolder.SaveableStateProvider(key = "detail_overlay") {
            AlmanacDetailScreen(
                date = date,
                prefs = prefs,
                refresh = refresh,
                initialAnchor = detailAnchor,
                onBack = { detailEpochDay = Long.MIN_VALUE; detailAnchor = null },
                onOpenDate = { detailEpochDay = it.toEpochDay(); detailAnchor = null }
            )
        }
        return
    }

    // 覆盖页状态托管：进入详情或从搜索跳词典时保留搜索词、筛选等 rememberSaveable 状态
    if (showGlossary) {
        BackHandler { showGlossary = false }
        rootSaveableHolder.SaveableStateProvider(key = "glossary_overlay") {
            GlossaryScreen(
                prefs = prefs,
                refresh = refresh,
                onBack = { showGlossary = false },
                onOpenDetail = { detailEpochDay = it.toEpochDay() }
            )
        }
        return
    }

    if (showSearch) {
        BackHandler { showSearch = false }
        rootSaveableHolder.SaveableStateProvider(key = "search_overlay") {
            SearchScreen(
                prefs = prefs,
                refresh = refresh,
                onBack = { showSearch = false },
                onOpenDetail = { detailEpochDay = it.toEpochDay(); detailAnchor = null },
                onOpenGlossary = { showGlossary = true }
            )
        }
        return
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                TABS.forEachIndexed { index, item ->
                    NavigationBarItem(
                        selected = tab == index,
                        onClick = { tab = index },
                        icon = { Icon(painterResource(item.iconRes), contentDescription = item.label) },
                        label = { Text(item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    )
                }
            }
        }
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            rootSaveableHolder.SaveableStateProvider(key = "tab_$tab") {
                when (tab) {
                    0 -> CalendarScreen(
                        prefs = prefs,
                        refresh = refresh,
                        initialPage = calendarPage,
                        today = today,
                        onPageChanged = { calendarPage = it },
                        onOpenDetail = { detailEpochDay = it.toEpochDay(); detailAnchor = null },
                        onOpenSearch = { showSearch = true }
                    )
                    1 -> ZhiJiScreen(
                        prefs = prefs,
                        refresh = refresh,
                        today = today,
                        onOpenDetail = { detailEpochDay = it.toEpochDay(); detailAnchor = null }
                    )
                    2 -> AgendaScreen(
                        prefs = prefs,
                        refresh = refresh,
                        addSignal = agendaAddSignal,
                        today = today,
                        focusEventId = agendaFocusId,
                        onFocusEventHandled = { agendaFocusId = null },
                        onOpenDetail = { detailEpochDay = it.toEpochDay(); detailAnchor = null }
                    )
                    else -> MoreScreen(
                        prefs = prefs,
                        refresh = refresh,
                        today = today,
                        onChanged = {
                            refresh += 1
                            onThemeChanged()
                            runCatching { TodayWidgetProvider.updateAll(ctx) }
                        },
                        onOpenDetail = { detailEpochDay = it.toEpochDay(); detailAnchor = null },
                        onOpenGlossary = { showGlossary = true }
                    )
                }
            }
        }
    }

    if (showWhatsNew) {
        AlertDialog(
            onDismissRequest = { showWhatsNew = false },
            title = { Text("v${BuildConfig.VERSION_NAME} 更新内容", fontWeight = FontWeight.Bold, fontSize = 18.sp) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Text(AppInfo.CHANGELOG, fontSize = 12.sp, lineHeight = 19.sp)
                }
            },
            confirmButton = {
                TextButton(onClick = { showWhatsNew = false }) { Text("知道了") }
            }
        )
    }
}
