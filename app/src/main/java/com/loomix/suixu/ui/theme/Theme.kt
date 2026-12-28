package com.loomix.suixu.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.sp

// 宣纸米白 + 朱砂 + 墨色（默认配色，保留原常量供界面直接引用）
val Cinnabar = Color(0xFFB5432A)
val CinnabarSoft = Color(0xFFF3D9CF)
val Ink = Color(0xFF1F1B18)
val Paper = Color(0xFFF7F3EA)
val PaperCard = Color(0xFFFCF9F2)
val Muted = Color(0xFF6B5E50)
val YiGreen = Color(0xFF2E7D57)
val JiRed = Color(0xFFB5432A)
val Gold = Color(0xFFB98A2E)

/** 四套国风配色 */
data class PaletteDef(val id: String, val label: String, val desc: String)

val PALETTES = listOf(
    PaletteDef("paper", "宣纸朱砂", "经典米白 + 朱砂红 + 墨色"),
    PaletteDef("celadon", "青瓷", "温润青绿 + 淡金"),
    PaletteDef("ink", "墨韵", "水墨靛蓝 + 古铜"),
    PaletteDef("red", "宫墙红", "故宫红墙 + 鐃金")
)

private fun lightScheme(palette: String, senior: Boolean) = when (palette) {
    "celadon" -> lightColorScheme(
        primary = Color(0xFF2F6F62), onPrimary = Color.White, primaryContainer = Color(0xFFCFE4DD), onPrimaryContainer = Color(0xFF0E332C),
        secondary = Color(0xFF6D7C70), onSecondary = Color.White, secondaryContainer = Color(0xFFDDE9E1), onSecondaryContainer = Color(0xFF25332B),
        tertiary = Color(0xFF8A6D2F), onTertiary = Color.White, tertiaryContainer = Color(0xFFEADFC4), onTertiaryContainer = Color(0xFF332708),
        background = Color(0xFFF1F5F2), onBackground = if (senior) Color.Black else Color(0xFF1B2622),
        surface = Color(0xFFFAFCFA), onSurface = if (senior) Color.Black else Color(0xFF1B2622),
        surfaceVariant = Color(0xFFE3ECE7), onSurfaceVariant = if (senior) Color(0xFF33423D) else Color(0xFF566760),
        surfaceContainer = Color(0xFFEAF1EC), surfaceContainerHigh = Color(0xFFE0EAE4),
        outline = Color(0xFFB9CCC4), outlineVariant = Color(0xFFD3E1DB), error = Color(0xFFB3261E)
    )
    "ink" -> lightColorScheme(
        primary = Color(0xFF32475C), onPrimary = Color.White, primaryContainer = Color(0xFFD5DFEA), onPrimaryContainer = Color(0xFF0F1F2F),
        secondary = Color(0xFF64707C), onSecondary = Color.White, secondaryContainer = Color(0xFFDCE2E8), onSecondaryContainer = Color(0xFF252D35),
        tertiary = Color(0xFF7E6A3F), onTertiary = Color.White, tertiaryContainer = Color(0xFFE9DFC7), onTertiaryContainer = Color(0xFF2E2410),
        background = Color(0xFFF3F3F1), onBackground = if (senior) Color.Black else Color(0xFF1B1F24),
        surface = Color(0xFFFAFAF8), onSurface = if (senior) Color.Black else Color(0xFF1B1F24),
        surfaceVariant = Color(0xFFE5E8EC), onSurfaceVariant = if (senior) Color(0xFF333A42) else Color(0xFF5A646E),
        surfaceContainer = Color(0xFFECEDEE), surfaceContainerHigh = Color(0xFFE3E5E8),
        outline = Color(0xFFBEC6CF), outlineVariant = Color(0xFFD7DCE2), error = Color(0xFFB3261E)
    )
    "red" -> lightColorScheme(
        primary = Color(0xFF9E2B25), onPrimary = Color.White, primaryContainer = Color(0xFFF3D5CE), onPrimaryContainer = Color(0xFF4A0F0B),
        secondary = Color(0xFF7D5A45), onSecondary = Color.White, secondaryContainer = Color(0xFFEDE0D3), onSecondaryContainer = Color(0xFF33201A),
        tertiary = Color(0xFF7A5A1E), onTertiary = Color.White, tertiaryContainer = Color(0xFFEFE0C0), onTertiaryContainer = Color(0xFF2E2109),
        background = Color(0xFFFBF4EC), onBackground = if (senior) Color.Black else Color(0xFF2A1A16),
        surface = Color(0xFFFFF9F3), onSurface = if (senior) Color.Black else Color(0xFF2A1A16),
        surfaceVariant = Color(0xFFF0E4D7), onSurfaceVariant = if (senior) Color(0xFF42312A) else Color(0xFF77604F),
        surfaceContainer = Color(0xFFF5EADF), surfaceContainerHigh = Color(0xFFEFE0D2),
        outline = Color(0xFFDFC7B2), outlineVariant = Color(0xFFEBD9C8), error = Color(0xFFB3261E)
    )
    else -> lightColorScheme(
        primary = Cinnabar, onPrimary = Color.White, primaryContainer = Color(0xFFF6D9CF), onPrimaryContainer = Color(0xFF5A1A0C),
        secondary = Color(0xFF7A6A56), onSecondary = Color.White, secondaryContainer = Color(0xFFEDE3D2), onSecondaryContainer = Color(0xFF2E2418),
        tertiary = YiGreen, onTertiary = Color.White, tertiaryContainer = Color(0xFFD5EADB), onTertiaryContainer = Color(0xFF0F3A25),
        background = if (senior) Color(0xFFFDFBF5) else Paper, onBackground = if (senior) Color.Black else Ink,
        surface = if (senior) Color.White else PaperCard, onSurface = if (senior) Color.Black else Ink,
        surfaceVariant = Color(0xFFEFE7D8), onSurfaceVariant = if (senior) Color(0xFF3D342A) else Muted,
        surfaceContainer = Color(0xFFF3EDE0), surfaceContainerHigh = Color(0xFFEDE5D4),
        outline = Color(0xFFD8CCB8), outlineVariant = Color(0xFFE7DDCB), error = Color(0xFFB3261E)
    )
}

