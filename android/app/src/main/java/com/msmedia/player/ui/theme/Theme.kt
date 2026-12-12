package com.msmedia.player.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.msmedia.player.data.Themes

/**
 * Midnight Cinema — cohesive dark palette anchored in deep obsidian navy
 * surfaces with luminous sky-cyan primary accents, studio indigo secondary
 * accents, and warm cinema amber highlights.
 */
private val DarkScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF002438),
    primaryContainer = Color(0xFF0C3552),
    onPrimaryContainer = Color(0xFFBAE6FD),
    secondary = Color(0xFF818CF8),
    onSecondary = Color(0xFF141748),
    secondaryContainer = Color(0xFF23295E),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF3B2400),
    tertiaryContainer = Color(0xFF523508),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF121826),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1B2436),
    onSurfaceVariant = Color(0xFF94A3B8),
    surfaceContainerLowest = Color(0xFF070A10),
    surfaceContainerLow = Color(0xFF101622),
    surfaceContainer = Color(0xFF151D2D),
    surfaceContainerHigh = Color(0xFF1C263B),
    surfaceContainerHighest = Color(0xFF25324D),
    outline = Color(0xFF475569),
    outlineVariant = Color(0xFF263248),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF5C1515),
    onErrorContainer = Color(0xFFFEE2E2)
)

/**
 * Studio Daylight — crisp cool-alabaster canvas with pure elevated cards,
 * deep cobalt-sky primary (5.95:1 WCAG AA+ on white), studio indigo secondary,
 * and slate ink hierarchy.
 */
private val LightScheme = lightColorScheme(
    primary = Color(0xFF0369A1),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F0FE),
    onPrimaryContainer = Color(0xFF082F49),
    secondary = Color(0xFF4338CA),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = Color(0xFFB45309),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF5F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE8EEF6),
    onSurfaceVariant = Color(0xFF334155),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFF1F5F9),
    surfaceContainerHigh = Color(0xFFE9EFF7),
    surfaceContainerHighest = Color(0xFFDFE7F2),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFD8E1EC),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

/**
 * High Contrast — pure black canvas, pure white text and borders, and
 * ultra-high-contrast accent inks meeting WCAG AAA across every surface.
 */
private val ContrastScheme = darkColorScheme(
    primary = Color(0xFFFFD60A),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF332B00),
    onPrimaryContainer = Color(0xFFFFD60A),
    secondary = Color(0xFF5CE1E6),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF003236),
    onSecondaryContainer = Color(0xFF5CE1E6),
    tertiary = Color(0xFFFF9F1C),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3B2400),
    onTertiaryContainer = Color(0xFFFFD180),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color(0xFF0D0F14),
    onSurface = Color.White,
    surfaceVariant = Color(0xFF181C24),
    onSurfaceVariant = Color.White,
    surfaceContainerLowest = Color.Black,
    surfaceContainerLow = Color(0xFF0A0C10),
    surfaceContainer = Color(0xFF11141B),
    surfaceContainerHigh = Color(0xFF181D27),
    surfaceContainerHighest = Color(0xFF222836),
    outline = Color.White,
    outlineVariant = Color(0xFFCCCCCC),
    error = Color(0xFFFF6B6B),
    onError = Color.Black,
    errorContainer = Color(0xFF4A0000),
    onErrorContainer = Color(0xFFFFD6D6)
)

object MSMediaBrand {
    val CinemaHeroDark = listOf(Color(0xFF0E2A47), Color(0xFF172554))
    val CinemaHeroLight = listOf(Color(0xFF0C4A6E), Color(0xFF1E3A8A))
    val CinemaHeroContrast = listOf(Color(0xFF0D0F14), Color(0xFF161A24))
    val YouTubeAccent = Color(0xFFEF4444)
    val VideoScrimTop = Color(0xCC000000)
    val VideoScrimBottom = Color(0xE0000000)
    val ScreenHorizontalPadding = 16.dp
    val CardRadius = 18.dp
    val PillRadius = 50

    /**
     * Unified high-contrast visual focus indicator color used consistently
     * across every screen, dialog, sheet, and interactive control.
     */
    @Composable
    fun focusRingColor(theme: String): Color = when {
        theme == Themes.CONTRAST -> Color(0xFFFFFF00)
        isResolvedDarkTheme(theme) -> Color(0xFFFACC15)
        else -> Color(0xFF1D4ED8)
    }
}

private val AppTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        lineHeight = 38.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.25).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        lineHeight = 28.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.15).sp
    ),
    titleLarge = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleSmall = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyLarge = TextStyle(
        fontSize = 15.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Normal
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelLarge = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.SemiBold
    ),
    labelSmall = TextStyle(
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontWeight = FontWeight.Medium
    )
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun isResolvedDarkTheme(theme: String): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (theme) {
        Themes.DARK, Themes.CONTRAST -> true
        Themes.LIGHT -> false
        else -> systemDark
    }
}

@Composable
fun MSMediaTheme(theme: String, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val scheme = when (theme) {
        Themes.DARK -> DarkScheme
        Themes.LIGHT -> LightScheme
        Themes.CONTRAST -> ContrastScheme
        else -> if (systemDark) DarkScheme else LightScheme
    }
    val dark = isResolvedDarkTheme(theme)
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
