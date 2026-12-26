package io.github.aurelbec.potiwotah.ui

import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneryMotionTest {
    private val frames = (0..3600).map { it / 30f }

    @Test
    fun `chaque ampoule clignote en fondu et a son propre rythme`() {
        val bulbs = (0 until 16).map { bulb -> frames.map { bulbGlow(it, bulb) } }
        for (glow in bulbs) {
            assertTrue(glow.all { it in 0f..1f })
            assertTrue(glow.any { it == 0f } && glow.any { it == 1f })
            assertTrue(glow.zipWithNext().all { (a, b) -> abs(b - a) < .2f })
        }
        assertTrue(bulbs.toSet().size == bulbs.size)
        // Jamais toute la guirlande d'un coup.
        assertTrue(frames.indices.all { frame -> bulbs.any { it[frame] > .5f } })
    }

    @Test
    fun `le vent ne fait jamais reculer les feuilles`() {
        assertTrue(frames.zipWithNext().all { (a, b) -> gustTravel(b) - gustTravel(a) in -1e-3f..0.1f })
    }
}
