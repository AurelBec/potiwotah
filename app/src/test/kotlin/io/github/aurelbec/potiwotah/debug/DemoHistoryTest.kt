package io.github.aurelbec.potiwotah.debug

import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.MascotStage
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class DemoHistoryTest {
    private val today = LocalDate.of(2026, 12, 19)
    private val goalMl = 1500

    private fun demoDays() = DemoHistory.days(today, goalMl).toSortedMap().map { (date, amounts) ->
        DayProgress(date, amounts.sum(), goalMl)
    }

    @Test
    fun `les 45 jours consecutifs finissent hier et permettent de changer de mois`() {
        val days = demoDays()
        assertEquals((45L downTo 1L).map { today.minusDays(it) }, days.map { it.day })
        assertEquals(LocalDate.of(2026, 11, 4), days.first().day)
    }

    @Test
    fun `le mois precedent complet ajoute seulement les jours manquants`() {
        val full = DemoHistory.days(today, goalMl, includePreviousMonth = true)
        assertEquals((48L downTo 1L).map { today.minusDays(it) }, full.keys.sorted())
        DemoHistory.days(today, goalMl).forEach { (day, amounts) -> assertEquals(amounts, full[day]) }
        val january = LocalDate.of(2027, 1, 1)
        assertEquals(DemoHistory.days(january, goalMl), DemoHistory.days(january, goalMl, true))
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
        DemoHistory.days(today, goalMl).values.flatten().forEach { assertEquals(0, it % 100) }
    }
}
