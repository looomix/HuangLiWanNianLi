package com.loomix.suixu.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.luminance
import com.loomix.suixu.R
import java.time.LocalDate

/** 当前应用主题是否为深色（按实际背景色亮度判断，兼容手动切深色而系统是浅色） */
@Composable
fun isAppDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

fun showAppDatePicker(
    context: Context,
    initial: LocalDate,
    dark: Boolean,
    onPick: (LocalDate) -> Unit
) {
    val theme = if (dark) R.style.Theme_SuiXu_DialogDark else R.style.Theme_SuiXu_DialogLight
    runCatching {
        DatePickerDialog(
            context,
            theme,
            { _, y, m, d -> runCatching { onPick(LocalDate.of(y, m + 1, d)) } },
            initial.year, initial.monthValue - 1, initial.dayOfMonth
        ).show()
    }
}

fun showAppTimePicker(
    context: Context,
    hour: Int,
    minute: Int,
    dark: Boolean,
    onPick: (Int, Int) -> Unit
) {
    val theme = if (dark) R.style.Theme_SuiXu_DialogDark else R.style.Theme_SuiXu_DialogLight
    runCatching {
        TimePickerDialog(context, theme, { _, h, m -> onPick(h, m) }, hour, minute, true).show()
    }
}
