package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StageThresholdsTest {
    private val today = LocalDate.of(2026, 12, 13)
    private val custom = requireNotNull(StageThresholds.from(listOf(12, 35, 54, 75, 96)))

    @Test
    fun `les cinq transitions se font au premier millilitre qui atteint le seuil`() {
        val expectedMl = listOf(0, 181, 526, 811, 1126, 1441)
        MascotStage.entries.forEachIndexed { index, stage ->
            val start = expectedMl[index]
            assertEquals(start, custom.startMl(stage, 1501))
            assertEquals(stage, custom.stageAt(start, 1501))
            if (index > 0) assertEquals(MascotStage.entries[index - 1], custom.stageAt(start - 1, 1501))
        }
    }

    @Test
    fun `un seuil ne peut pas supprimer un stade ni deplacer le cactus`() {
        var thresholds = StageThresholds.DEFAULT
        for (stage in MascotStage.entries + MascotStage.entries.reversed()) {
            for (position in listOf(-1, 1, 50, 100, 150)) {
                thresholds = thresholds.withPosition(stage, position)
                assertEquals(0, thresholds.position(MascotStage.CACTUS))
                for (cat in MascotStage.entries) {
                    val ml = thresholds.startMl(cat, GoalHistory.MIN_GOAL_ML)
                    assertEquals(cat, thresholds.stageAt(ml, GoalHistory.MIN_GOAL_ML))
                }
            }
        }
        assertNull(StageThresholds.from(listOf(20, 20, 70, 90, 100)))
        assertNull(StageThresholds.from(listOf(0, 20, 70, 90, 100)))
        assertNull(StageThresholds.from(listOf(20, 50, 70, 90, 152)))
        assertNull(StageThresholds.from(listOf(20, 50, 70, 101, 120)))
    }

    @Test
    fun `la sirene a cent pour cent se distingue du premier ml au dessus`() {
        val normal = DayProgress(today, 1500, 1500)
        val atGoal = normal.copy(thresholds = normal.thresholds.withPosition(MascotStage.MERMAID, 100))
        assertEquals(MascotStage.CHAMPION, normal.stage)
        assertEquals(MascotStage.MERMAID, atGoal.stage)
        assertEquals(MascotStage.MERMAID, normal.copy(totalMl = 1501).stage)
        assertTrue(normal.goalReached)
        assertFalse(normal.copy(totalMl = 1450, thresholds = custom).goalReached)
    }

    @Test
    fun `la sirene peut attendre 110 pour cent sans retarder la reussite`() {
        val stage = MascotStage.MERMAID
        val defaults = StageThresholds.DEFAULT
        assertNull(defaults.percent(stage))
        val next = defaults.withPosition(stage, defaults.position(stage) + 1)
        assertEquals(101, next.percent(stage))
        val thresholds = defaults.withPosition(stage, defaults.position(stage) + 10)
        assertEquals(110, thresholds.percent(stage))
        val day = DayProgress(today, 1649, 1500, thresholds)
        assertTrue(day.goalReached)
        assertEquals(MascotStage.CHAMPION, day.stage)
        assertEquals(stage, day.copy(totalMl = 1650).stage)
    }

    @Test
    fun `un changement puis une remise a zero conservent les anciens bilans`() {
        val history = StageHistory(mapOf(today to custom, today.plusDays(2) to StageThresholds.DEFAULT))
        val days = (-1L..2L).map { offset ->
            val date = today.plusDays(offset)
            DayProgress(date, 600, 1500, history.on(date))
        }
        assertEquals(listOf(MascotStage.CAMEL, MascotStage.PIRATE, MascotStage.PIRATE, MascotStage.CAMEL), days.map { it.stage })
        val summary = MonthSummary.of(days, today.plusDays(3), days.first().day)
        assertEquals(mapOf(MascotStage.CAMEL to 2, MascotStage.PIRATE to 2), summary.daysByStage)
        assertEquals(0, summary.reachedDays)
    }
}
