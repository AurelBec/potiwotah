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

class TabColorsTest {
    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + .05f) / (dark + .05f)
    }

    private fun gap(a: Color, b: Color) = max(abs(a.red - b.red), max(abs(a.green - b.green), abs(a.blue - b.blue)))

    private fun day(season: Season) = (0 until 24 * 60).map { Ambience(season, it, null).landscape() }

    @Test
    fun `les textes restent lisibles sur la mer et sur le sable en toute saison et à toute heure`() {
        for (season in Season.entries) day(season).forEachIndexed { minute, landscape ->
            val sea = Color(landscape.sea)
            val shore = Color(landscape.shore)
            val colors = landscape.tabs()
            val at = "$season à $minute min"
            assertTrue(at, contrast(colors.content, sea) >= 4.5f)
            assertTrue(at, contrast(colors.content, colors.indicator) >= 4.5f)
            assertTrue(at, contrast(colors.indicator, sea) >= 1.2f)
            assertTrue(at, contrast(inkOn(shore), shore) >= 4.5f)
        }
    }

    @Test
    fun `la pastille ne change jamais de teinte d'un coup`() {
        for (season in Season.entries) day(season).zipWithNext { before, after ->
            // Quand la mer passe du clair au sombre, le texte des onglets bascule en même temps.
            if (before.tabs().content == Color.White != (after.tabs().content == Color.White)) return@zipWithNext
            assertTrue("$season", gap(before.tabs().indicator, after.tabs().indicator) < .02f)
        }
    }
}
