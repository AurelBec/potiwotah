package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityDaysTest {
    private val today = LocalDate.of(2026, 12, 19)
    private fun day(ago: Int, ml: Int) = DayProgress(today.minusDays(ago.toLong()), ml, 1500)

    @Test
    fun `les quatre jours vides de decembre ne deviennent pas des cactus`() {
        val days = (5 downTo 0).map { day(it, if (it == 5) 950 else 0) }
        val month = MonthSummary.of(days, today, days.first().day)
        assertEquals(1, month.trackedDays)
        assertEquals(950, month.averageMl)
        assertEquals(mapOf(MascotStage.PIRATE to 1), month.daysByStage)
        assertEquals(950, HydrationStats.of(days, today).averageMl)
        assertEquals(MonthSummary.EMPTY, MonthSummary.of(days.drop(1), today, days.first().day))
    }

    @Test
    fun `un vrai cactus compte et une pause interrompt la serie`() {
        val days = listOf(day(4, 100), day(3, 1500), day(2, 0), day(1, 1500), day(0, 100))
        val month = MonthSummary.of(days, today, days.first().day)
        assertEquals(3, month.trackedDays)
        assertEquals(1, month.daysByStage[MascotStage.CACTUS])
        assertEquals(1, month.bestStreak)
        assertEquals(HydrationStats(1033, 66, 1), HydrationStats.of(days, today))
    }

    @Test
    fun `la fenetre reste de trente jours calendaires`() {
        val days = listOf(day(31, 100), day(30, 1500), day(1, 0), day(0, 200))
        assertEquals(HydrationStats(1500, 100, 0), HydrationStats.of(days, today))
    }
}
