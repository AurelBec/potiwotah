package io.github.aurelbec.potiwotah.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import io.github.aurelbec.potiwotah.R
import io.github.aurelbec.potiwotah.domain.ThemeMode

private val LightColors = lightColorScheme(
    primary = Color(0xFF006A99),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEFA),
    onPrimaryContainer = Color(0xFF0E4A66),
    secondary = Color(0xFF007864),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFAAEDDC),
    onSecondaryContainer = Color(0xFF1C5E47),
    tertiary = Color(0xFFB34252),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDE0),
    onTertiaryContainer = Color(0xFF8A2632),
    background = Color(0xFFFFFCF2),
    onBackground = Color(0xFF172E50),
    surface = Color(0xFFFFFCF2),
    onSurface = Color(0xFF172E50),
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
    MaterialTheme(typography = PotiType, colorScheme = if (isDark(mode)) DarkColors else LightColors, content = content)
}

fun skyColor(dark: Boolean) = if (dark) Color(0xFF173650) else Color(0xFFB8EAFF)

val Ink = Color(0xFF172E50)

/** Le blanc, le noir ou l'encre bleue : la couleur de texte qui se lit sur [background]. */
fun inkOn(background: Color): Color {
    val light = background.luminance()
    return when {
        light < .18f -> Color.White
        light < .31f -> Color.Black
        else -> Ink
    }
}

// These variable fonts default to their lightest weight unless the axis is set.
private fun family(id: Int, normal: Int, bold: Int) = FontFamily(
    Font(id, FontWeight.Normal, variationSettings = FontVariation.Settings(FontVariation.weight(normal))),
    Font(id, FontWeight.Bold, variationSettings = FontVariation.Settings(FontVariation.weight(bold))),
)

val DisplayFont = family(R.font.fredoka, 550, 650)
private val BodyFont = family(R.font.nunito, 600, 800)
private val PotiType = Typography().run {
    copy(
        headlineMedium = headlineMedium.copy(fontFamily = DisplayFont),
        headlineSmall = headlineSmall.copy(fontFamily = DisplayFont),
        titleLarge = titleLarge.copy(fontFamily = DisplayFont),
        titleMedium = titleMedium.copy(fontFamily = DisplayFont),
        titleSmall = titleSmall.copy(fontFamily = DisplayFont),
        bodyLarge = bodyLarge.copy(fontFamily = BodyFont),
        bodyMedium = bodyMedium.copy(fontFamily = BodyFont),
        bodySmall = bodySmall.copy(fontFamily = BodyFont),
        labelLarge = labelLarge.copy(fontFamily = BodyFont),
        labelMedium = labelMedium.copy(fontFamily = BodyFont),
        labelSmall = labelSmall.copy(fontFamily = BodyFont),
    )
}
