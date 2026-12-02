package com.msmedia.player.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.msmedia.player.data.Themes

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF5ED6C7),
    onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF0B4A43),
    onPrimaryContainer = Color(0xFFB7F5EC),
    secondary = Color(0xFF9FCBFF),
    onSecondary = Color(0xFF002F53),
    secondaryContainer = Color(0xFF204A6E),
    onSecondaryContainer = Color(0xFFD3E7FF),
    tertiary = Color(0xFFFFCA7A),
    onTertiary = Color(0xFF3B2500),
    tertiaryContainer = Color(0xFF5C3B00),
    onTertiaryContainer = Color(0xFFFFDEA8),
    background = Color(0xFF0E1315),
    onBackground = Color(0xFFE3EDEC),
    surface = Color(0xFF161D21),
    onSurface = Color(0xFFE3EDEC),
    surfaceVariant = Color(0xFF243036),
    onSurfaceVariant = Color(0xFFB7C9C6),
    outline = Color(0xFF5B706D),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

private val LightScheme = lightColorScheme(
    primary = Color(0xFF00695C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF8CF4E2),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF155FA8),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5E7FF),
    onSecondaryContainer = Color(0xFF001C37),
    tertiary = Color(0xFF9A4E00),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBBE),
    onTertiaryContainer = Color(0xFF321300),
    background = Color(0xFFF4FAF9),
    onBackground = Color(0xFF0F1E1D),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F1E1D),
    surfaceVariant = Color(0xFFDCE9E7),
    onSurfaceVariant = Color(0xFF3B4A48),
    outline = Color(0xFF6B7D7A),
    error = Color(0xFFBA1A1A),
    onError = Color.White
)

private val ContrastScheme = darkColorScheme(
    primary = Color(0xFFFFEE00),
    onPrimary = Color.Black,
    primaryContainer = Color(0xFF3D3800),
    onPrimaryContainer = Color(0xFFFFEE00),
    secondary = Color(0xFF00E5FF),
    onSecondary = Color.Black,
    secondaryContainer = Color(0xFF00363D),
    onSecondaryContainer = Color(0xFF00E5FF),
    tertiary = Color(0xFFFF9E00),
    onTertiary = Color.Black,
    tertiaryContainer = Color(0xFF3D2500),
    onTertiaryContainer = Color(0xFFFFC46B),
    background = Color.Black,
    onBackground = Color.White,
    surface = Color.Black,
    onSurface = Color.White,
    surfaceVariant = Color(0xFF1A1A1A),
    onSurfaceVariant = Color.White,
    outline = Color.White,
    error = Color(0xFFFF6E6E),
    onError = Color.Black
)

private val AppTypography = Typography(
    headlineSmall = TextStyle(fontSize = 24.sp, fontWeight = FontWeight.Bold),
    headlineMedium = TextStyle(fontSize = 28.sp, fontWeight = FontWeight.Bold),
    titleLarge = TextStyle(fontSize = 22.sp, fontWeight = FontWeight.Bold),
    titleMedium = TextStyle(fontSize = 18.sp, fontWeight = FontWeight.SemiBold),
    titleSmall = TextStyle(fontSize = 16.sp, fontWeight = FontWeight.SemiBold),
    bodyLarge = TextStyle(fontSize = 16.sp),
    bodyMedium = TextStyle(fontSize = 14.sp),
    labelLarge = TextStyle(fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun MSMediaTheme(theme: String, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val scheme = when (theme) {
        Themes.DARK -> DarkScheme
        Themes.LIGHT -> LightScheme
        Themes.CONTRAST -> ContrastScheme
        else -> if (systemDark) DarkScheme else LightScheme
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content
    )
}
