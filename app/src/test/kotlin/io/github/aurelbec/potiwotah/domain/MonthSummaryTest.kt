package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class MonthSummaryTest {
    private val today = LocalDate.of(2026, 12, 7)

    private fun day(dayOfMonth: Int, totalMl: Int) = DayProgress(LocalDate.of(2026, 12, dayOfMonth), totalMl, 1500)

    @Test
    fun `la meilleure serie ignore les trous et la journee en cours`() {
        val days = listOf(day(1, 1500), day(2, 1700), day(4, 1500), day(5, 0), day(6, 1700), day(7, 1800))
        assertEquals(2, MonthSummary.of(days, today, days.first().day).bestStreak)
        assertEquals(1, MonthSummary.of(days.takeLast(2), today, days.first().day).bestStreak)
    }

    @Test
    fun `sans aucune prise, bilan vide`() {
        assertEquals(MonthSummary.EMPTY, MonthSummary.of(listOf(day(1, 0)), today, firstDay = null))
    }

    @Test
    fun `seules les journees terminees depuis la premiere prise comptent`() {
        val days = listOf(day(1, 0), day(2, 1500), day(3, 600), day(4, 1600), day(7, 2000))
        val summary = MonthSummary.of(days, today, firstDay = LocalDate.of(2026, 12, 2))
        assertEquals(3, summary.trackedDays) // le 1er est avant la 1re prise, le 7 est aujourd'hui
        assertEquals(2, summary.reachedDays)
        assertEquals(1233, summary.averageMl)
        assertEquals(mapOf(MascotStage.CHAMPION to 1, MascotStage.CAMEL to 1, MascotStage.MERMAID to 1), summary.daysByStage)
    }
}
