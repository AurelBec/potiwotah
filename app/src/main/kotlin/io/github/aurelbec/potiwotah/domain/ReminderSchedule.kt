package io.github.aurelbec.potiwotah.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderMode(val label: String) {
    DEFAULT("Toutes les 2 h"),
    CUSTOM("Heures choisies"),
    INTERVAL("Intervalle"),
}

/** Le programme des rappels « Bois de l'eau » (spec § Onglet 3). */
data class ReminderSchedule(
    val enabled: Boolean = false,
    val mode: ReminderMode = ReminderMode.DEFAULT,
    val customTimes: List<LocalTime> = emptyList(),
    val intervalStart: LocalTime = LocalTime.of(9, 0),
    val intervalEnd: LocalTime = LocalTime.of(19, 0),
    val intervalMinutes: Int = 120,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    /** Plus de rappel une fois l'objectif du jour atteint. */
    val quietOnceGoalReached: Boolean = true,
    /** Pas de rappel si une prise date de moins de [RECENT_INTAKE]. */
    val skipAfterRecentIntake: Boolean = false,
) {
    val times: List<LocalTime>
        get() = when (mode) {
            ReminderMode.DEFAULT -> DEFAULT_TIMES
            ReminderMode.CUSTOM -> customTimes.distinct().sorted()
            ReminderMode.INTERVAL -> {
                val start = intervalStart.toSecondOfDay() / 60
                val end = intervalEnd.toSecondOfDay() / 60
                val step = intervalMinutes.coerceAtLeast(MIN_INTERVAL_MINUTES)
                if (end < start) emptyList() else (start..end step step).map { LocalTime.of(it / 60, it % 60) }
            }
        }

    /** Le prochain rappel strictement après [now], un jour actif ; null si aucun n'est programmé. */
    fun nextAfter(now: LocalDateTime): LocalDateTime? {
        val slots = times
        if (!enabled || slots.isEmpty() || days.isEmpty()) return null
        return (0L..7L).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in days }
            .flatMap { day -> slots.asSequence().map { day.atTime(it) } }
            .firstOrNull { it.isAfter(now) }
    }

    /** Quand l'alarme sonne : faut-il vraiment déranger, vu la journée [today] et la dernière prise ? */
    fun shouldNotify(today: DayProgress, lastIntakeAt: LocalDateTime?, now: LocalDateTime): Boolean {
        if (quietOnceGoalReached && today.goalReached) return false
        if (skipAfterRecentIntake && lastIntakeAt != null && !lastIntakeAt.isAfter(now) &&
            Duration.between(lastIntakeAt, now) < RECENT_INTAKE
        ) {
            return false
        }
        return true
    }

    companion object {
        val DEFAULT_TIMES: List<LocalTime> = listOf(10, 12, 14, 16, 18).map { LocalTime.of(it, 0) }
        val INTERVAL_CHOICES = listOf(90, 120, 180)
        const val MIN_INTERVAL_MINUTES = 30
        val RECENT_INTAKE: Duration = Duration.ofMinutes(30)
    }
}
