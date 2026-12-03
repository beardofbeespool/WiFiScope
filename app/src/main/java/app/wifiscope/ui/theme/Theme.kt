package app.wifiscope.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import app.wifiscope.data.ThemeMode
import app.wifiscope.model.SignalQuality

// Fallback palette (a calm teal) for phones without dynamic color (Android < 12),
// or when the user turns dynamic color off.
private val LightColors =
    lightColorScheme(
        primary = Color(0xFF006A62), onPrimary = Color.White,
        primaryContainer = Color(0xFF9EF2E6), onPrimaryContainer = Color(0xFF00201D),
        secondary = Color(0xFF4A635F), secondaryContainer = Color(0xFFCCE8E2), onSecondaryContainer = Color(0xFF05201C),
        tertiary = Color(0xFF45617A), tertiaryContainer = Color(0xFFCCE5FF), onTertiaryContainer = Color(0xFF001E31),
        background = Color(0xFFF4FBF8), surface = Color(0xFFF4FBF8),
    )

private val DarkColors =
    darkColorScheme(
        primary = Color(0xFF82D5CA), onPrimary = Color(0xFF003732),
        primaryContainer = Color(0xFF005049), onPrimaryContainer = Color(0xFF9EF2E6),
        secondary = Color(0xFFB1CCC6), secondaryContainer = Color(0xFF334B47), onSecondaryContainer = Color(0xFFCCE8E2),
        tertiary = Color(0xFFADCAE6), tertiaryContainer = Color(0xFF2D4961), onTertiaryContainer = Color(0xFFCCE5FF),
        background = Color(0xFF0E1513), surface = Color(0xFF0E1513),
    )

/**
 * App theme. MaterialExpressiveTheme = MaterialTheme + the Expressive defaults
 * (springier motion, updated component shapes). We pass MotionScheme.expressive()
 * so buttons/sheets get the bouncy-but-quick M3 Expressive feel.
 */
@Composable
fun WifiScopeTheme(
    themeMode: ThemeMode,
    dynamicColor: Boolean,
    content: @Composable () -> Unit,
) {
    val dark =
        when (themeMode) {
            ThemeMode.SYSTEM -> isSystemInDarkTheme()
            ThemeMode.LIGHT -> false
            ThemeMode.DARK -> true
        }
    val context = LocalContext.current
    val colors =
        when {
            // "Material You": colors extracted from the user's wallpaper (Android 12+)
            dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
                if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
            dark -> DarkColors
            else -> LightColors
        }
    MaterialExpressiveTheme(
        colorScheme = colors,
        motionScheme = MotionScheme.expressive(),
        content = content,
    )
}

/** True when the current theme is dark (works with dynamic color too). */
@Composable
fun isDarkTheme(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

/**
 * Signal colours are *semantic* (green = good, red = bad), so they stay fixed
 * instead of following the wallpaper. Each has a light- and dark-theme variant
 * so it stays readable on both backgrounds.
 */
@Composable
fun SignalQuality.color(): Color {
    val dark = isDarkTheme()
    return when (this) {
        SignalQuality.EXCELLENT, SignalQuality.GOOD -> if (dark) Color(0xFF7FD992) else Color(0xFF1B7A35)
        SignalQuality.FAIR -> if (dark) Color(0xFFE8C15A) else Color(0xFF8A6400)
        SignalQuality.WEAK -> if (dark) Color(0xFFFFA26B) else Color(0xFFB04A00)
        SignalQuality.POOR -> MaterialTheme.colorScheme.error
    }
}

// Distinct hues for drawing many APs on one graph.
private val SeriesLight =
    listOf(0xFF1565C0, 0xFFC62828, 0xFF2E7D32, 0xFF6A1B9A, 0xFFEF6C00, 0xFF00838F, 0xFFAD1457, 0xFF558B2F, 0xFF4527A0, 0xFF795548)
private val SeriesDark =
    listOf(0xFF90CAF9, 0xFFEF9A9A, 0xFFA5D6A7, 0xFFCE93D8, 0xFFFFCC80, 0xFF80DEEA, 0xFFF48FB1, 0xFFC5E1A5, 0xFFB39DDB, 0xFFBCAAA4)

/** Stable color per BSSID — the same AP keeps its color across scans and screens. */
fun seriesColor(bssid: String, dark: Boolean): Color {
    val palette = if (dark) SeriesDark else SeriesLight
    return Color(palette[Math.floorMod(bssid.hashCode(), palette.size)])
}
