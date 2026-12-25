package io.github.aurelbec.potiwotah.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime

enum class ReminderMode(val label: String) {
    INTERVAL("Intervalle"),
    CUSTOM("Heure"),
}

/** Le programme des rappels « Bois de l'eau » (spec § Onglet 3). */
data class ReminderSchedule(
    val enabled: Boolean = false,
    val mode: ReminderMode = ReminderMode.INTERVAL,
    val customTimes: List<LocalTime> = emptyList(),
    val intervalStart: LocalTime = LocalTime.of(10, 0),
    val intervalEnd: LocalTime = LocalTime.of(18, 0),
    val intervalMinutes: Int = 120,
    val days: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    /** Plus de rappel une fois l'objectif du jour atteint. */
    val quietOnceGoalReached: Boolean = true,
    /** Pas de rappel si une prise date de moins de [RECENT_INTAKE]. */
    val skipAfterRecentIntake: Boolean = false,
) {
    val times: List<LocalTime>
        get() = when (mode) {
            ReminderMode.CUSTOM -> customTimes.distinct().sorted()
            ReminderMode.INTERVAL -> {
                val start = intervalStart.toSecondOfDay() / 60
                val end = intervalEnd.toSecondOfDay() / 60
                val step = intervalMinutes.coerceAtLeast(MIN_INTERVAL_MINUTES)
                if (end < start) emptyList() else (start..end step step).map { LocalTime.of(it / 60, it % 60) }
            }
        }

    /** Le prochain rappel strictement après [now], un jour actif ; null si aucun n'est programmé. */
    fun nextAfter(now: ZonedDateTime): ZonedDateTime? {
        val slots = times
        if (!enabled || slots.isEmpty() || days.isEmpty()) return null
        return (0L..7L).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in days }
            .flatMap { day -> slots.asSequence().map { day.atTime(it).atZone(now.zone) } }
            // Comparer les instants : à l'heure d'hiver, une même heure locale passe deux fois.
            .firstOrNull { it.toInstant().isAfter(now.toInstant()) }
    }

    /**
     * L'instant où poser l'alarme. Android peut livrer une alarme en retard : un rappel [armed]
     * tout juste passé et toujours au programme reste dû, au lieu de céder sa place au suivant.
     */
    fun alarmAt(now: ZonedDateTime, armed: Instant?): Instant? {
        if (enabled && armed != null && !armed.isAfter(now.toInstant()) &&
            Duration.between(armed, now) < MAX_DELAY
        ) {
            val slot = armed.atZone(now.zone)
            if (slot.dayOfWeek in days && slot.toLocalTime() in times) return armed
        }
        return nextAfter(now)?.toInstant()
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
        val INTERVAL_CHOICES = listOf(90, 120, 180)
        const val MIN_INTERVAL_MINUTES = 30
        /** Android retarde une alarme inexacte d'une heure au plus, hors veille profonde. */
        val MAX_DELAY: Duration = Duration.ofMinutes(90)
        val RECENT_INTAKE: Duration = Duration.ofMinutes(30)
    }
}
