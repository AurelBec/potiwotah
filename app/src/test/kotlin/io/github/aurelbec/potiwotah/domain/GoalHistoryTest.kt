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
    fun `avant le premier changement, on prend le premier objectif connu`() {
        val history = GoalHistory(listOf(GoalChange(dec5, 2000)))
        assertEquals(2000, history.goalOn(dec1))
    }

    @Test
    fun `l'objectif reste dans les bornes`() {
        assertEquals(GoalHistory.MIN_GOAL_ML, GoalHistory.clamp(0))
        assertEquals(GoalHistory.MAX_GOAL_ML, GoalHistory.clamp(99_999))
        assertEquals(1800, GoalHistory.clamp(1800))
    }
}
