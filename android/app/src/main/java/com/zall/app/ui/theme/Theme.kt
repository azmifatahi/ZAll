package com.zall.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** User-selectable appearance (Settings in the app): follow the system,
 *  always light, or always dark. Persisted in SharedPreferences. */
enum class ThemeMode { SYSTEM, LIGHT, DARK }

/** Brand gradient used by headers: violet -> blue -> teal. */
val ZAllGradient: List<Color> = listOf(
    Color(0xFF6D28D9),
    Color(0xFF2563EB),
    Color(0xFF0D9488),
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF2E1065),
    secondary = Color(0xFF0F766E),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCCFBF1),
    onSecondaryContainer = Color(0xFF042F2E),
    tertiary = Color(0xFFEA580C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFEDD5),
    onTertiaryContainer = Color(0xFF431407),
    background = Color(0xFFFAF8FF),
    onBackground = Color(0xFF1B1729),
    surface = Color.White,
    onSurface = Color(0xFF1B1729),
    surfaceVariant = Color(0xFFF1EEFB),
    onSurfaceVariant = Color(0xFF5B5470),
    outline = Color(0xFFC9C2DC),
    error = Color(0xFFDC2626),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC4B5FD),
    onPrimary = Color(0xFF2E1065),
    primaryContainer = Color(0xFF4C1D95),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF5EEAD4),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFDBA74),
    onTertiary = Color(0xFF431407),
    tertiaryContainer = Color(0xFF9A3412),
    onTertiaryContainer = Color(0xFFFFEDD5),
    background = Color(0xFF141021),
    onBackground = Color(0xFFF3F0FF),
    surface = Color(0xFF211A33),
    onSurface = Color(0xFFF3F0FF),
    surfaceVariant = Color(0xFF2E2647),
    onSurfaceVariant = Color(0xFFC9C2DC),
    outline = Color(0xFF6B6288),
    error = Color(0xFFFCA5A5),
)


/** Lively rounded shapes used by cards/buttons/fields across the app. */
val ZAllShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun ZAllTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    val dark = when (mode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    MaterialTheme(
        colorScheme = if (dark) DarkColors else LightColors,
        shapes = ZAllShapes,
        content = content,
    )
}
