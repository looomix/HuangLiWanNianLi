package com.loomix.suixu

import android.app.Activity
import android.content.Intent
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
import com.loomix.suixu.ui.AppRoot
import com.loomix.suixu.ui.theme.SuiXuTheme

class MainActivity : ComponentActivity() {

    private val shortcutState = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        shortcutState.value = intent?.getStringExtra(EXTRA_SHORTCUT)
        setContent {
            val prefs = remember { Prefs(this) }
            var themeMode by remember { mutableStateOf(prefs.themeMode) }
            var palette by remember { mutableStateOf(prefs.palette) }
            var senior by remember { mutableStateOf(prefs.seniorMode) }
            val shortcut by shortcutState
            val dark = when (themeMode) {
                "light" -> false
                "dark" -> true
                else -> androidx.compose.foundation.isSystemInDarkTheme()
            }
            // Android 15+ 强制 edge-to-edge：按应用内深浅色同步状态栏/导航栏图标颜色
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
                    onShortcutHandled = { shortcutState.value = null },
                    onThemeChanged = {
                        themeMode = prefs.themeMode
                        palette = prefs.palette
                        senior = prefs.seniorMode
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        intent.getStringExtra(EXTRA_SHORTCUT)?.let { shortcutState.value = it }
    }

    companion object {
        const val EXTRA_SHORTCUT = "shortcut"
    }
}
