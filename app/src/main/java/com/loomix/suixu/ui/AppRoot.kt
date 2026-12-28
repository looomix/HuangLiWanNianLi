package com.loomix.suixu.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.widget.TodayWidgetProvider
import java.time.LocalDate

private data class TabItem(val label: String, val icon: ImageVector)

private val TABS = listOf(
    TabItem("日历", Icons.Filled.DateRange),
    TabItem("择吉", Icons.Filled.Star),
    TabItem("日程", Icons.Filled.Notifications),
    TabItem("更多", Icons.Filled.Settings)
)

@Composable
fun AppRoot(onThemeChanged: (String) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { Prefs(ctx) }

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var detailDate by remember { mutableStateOf<LocalDate?>(null) }
    var refresh by remember { mutableIntStateOf(0) }

    // 回到前台时刷新小组件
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

    val date = detailDate
    if (date != null) {
        BackHandler { detailDate = null }
        AlmanacDetailScreen(
            date = date,
            prefs = prefs,
            refresh = refresh,
            onBack = { detailDate = null },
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
                        icon = { Icon(item.icon, contentDescription = item.label) },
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
                    onOpenDetail = { detailDate = it }
                )
                1 -> ZhiJiScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onOpenDetail = { detailDate = it }
                )
                2 -> AgendaScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onOpenDetail = { detailDate = it }
                )
                else -> MoreScreen(
                    prefs = prefs,
                    refresh = refresh,
                    onChanged = {
                        refresh += 1
                        onThemeChanged(prefs.themeMode)
                        runCatching { TodayWidgetProvider.updateAll(ctx) }
                    },
                    onOpenDetail = { detailDate = it }
                )
            }
        }
    }
}
