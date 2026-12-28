package com.loomix.suixu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// 宣纸米白 + 朱砂 + 墨色
val Cinnabar = Color(0xFFB5432A)
val CinnabarSoft = Color(0xFFF3D9CF)
val Ink = Color(0xFF1F1B18)
val Paper = Color(0xFFF7F3EA)
val PaperCard = Color(0xFFFCF9F2)
val Muted = Color(0xFF6B5E50)
val YiGreen = Color(0xFF2E7D57)
val JiRed = Color(0xFFB5432A)
val Gold = Color(0xFFB98A2E)

private val LightColors = lightColorScheme(
    primary = Cinnabar,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF6D9CF),
    onPrimaryContainer = Color(0xFF5A1A0C),
    secondary = Color(0xFF7A6A56),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE3D2),
    onSecondaryContainer = Color(0xFF2E2418),
    tertiary = YiGreen,
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD5EADB),
    onTertiaryContainer = Color(0xFF0F3A25),
    background = Paper,
    onBackground = Ink,
    surface = PaperCard,
    onSurface = Ink,
    surfaceVariant = Color(0xFFEFE7D8),
    onSurfaceVariant = Muted,
    surfaceContainer = Color(0xFFF3EDE0),
    surfaceContainerHigh = Color(0xFFEDE5D4),
    outline = Color(0xFFD8CCB8),
    outlineVariant = Color(0xFFE7DDCB),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFE58A6E),
    onPrimary = Color(0xFF4A1408),
    primaryContainer = Color(0xFF6E2A17),
    onPrimaryContainer = Color(0xFFFFDBCF),
    secondary = Color(0xFFD3C2A8),
    onSecondary = Color(0xFF3A2F22),
    secondaryContainer = Color(0xFF3B3228),
    onSecondaryContainer = Color(0xFFEDE3D2),
    tertiary = Color(0xFF86C9A4),
    onTertiary = Color(0xFF0B3A24),
    tertiaryContainer = Color(0xFF1D4A33),
    onTertiaryContainer = Color(0xFFCDEFD9),
    background = Color(0xFF17140F),
    onBackground = Color(0xFFEDE4D6),
    surface = Color(0xFF201C16),
    onSurface = Color(0xFFEDE4D6),
    surfaceVariant = Color(0xFF2C261E),
    onSurfaceVariant = Color(0xFFB9AB97),
    surfaceContainer = Color(0xFF262119),
    surfaceContainerHigh = Color(0xFF302A21),
    outline = Color(0xFF4E4538),
    outlineVariant = Color(0xFF3A332A),
    error = Color(0xFFF2B8B5)
)

@Composable
fun SuiXuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
