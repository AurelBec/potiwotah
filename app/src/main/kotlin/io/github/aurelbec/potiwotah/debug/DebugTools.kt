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
    /** Remplace les journées avant aujourd'hui par [DemoHistory] ; renvoie le nombre de journées écrites. */
    suspend fun seedHistory(): Int {
        val goalMl = hydration.todayProgress().goalMl
        val today = LocalDate.now(clock)
        val days = DemoHistory.amountsPerDay(goalMl)
        days.forEachIndexed { index, amounts ->
            hydration.overwriteDay(today.minusDays((days.size - index).toLong()), amounts)
        }
        return days.size
    }

    suspend fun clearToday() = hydration.overwriteDay(LocalDate.now(clock), emptyList())

    /** False si la permission de notification manque. */
    suspend fun sendReminderNow(): Boolean = reminders.sendNow()

    fun scheduleReminderInOneMinute() = reminders.scheduleTestAlarm(Duration.ofMinutes(1))
}

/** Un historique de démo où chaque stade du potichat apparaît, et dont les 3 dernières journées font une série. */
object DemoHistory {
    /** Progression de chaque journée, de la plus ancienne à hier. */
    val fractions = listOf(0.1, 0.35, 0.6, 0.8, 0.95, 1.2, 0.5, 1.0, 1.4, 0.25, 0.9, 1.0, 1.1, 1.3)

    /** Les prises de chaque journée, arrondies à 100 ml, de la plus ancienne à hier. */
    fun amountsPerDay(goalMl: Int): List<List<Int>> =
        fractions.map { fraction -> split((goalMl * fraction / 100).roundToInt() * 100) }

    /** Découpe un total en prises de 500 ml, puis de 100 ml. */
    private fun split(totalMl: Int): List<Int> =
        List(totalMl / 500) { 500 } + List(totalMl % 500 / 100) { 100 }
}