private fun darkScheme(palette: String) = when (palette) {
    "celadon" -> darkColorScheme(
        primary = Color(0xFF8FCDBB), onPrimary = Color(0xFF0B332B), primaryContainer = Color(0xFF234E44), onPrimaryContainer = Color(0xFFCDEFE4),
        secondary = Color(0xFFBCCBC1), onSecondary = Color(0xFF27342C), secondaryContainer = Color(0xFF37453C), onSecondaryContainer = Color(0xFFDDE9E1),
        tertiary = Color(0xFFDCC48E), onTertiary = Color(0xFF3B2F0F), tertiaryContainer = Color(0xFF4C3F1C), onTertiaryContainer = Color(0xFFF4E3BE),
        background = Color(0xFF101613), onBackground = Color(0xFFE0EAE4), surface = Color(0xFF161F1B), onSurface = Color(0xFFE0EAE4),
        surfaceVariant = Color(0xFF27332D), onSurfaceVariant = Color(0xFFAFC2B9), surfaceContainer = Color(0xFF1B2621), surfaceContainerHigh = Color(0xFF25312B),
        outline = Color(0xFF44564E), outlineVariant = Color(0xFF303F38), error = Color(0xFFF2B8B5)
    )
    "ink" -> darkColorScheme(
        primary = Color(0xFFA8C2DA), onPrimary = Color(0xFF152A3C), primaryContainer = Color(0xFF2E4255), onPrimaryContainer = Color(0xFFD5DFEA),
        secondary = Color(0xFFBFC9D3), onSecondary = Color(0xFF2B343D), secondaryContainer = Color(0xFF3A444E), onSecondaryContainer = Color(0xFFDCE2E8),
        tertiary = Color(0xFFD8C292), onTertiary = Color(0xFF3B2F14), tertiaryContainer = Color(0xFF4C3F22), onTertiaryContainer = Color(0xFFEFE2C4),
        background = Color(0xFF12161A), onBackground = Color(0xFFE2E6EA), surface = Color(0xFF191E23), onSurface = Color(0xFFE2E6EA),
        surfaceVariant = Color(0xFF2A3138), onSurfaceVariant = Color(0xFFB3BDC7), surfaceContainer = Color(0xFF1E2429), surfaceContainerHigh = Color(0xFF282F36),
        outline = Color(0xFF46505A), outlineVariant = Color(0xFF333C44), error = Color(0xFFF2B8B5)
    )
    "red" -> darkColorScheme(
        primary = Color(0xFFEBA79B), onPrimary = Color(0xFF4E110C), primaryContainer = Color(0xFF74241C), onPrimaryContainer = Color(0xFFFFDAD3),
        secondary = Color(0xFFE0C3AF), onSecondary = Color(0xFF3F2B20), secondaryContainer = Color(0xFF523C2E), onSecondaryContainer = Color(0xFFEDE0D3),
        tertiary = Color(0xFFE3C88F), onTertiary = Color(0xFF3F2E0C), tertiaryContainer = Color(0xFF57431E), onTertiaryContainer = Color(0xFFF4E3BE),
        background = Color(0xFF1A1210), onBackground = Color(0xFFF0E1D8), surface = Color(0xFF221815), onSurface = Color(0xFFF0E1D8),
        surfaceVariant = Color(0xFF352721), onSurfaceVariant = Color(0xFFCBB5A8), surfaceContainer = Color(0xFF291D19), surfaceContainerHigh = Color(0xFF342620),
        outline = Color(0xFF56443A), outlineVariant = Color(0xFF40322B), error = Color(0xFFF2B8B5)
    )
    else -> darkColorScheme(
        primary = Color(0xFFE58A6E), onPrimary = Color(0xFF4A1408), primaryContainer = Color(0xFF6E2A17), onPrimaryContainer = Color(0xFFFFDBCF),
        secondary = Color(0xFFD3C2A8), onSecondary = Color(0xFF3A2F22), secondaryContainer = Color(0xFF3B3228), onSecondaryContainer = Color(0xFFEDE3D2),
        tertiary = Color(0xFF86C9A4), onTertiary = Color(0xFF0B3A24), tertiaryContainer = Color(0xFF1D4A33), onTertiaryContainer = Color(0xFFCDEFD9),
        background = Color(0xFF17140F), onBackground = Color(0xFFEDE4D6), surface = Color(0xFF201C16), onSurface = Color(0xFFEDE4D6),
        surfaceVariant = Color(0xFF2C261E), onSurfaceVariant = Color(0xFFB9AB97), surfaceContainer = Color(0xFF262119), surfaceContainerHigh = Color(0xFF302A21),
        outline = Color(0xFF4E4538), outlineVariant = Color(0xFF3A332A), error = Color(0xFFF2B8B5)
    )
}

/** 标题用衬线字体（系统自带中文衬线优先），正文保持默认无衬线 */
private val AppTypography = Typography().let { base ->
    base.copy(
        headlineSmall = base.headlineSmall.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp),
        titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.SemiBold)
    )
}

@Composable
fun SuiXuTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    palette: String = "paper",
    seniorMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val scheme = if (darkTheme) darkScheme(palette) else lightScheme(palette, seniorMode)
    val density = LocalDensity.current
    val scaledDensity = if (seniorMode) Density(density.density, density.fontScale * 1.22f) else density
    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = scheme,
            typography = if (seniorMode) AppTypography.copy(
                bodyLarge = AppTypography.bodyLarge.copy(fontSize = 17.sp, lineHeight = 26.sp),
                bodyMedium = AppTypography.bodyMedium.copy(fontSize = 15.sp, lineHeight = 22.sp),
                bodySmall = AppTypography.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp),
                labelMedium = AppTypography.labelMedium.copy(fontSize = 13.sp),
                labelSmall = AppTypography.labelSmall.copy(fontSize = 12.sp)
            ) else AppTypography,
            content = content
        )
    }
}
