package io.github.aurelbec.potiwotah.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class MascotStageTest {
    private fun stageAt(totalMl: Int) = MascotStage.of(totalMl, goalMl = 2000)

    @Test
    fun `chaque palier de la spec donne le bon stade`() {
        assertEquals(MascotStage.CACTUS, stageAt(0))
        assertEquals(MascotStage.CACTUS, stageAt(399)) // 19,95 %
        assertEquals(MascotStage.CAMEL, stageAt(400)) // 20 %
        assertEquals(MascotStage.CAMEL, stageAt(999))
        assertEquals(MascotStage.PIRATE, stageAt(1000)) // 50 %
        assertEquals(MascotStage.PIRATE, stageAt(1399))
        assertEquals(MascotStage.FISH, stageAt(1400)) // 70 %
        assertEquals(MascotStage.FISH, stageAt(1799))
        assertEquals(MascotStage.CHAMPION, stageAt(1800)) // 90 %
        assertEquals(MascotStage.CHAMPION, stageAt(2000)) // 100 % pile
    }

    @Test
    fun `au-dela de l'objectif le chat devient sirene`() {
        assertEquals(MascotStage.MERMAID, stageAt(2001))
        assertEquals(MascotStage.MERMAID, stageAt(5000))
    }

    @Test
    fun `l'objectif est atteint a 100 pourcent, pas des le stade champion`() {
        val day = java.time.LocalDate.of(2026, 12, 7)
        assertEquals(false, DayProgress(day, totalMl = 1900, goalMl = 2000).goalReached)
        assertEquals(true, DayProgress(day, totalMl = 2000, goalMl = 2000).goalReached)
    }
}
