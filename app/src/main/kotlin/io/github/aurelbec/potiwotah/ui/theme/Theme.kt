package io.github.aurelbec.potiwotah.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// DA kawaii (spec § 1) : bleu pastel, blanc, touches de menthe et de corail.
private val PotiwotahColors = lightColorScheme(
    primary = Color(0xFF3A8FB7),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3EEFA),
    onPrimaryContainer = Color(0xFF0F3B52),
    secondary = Color(0xFF4FA88A),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6F3E8),
    onSecondaryContainer = Color(0xFF113D2F),
    tertiary = Color(0xFFE9707C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDDE0),
    onTertiaryContainer = Color(0xFF4F1219),
    background = Color(0xFFF6FBFF),
    onBackground = Color(0xFF1F2A37),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1F2A37),
)

@Composable
fun PotiwotahTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = PotiwotahColors, content = content)
}
