package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** L'objectif fixé à partir d'une journée donnée, jusqu'au changement suivant. */
data class GoalChange(val effectiveFrom: LocalDate, val goalMl: Int)

/**
 * Historique des objectifs : chaque journée est jugée avec l'objectif en vigueur ce jour-là,
 * pour que changer d'objectif ne réécrive pas le passé (docs/adr/0003-prises-et-objectifs-dates.md).
 */
class GoalHistory(changes: List<GoalChange>) {
    private val changes = changes.sortedBy { it.effectiveFrom }

    fun goalOn(day: LocalDate): Int =
        changes.lastOrNull { !it.effectiveFrom.isAfter(day) }?.goalMl
            ?: DEFAULT_GOAL_ML

    companion object {
        /** L'objectif des journées d'avant le premier changement : le modifier réécrirait leur bilan. */
        const val DEFAULT_GOAL_ML = 1500
        const val STEP_ML = 100
        const val MIN_GOAL_ML = 500
        const val MAX_GOAL_ML = 5000

        fun clamp(goalMl: Int): Int = goalMl.coerceIn(MIN_GOAL_ML, MAX_GOAL_ML)
    }
}
