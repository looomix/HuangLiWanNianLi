package com.loomix.suixu

import android.app.Activity
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.loomix.suixu.data.Prefs
import com.loomix.suixu.data.ReminderScheduler
import com.loomix.suixu.ui.AppRoot
import com.loomix.suixu.ui.theme.SuiXuTheme

class MainActivity : ComponentActivity() {

    private val shortcutState = mutableStateOf<String?>(null)
    private val focusEventState = mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        applyIntent(intent)
        // 冷启动窗口底色与所选主题一致，避免深色模式先闪一帧白底
        val prefs0 = Prefs(this)
        val night = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        val darkStart = when (prefs0.themeMode) {
            "dark" -> true
            "light" -> false
            else -> night
        }
        window.setBackgroundDrawable(ColorDrawable(Color.parseColor(if (darkStart) "#17140F" else "#F7F3EA")))
        setContent {
            val prefs = remember { Prefs(this) }
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var palette by remember { mutableStateOf(prefs.palette) }
            var senior by remember { mutableStateOf(prefs.seniorMode) }
            val shortcut by shortcutState
            val focusEvent by focusEventState
            val dark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            val view = LocalView.current
            SideEffect {
                val window = (view.context as? Activity)?.window ?: return@SideEffect
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !dark
                    isAppearanceLightNavigationBars = !dark
                }
            }
            SuiXuTheme(darkTheme = dark, palette = palette, seniorMode = senior) {
                AppRoot(
                    shortcut = shortcut,
                    focusEventId = focusEvent,
                    onShortcutHandled = { shortcutState.value = null },
                    onFocusEventHandled = { focusEventState.value = null },
                    onThemeChanged = {
                        themeMode = prefs.themeMode
                        palette = prefs.palette
                        senior = prefs.seniorMode
                    }
                )
            }
        }
    }

    private fun applyIntent(intent: Intent?) {
        if (intent == null) return
        shortcutState.value = intent.getStringExtra(EXTRA_SHORTCUT)
        val ev = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT_ID, -1L)
        if (ev > 0L) {
            focusEventState.value = ev
            if (shortcutState.value == null) shortcutState.value = "agenda"
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    companion object {
        const val EXTRA_SHORTCUT = "shortcut"
    }
}
