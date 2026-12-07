package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class HydrationStatsTest {
    private val today = LocalDate.of(2026, 12, 7)

    /** Journées consécutives finissant aujourd'hui ; `totals` va de la plus ancienne à aujourd'hui. */
    private fun days(vararg totals: Int, goalMl: Int = 2000): List<DayProgress> =
        totals.mapIndexed { index, total ->
            DayProgress(today.minusDays((totals.size - 1 - index).toLong()), total, goalMl)
        }

    @Test
    fun `aucune donnee donne des indicateurs a zero`() {
        assertEquals(HydrationStats(0, 0, 0), HydrationStats.of(emptyList(), today))
    }

    @Test
    fun `moyenne et reussite ignorent aujourd'hui et les jours avant la premiere prise`() {
        // 0 (avant la 1re prise) · 1000 · 2000 · 3000 · 500 (aujourd'hui, en cours)
        val stats = HydrationStats.of(days(0, 1000, 2000, 3000, 500), today)
        assertEquals(2000, stats.averageMl)
        assertEquals(66, stats.successRatePercent) // 2 jours réussis sur 3
    }

    @Test
    fun `la serie s'arrete a hier tant qu'aujourd'hui n'est pas atteint`() {
        val stats = HydrationStats.of(days(2000, 1000, 2000, 2500, 300), today)
        assertEquals(2, stats.streakDays)
    }

    @Test
    fun `la serie inclut aujourd'hui des que l'objectif est atteint`() {
        val stats = HydrationStats.of(days(2000, 2000, 2100), today)
        assertEquals(3, stats.streakDays)
    }

    @Test
    fun `un jour rate remet la serie a zero`() {
        val stats = HydrationStats.of(days(2000, 2000, 0, 100), today)
        assertEquals(0, stats.streakDays)
    }
}
