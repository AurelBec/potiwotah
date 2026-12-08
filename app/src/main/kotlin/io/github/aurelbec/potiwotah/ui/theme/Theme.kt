package io.github.aurelbec.potiwotah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import io.github.aurelbec.potiwotah.domain.ThemeMode

// DA kawaii (spec § 1) : bleu pastel, blanc, touches de menthe et de corail. Provisoire : la
// direction artistique reste à faire (docs/ARCHITECTURE.md).
private val LightColors = lightColorScheme(
    primary = Color(0xFF3A8FB7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEFA),
    onPrimaryContainer = Color(0xFF0E4A66),
    secondary = Color(0xFF4FA88A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F3E8),
    onSecondaryContainer = Color(0xFF1C5E47),
    tertiary = Color(0xFFE9707C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDE0),
    onTertiaryContainer = Color(0xFF8A2632),
    background = Color(0xFFF6FBFF),
    onBackground = Color(0xFF1F2A37),
    surface = Color(0xFFF6FBFF),
    onSurface = Color(0xFF1F2A37),
    surfaceVariant = Color(0xFFEAF4FA),
    onSurfaceVariant = Color(0xFF5B6B7B),
    outline = Color(0xFF8FB4C8),
    outlineVariant = Color(0xFFDCE8F0),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFEFF6FB),
    surfaceContainerHigh = Color(0xFFE6F1F8),
    surfaceContainerHighest = Color(0xFFDDEBF4),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF6FBBDD),
    onPrimary = Color(0xFF06222F),
    primaryContainer = Color(0xFF1D4A60),
    onPrimaryContainer = Color(0xFFCBEAF8),
    secondary = Color(0xFF6CC4A4),
    onSecondary = Color(0xFF07261B),
    secondaryContainer = Color(0xFF1B4537),
    onSecondaryContainer = Color(0xFFC8F0E0),
    tertiary = Color(0xFFF08C96),
    onTertiary = Color(0xFF4A1219),
    tertiaryContainer = Color(0xFF4A2328),
    onTertiaryContainer = Color(0xFFFFD3D8),
    background = Color(0xFF0F1A21),
    onBackground = Color(0xFFE3EDF3),
    surface = Color(0xFF0F1A21),
    onSurface = Color(0xFFE3EDF3),
    surfaceVariant = Color(0xFF1F313C),
    onSurfaceVariant = Color(0xFF9DB0BE),
    outline = Color(0xFF5E7A8A),
    outlineVariant = Color(0xFF2A3C48),
    surfaceContainerLowest = Color(0xFF0B151B),
    surfaceContainerLow = Color(0xFF17242D),
    surfaceContainer = Color(0xFF1A2933),
    surfaceContainerHigh = Color(0xFF22333E),
    surfaceContainerHighest = Color(0xFF2A3C48),
)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun PotiwotahTheme(mode: ThemeMode = ThemeMode.SYSTEM, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (isDark(mode)) DarkColors else LightColors, content = content)
}
