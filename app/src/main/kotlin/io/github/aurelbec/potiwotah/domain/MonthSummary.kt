package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** Le bilan du mois, sous le calendrier de l'onglet Stats. */
data class MonthSummary(
    val trackedDays: Int,
    val reachedDays: Int,
    val averageMl: Int,
    val daysByStage: Map<MascotStage, Int>,
) {
    companion object {
        val EMPTY = MonthSummary(0, 0, 0, emptyMap())

        /**
         * [days] : les journées du mois. Comme pour [HydrationStats], seules comptent les journées
         * terminées (avant [today]) et à partir de la toute première prise [firstDay].
         */
        fun of(days: List<DayProgress>, today: LocalDate, firstDay: LocalDate?): MonthSummary {
            if (firstDay == null) return EMPTY
            val tracked = days.filter { it.day.isBefore(today) && !it.day.isBefore(firstDay) }
            if (tracked.isEmpty()) return EMPTY
            return MonthSummary(
                trackedDays = tracked.size,
                reachedDays = tracked.count { it.goalReached },
                averageMl = tracked.sumOf { it.totalMl } / tracked.size,
                daysByStage = tracked.groupingBy { it.stage }.eachCount(),
            )
        }
    }
}
