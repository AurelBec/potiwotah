package io.github.aurelbec.potiwotah.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import io.github.aurelbec.potiwotah.domain.Ambience
import io.github.aurelbec.potiwotah.domain.Season
import io.github.aurelbec.potiwotah.ui.theme.inkOn
import kotlin.math.abs
import kotlin.math.max
import org.junit.Assert.assertTrue
import org.junit.Test

class IslandColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + .05f) / (dark + .05f)
    }

    private fun gap(a: Color, b: Color) = max(abs(a.red - b.red), max(abs(a.green - b.green), abs(a.blue - b.blue)))

    private fun day(season: Season) = (0 until 24 * 60).map { Ambience(season, it, null).landscape() }

    @Test
    fun `les onglets restent lisibles en toute saison et à toute heure`() {
        for (season in Season.entries) day(season).forEachIndexed { minute, landscape ->
            val colors = landscape.island()
            val at = "$season à $minute min"
            assertTrue(at, contrast(colors.content, colors.container) >= 4.5f)
            assertTrue(at, contrast(colors.content, colors.indicator) >= 4.5f)
            assertTrue(at, contrast(colors.indicator, colors.container) >= 1.2f)
        }
    }

    @Test
    fun `la pastille ne change jamais de teinte d'un coup`() {
        for (season in Season.entries) day(season).zipWithNext { before, after ->
            // Quand le sol passe du clair au sombre, tout le texte de l'accueil bascule en même temps.
            if (inkOn(Color(before.shore)) == Color.White != (inkOn(Color(after.shore)) == Color.White)) return@zipWithNext
            assertTrue("$season", gap(before.island().indicator, after.island().indicator) < .02f)
        }
    }
}
