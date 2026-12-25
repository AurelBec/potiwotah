package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class GoalHistoryTest {
    private val dec1 = LocalDate.of(2026, 12, 1)
    private val dec5 = LocalDate.of(2026, 12, 5)

    @Test
    fun `sans changement, l'objectif par defaut s'applique`() {
        assertEquals(GoalHistory.DEFAULT_GOAL_ML, GoalHistory(emptyList()).goalOn(dec1))
    }

    @Test
    fun `chaque journee garde l'objectif en vigueur ce jour-la`() {
        val history = GoalHistory(listOf(GoalChange(dec5, 2000), GoalChange(dec1, 1500)))
        assertEquals(1500, history.goalOn(dec1))
        assertEquals(1500, history.goalOn(dec5.minusDays(1)))
        assertEquals(2000, history.goalOn(dec5))
        assertEquals(2000, history.goalOn(dec5.plusDays(30)))
    }

    @Test
    fun `le premier changement d'objectif garde l'objectif par defaut et la serie des jours passes`() {
        val history = GoalHistory(listOf(GoalChange(dec5, 2000)))
        assertEquals(GoalHistory.DEFAULT_GOAL_ML, history.goalOn(dec1))
        val days = (1L..4L).map { dec5.minusDays(it) }.map { DayProgress(it, 1500, history.goalOn(it)) }
        assertEquals(HydrationStats(1500, 100, 4), HydrationStats.of(days, dec5))
    }

    @Test
    fun `l'objectif reste dans les bornes`() {
        assertEquals(GoalHistory.MIN_GOAL_ML, GoalHistory.clamp(0))
        assertEquals(GoalHistory.MAX_GOAL_ML, GoalHistory.clamp(99_999))
        assertEquals(1800, GoalHistory.clamp(1800))
    }
}
