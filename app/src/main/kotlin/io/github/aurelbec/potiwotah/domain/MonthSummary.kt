package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** Le bilan du mois, sous le calendrier de l'onglet Stats. */
data class MonthSummary(
    val trackedDays: Int,
    val reachedDays: Int,
    val averageMl: Int,
    val bestStreak: Int = 0,
    val daysByStage: Map<MascotStage, Int>,
    val reachedByStage: Map<MascotStage, Int> = emptyMap(),
) {
    companion object {
        val EMPTY = MonthSummary(0, 0, 0, daysByStage = emptyMap())

        /**
         * [days] : les journées du mois. Comme pour [HydrationStats], seules comptent les journées
         * avec une prise, de [firstDay] à [today] inclus.
         */
        fun of(days: List<DayProgress>, today: LocalDate, firstDay: LocalDate?): MonthSummary {
            if (firstDay == null) return EMPTY
            val tracked = days.filter { it.totalMl > 0 && it.day in firstDay..today }
            if (tracked.isEmpty()) return EMPTY
            var run = 0
            var best = 0
            var previous: LocalDate? = null
            for (day in tracked.sortedBy { it.day }) {
                if (day.day != previous?.plusDays(1)) run = 0
                run = if (day.goalReached) run + 1 else 0
                best = maxOf(run, best)
                previous = day.day
            }
            return MonthSummary(
                bestStreak = best,
                trackedDays = tracked.size,
                reachedDays = tracked.count { it.goalReached },
                averageMl = tracked.sumOf { it.totalMl } / tracked.size,
                daysByStage = tracked.groupingBy { it.stage }.eachCount(),
                reachedByStage = tracked.filter { it.goalReached }.groupingBy { it.stage }.eachCount(),
            )
        }
    }
}
