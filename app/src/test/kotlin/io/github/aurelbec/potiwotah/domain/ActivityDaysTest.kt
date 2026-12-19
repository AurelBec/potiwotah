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
        assertEquals(4, month.trackedDays)
        assertEquals(2, month.daysByStage[MascotStage.CACTUS])
        assertEquals(1, month.bestStreak)
        assertEquals(HydrationStats(800, 50, 1), HydrationStats.of(days, today))
    }

    @Test
    fun `la fenetre reste de trente jours calendaires`() {
        val days = listOf(day(31, 100), day(30, 1500), day(29, 1600), day(1, 0), day(0, 200), day(-1, 500))
        assertEquals(HydrationStats(900, 50, 0), HydrationStats.of(days, today))
    }

    @Test
    fun `la prise du jour met a jour le bilan et la flamme une seule fois et peut etre annulee`() {
        val history = listOf(day(2, 1500), day(1, 1500))
        fun check(ml: Int, expected: HydrationStats, active: Int) {
            val days = history + day(0, ml)
            val month = MonthSummary.of(days, today, history.first().day)
            assertEquals(expected, HydrationStats.of(days, today))
            assertEquals(active, month.trackedDays)
            assertEquals(expected.averageMl, month.averageMl)
            assertEquals(expected.streakDays, month.reachedDays)
            assertEquals(expected.streakDays, month.bestStreak)
            assertEquals(active, month.daysByStage.values.sum())
        }
        check(0, HydrationStats(1500, 100, 2), 2)
        check(1200, HydrationStats(1400, 66, 2), 3)
        check(1500, HydrationStats(1500, 100, 3), 3)
        check(1800, HydrationStats(1600, 100, 3), 3)
        check(1200, HydrationStats(1400, 66, 2), 3)
        check(0, HydrationStats(1500, 100, 2), 2)
    }

    @Test
    fun `le premier du mois prolonge la serie globale mais demarre son propre bilan`() {
        val first = LocalDate.of(2027, 1, 1)
        val days = (365 downTo 0).map { DayProgress(first.minusDays(it.toLong()), 1500, 1500) }
        assertEquals(366, HydrationStats.of(days, first).streakDays)
        val month = MonthSummary.of(listOf(days.last()), first, days.first().day)
        assertEquals(1, month.bestStreak)
        assertEquals(1, month.trackedDays)
    }
}
