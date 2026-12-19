package io.github.aurelbec.potiwotah.domain

import java.time.LocalDate

/** Les indicateurs de l'onglet Statistiques. */
data class HydrationStats(
    val averageMl: Int,
    val successRatePercent: Int,
    val streakDays: Int,
) {
    companion object {
        /**
         * [days] : journées consécutives finissant aujourd'hui, les journées sans prise à 0 ml.
         *
         * - Moyenne et taux de réussite portent sur les [windowDays] dernières journées terminées :
         *   aujourd'hui est exclu (encore en cours), tout comme les journées sans
         *   prise.
         * - La série compte aujourd'hui seulement si l'objectif y est déjà atteint ; sinon elle
         *   s'arrête à hier, pour ne pas tomber à 0 chaque matin.
         */
        fun of(days: List<DayProgress>, today: LocalDate, windowDays: Int = 30): HydrationStats {
            val tracked = days.filter { it.totalMl > 0 }
            val start = today.minusDays(windowDays.toLong())
            val completed = tracked.filter { it.day >= start && it.day < today }

            val average = if (completed.isEmpty()) 0 else completed.sumOf { it.totalMl } / completed.size
            val successRate =
                if (completed.isEmpty()) 0 else completed.count { it.goalReached } * 100 / completed.size

            val reachedDays = tracked.filter { it.goalReached }.map { it.day }.toSet()
            var cursor = if (today in reachedDays) today else today.minusDays(1)
            var streak = 0
            while (cursor in reachedDays) {
                streak++
                cursor = cursor.minusDays(1)
            }

            return HydrationStats(average, successRate, streak)
        }
    }
}
