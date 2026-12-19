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
         * - La fenêtre de [windowDays] jours calendaires inclut aujourd’hui.
         *   Seules les journées avec prise entrent dans la moyenne et le taux de réussite.
         * - La série compte aujourd'hui seulement si l'objectif y est déjà atteint ; sinon elle
         *   s'arrête à hier, pour ne pas tomber à 0 chaque matin.
         */
        fun of(days: List<DayProgress>, today: LocalDate, windowDays: Int = 30): HydrationStats {
            val tracked = days.filter { it.totalMl > 0 }
            val start = today.minusDays(windowDays.toLong() - 1)
            val active = tracked.filter { it.day >= start && it.day <= today }

            val average = if (active.isEmpty()) 0 else active.sumOf { it.totalMl } / active.size
            val successRate =
                if (active.isEmpty()) 0 else active.count { it.goalReached } * 100 / active.size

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
