package com.loomix.suixu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.loomix.suixu.R
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.widget.TodayWidgetProvider
import java.time.LocalDate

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
    onThemeChanged: () -> Unit
) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    // 跨配置变更（旋转/分屏）时保留日历当前月份
    var calendarPage by rememberSaveable { mutableIntStateOf(-1) }
    var detailDate by remember { mutableStateOf<LocalDate?>(null) }
    var detailAnchor by remember { mutableStateOf<String?>(null) }
    var refresh by remember { mutableIntStateOf(0) }
    var agendaAddSignal by remember { mutableIntStateOf(0) }
    var showSearch by remember { mutableStateOf(false) }
    var showGlossary by remember { mutableStateOf(false) }
    var showOnboarding by remember { mutableStateOf(!prefs.onboarded) }

    // 快捷方式 / 通知点击跳转
    LaunchedEffect(shortcut) {
        when {
            shortcut == "almanac" || shortcut?.startsWith("almanac#") == true -> {
                detailDate = LocalDate.now()
                detailAnchor = shortcut.substringAfter("#", "").ifEmpty { null }
            }
            shortcut == "zhiji" -> { tab = 1; detailDate = null; detailAnchor = null }
            shortcut == "agenda" -> { tab = 2; detailDate = null; detailAnchor = null }
            shortcut == "agenda_add" -> { tab = 2; detailDate = null; detailAnchor = null; agendaAddSignal += 1 }
        }
        if (shortcut != null) onShortcutHandled()
    }

    // 回到前台时刷新小组件与界面数据
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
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
            showOnboarding = false
        })
        return
    }

    if (showGlossary) {
        BackHandler { showGlossary = false }
        GlossaryScreen(
            prefs = prefs,
            refresh = refresh,
            onBack = { showGlossary = false },
            onOpenDetail = { detailDate = it }
        )
        return
    }

    if (showSearch) {
        BackHandler { showSearch = false }
        SearchScreen(
            prefs = prefs,
            refresh = refresh,
            onBack = { showSearch = false },
            onOpenDetail = { showSearch = false; detailDate = it },
            onOpenGlossary = { showSearch = false; showGlossary = true }
        )
        return
    }

    val date = detailDate
    if (date != null) {
        BackHandler { detailDate = null; detailAnchor = null }
        AlmanacDetailScreen(
            date = date,
            prefs = prefs,
            refresh = refresh,
            initialAnchor = detailAnchor,
            onBack = { detailDate = null; detailAnchor = null },
            onOpenDate = { detailDate = it }
        )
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
            when (tab) {
                0 -> CalendarScreen(
                    prefs = prefs,
                    refresh = refresh,
                    initialPage = calendarPage,
                    onPageChanged = { calendarPage = it },
                    onOpenDetail = { detailDate = it },
                    onOpenSearch = { showSearch = true }
                )
                1 -> ZhiJiScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onOpenDetail = { detailDate = it }
                )
                2 -> AgendaScreen(
                    prefs = prefs,
                    refresh = refresh,
                    addSignal = agendaAddSignal,
                    onOpenDetail = { detailDate = it }
                )
                else -> MoreScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onChanged = {
                        refresh += 1
                        onThemeChanged()
                        runCatching { TodayWidgetProvider.updateAll(ctx) }
                    },
                    onOpenDetail = { detailDate = it },
                    onOpenGlossary = { showGlossary = true }
                )
            }
        }
    }
}
