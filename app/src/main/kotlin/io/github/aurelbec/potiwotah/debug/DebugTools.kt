package io.github.aurelbec.potiwotah.debug

import io.github.aurelbec.potiwotah.data.HydrationRepository
import io.github.aurelbec.potiwotah.reminders.Reminders
import java.time.Clock
import java.time.Duration
import java.time.LocalDate
import kotlin.math.roundToInt

/** Les actions du menu debug (build debug uniquement), pour tester sans attendre des jours. */
class DebugTools(
    private val hydration: HydrationRepository,
    private val reminders: Reminders,
    private val clock: Clock,
) {
    fun historySize(fullMonth: Boolean) = DemoHistory.dayCount(LocalDate.now(clock), fullMonth)

    suspend fun seedHistory(includePreviousMonth: Boolean = false): Int {
        val today = LocalDate.now(clock)
        val days = DemoHistory.days(today, hydration.todayProgress().goalMl, includePreviousMonth)
        hydration.overwriteDays(days)
        return days.size
    }

    suspend fun clearToday() = hydration.overwriteDays(mapOf(LocalDate.now(clock) to emptyList()))

    /** False si la permission de notification manque. */
    suspend fun sendReminderNow(): Boolean = reminders.sendNow()

    suspend fun scheduleReminderInOneMinute() = reminders.scheduleTestAlarm(Duration.ofMinutes(1))
}

/** Un historique de démo où chaque stade du potichat apparaît, et dont les 3 dernières journées font une série. */
object DemoHistory {
    fun dayCount(today: LocalDate, includePreviousMonth: Boolean): Int {
        val sincePreviousMonth = today.minusMonths(1).lengthOfMonth() + today.dayOfMonth - 1
        return if (includePreviousMonth) maxOf(45, sincePreviousMonth) else 45
    }

    // Répéter le cycle en l’ancrant à hier pour conserver la série finale de trois jours.
    private val fractions = listOf(0.1, 0.35, 0.6, 0.8, 0.95, 1.2, 0.5, 1.0, 1.4, 0.25, 0.9, 1.0, 1.1, 1.3)

    fun days(today: LocalDate, goalMl: Int, includePreviousMonth: Boolean = false): Map<LocalDate, List<Int>> {
        return (1..dayCount(today, includePreviousMonth)).associate { ago ->
            val fraction = fractions[fractions.lastIndex - (ago - 1) % fractions.size]
            today.minusDays(ago.toLong()) to split((goalMl * fraction / 100).roundToInt() * 100)
        }
    }

    /** Découpe un total en prises de 500 ml, puis de 100 ml. */
    private fun split(totalMl: Int): List<Int> =
        List(totalMl / 500) { 500 } + List(totalMl % 500 / 100) { 100 }
}
