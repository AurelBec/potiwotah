package io.github.aurelbec.potiwotah.debug

import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.MascotStage
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoHistoryTest {
    private val today = LocalDate.of(2026, 12, 7)
    private val goalMl = 1500

    private fun demoDays(): List<DayProgress> {
        val amounts = DemoHistory.amountsPerDay(goalMl)
        return amounts.mapIndexed { index, day ->
            DayProgress(today.minusDays((amounts.size - index).toLong()), day.sum(), goalMl)
        }
    }

    @Test
    fun `chaque stade du potichat apparait dans l'historique de demo`() {
        assertEquals(MascotStage.entries.toSet(), demoDays().map { it.stage }.toSet())
    }

    @Test
    fun `l'historique de demo finit sur une serie de 3 jours`() {
        assertEquals(3, HydrationStats.of(demoDays(), today).streakDays)
    }

    @Test
    fun `les prises sont des multiples de 100 ml`() {
        DemoHistory.amountsPerDay(goalMl).flatten().forEach { assertEquals(0, it % 100) }
    }
}
