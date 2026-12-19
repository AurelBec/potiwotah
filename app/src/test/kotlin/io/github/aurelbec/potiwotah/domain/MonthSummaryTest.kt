package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthSummaryTest {
    private val today = LocalDate.of(2026, 12, 7)

    private fun day(dayOfMonth: Int, totalMl: Int) = DayProgress(LocalDate.of(2026, 12, dayOfMonth), totalMl, 1500)

    @Test
    fun `les barres distinguent les jours avec et sans objectif atteint pour chaque stade`() {
        val earlyMermaid = StageThresholds.DEFAULT.withPosition(MascotStage.MERMAID, 95)
        val days = listOf(
            day(1, 1350), day(2, 1500), day(3, 0),
            day(4, 1450).copy(thresholds = earlyMermaid), day(7, 1600),
        )
        val summary = MonthSummary.of(days, today, days.first().day)
        assertEquals(mapOf(MascotStage.CHAMPION to 2, MascotStage.MERMAID to 2), summary.daysByStage)
        assertEquals(mapOf(MascotStage.CHAMPION to 1, MascotStage.MERMAID to 1), summary.reachedByStage)
        assertEquals(summary.reachedDays, summary.reachedByStage.values.sum())
    }

    @Test
    fun `la meilleure serie respecte les interruptions et inclut aujourd’hui`() {
        val days = listOf(day(1, 1500), day(2, 1700), day(4, 1500), day(5, 0), day(6, 1700), day(7, 1800))
        assertEquals(2, MonthSummary.of(days, today, days.first().day).bestStreak)
        assertEquals(2, MonthSummary.of(days.takeLast(2), today, days.first().day).bestStreak)
    }

    @Test
    fun `sans aucune prise, bilan vide`() {
        assertEquals(MonthSummary.EMPTY, MonthSummary.of(listOf(day(1, 0)), today, firstDay = null))
    }

    @Test
    fun `les jours actifs comptent jusque ce jour inclus`() {
        val days = listOf(day(1, 0), day(2, 1500), day(3, 600), day(4, 1600), day(7, 2000))
        val summary = MonthSummary.of(days, today, firstDay = LocalDate.of(2026, 12, 2))
        assertEquals(4, summary.trackedDays) // le 1er est avant la 1re prise, le 7 est aujourd'hui
        assertEquals(3, summary.reachedDays)
        assertEquals(1425, summary.averageMl)
        assertEquals(mapOf(MascotStage.CHAMPION to 1, MascotStage.CAMEL to 1, MascotStage.MERMAID to 2), summary.daysByStage)
    }
}
