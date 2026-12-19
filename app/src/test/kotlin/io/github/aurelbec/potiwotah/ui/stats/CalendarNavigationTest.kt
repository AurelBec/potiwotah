package io.github.aurelbec.potiwotah.ui.stats

import io.github.aurelbec.potiwotah.domain.DayDetail
import io.github.aurelbec.potiwotah.domain.DayProgress
import io.github.aurelbec.potiwotah.domain.HydrationStats
import io.github.aurelbec.potiwotah.domain.MonthSummary
import java.time.LocalDate
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CalendarNavigationTest {
    private val first = LocalDate.of(2026, 12, 5)

    private fun calendar(today: LocalDate, shown: LocalDate): StatsUiState {
        val day = DayProgress(shown, 500, 1500)
        val days = listOf(day)
        return StatsUiState(
            today, first, HydrationStats.of(days, today), days,
            MonthSummary.of(days, today, first), DayDetail(day, emptyList()),
        )
    }

    @Test
    fun `les deux fleches sont inactives le premier mois`() {
        val december = calendar(first.plusDays(14), first)
        assertFalse(december.canGoBack)
        assertFalse(december.canGoForward)
    }

    @Test
    fun `en janvier la navigation fonctionne dans les deux sens entre decembre et janvier`() {
        val today = LocalDate.of(2027, 1, 1)
        val january = calendar(today, today)
        assertTrue(january.canGoBack)
        assertFalse(january.canGoForward)
        val december = calendar(today, first)
        assertFalse(december.canGoBack)
        assertTrue(december.canGoForward)
    }
}
