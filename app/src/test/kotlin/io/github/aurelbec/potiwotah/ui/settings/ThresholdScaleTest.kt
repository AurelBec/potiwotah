package io.github.aurelbec.potiwotah.ui.settings

import io.github.aurelbec.potiwotah.domain.MascotStage
import io.github.aurelbec.potiwotah.domain.StageThresholds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ThresholdScaleTest {
    @Test
    fun `les deux extremites restent fixes meme avec la sirene a 150 pour cent`() {
        for (position in 91..151) {
            val thresholds = StageThresholds.DEFAULT.withPosition(MascotStage.MERMAID, position)
            val scale = ThresholdScale(thresholds, 300f, 62f)
            assertEquals(0f, scale.portraitOffset(MascotStage.MERMAID), .001f)
            assertEquals(300f, scale.portraitOffset(MascotStage.CACTUS), .001f)
            assertEquals(1f, scale.level(MascotStage.MERMAID), .001f)
            assertEquals(0f, scale.level(MascotStage.CACTUS), .001f)
            val top = thresholds.percent(MascotStage.MERMAID) ?: 100
            assertEquals(50f / top, scale.level(MascotStage.PIRATE), .001f)
            assertEquals(60f, scale.drag(50f, -3000f / top, MascotStage.PIRATE), .001f)
        }
    }

    @Test
    fun `les chats restent accessibles sur un petit ecran meme avec des seuils contigus`() {
        for (first in 1..96) {
            val thresholds = requireNotNull(StageThresholds.from((first..first + 4).toList()))
            val scale = ThresholdScale(thresholds, 240f, 62f)
            MascotStage.entries.forEach { stage ->
                assertTrue(scale.portraitOffset(stage) in 0f..240f)
                val above = MascotStage.entries.getOrNull(stage.ordinal + 2)
                if (above != null) {
                    assertTrue(scale.portraitOffset(stage) - scale.portraitOffset(above) >= 61.999f)
                }
            }
        }
    }

    @Test
    fun `un glissement lent cumule les fractions et bute sur les chats voisins`() {
        val scale = ThresholdScale(StageThresholds.DEFAULT, 400f, 62f)
        val stage = MascotStage.PIRATE
        var position = 50f
        repeat(40) { position = scale.drag(position, -0.5f, stage) }
        assertEquals(55f, position, .001f)
        assertEquals(21f, scale.drag(position, 500f, stage), .001f)
        assertEquals(69f, scale.drag(position, -500f, stage), .001f)
    }
}
