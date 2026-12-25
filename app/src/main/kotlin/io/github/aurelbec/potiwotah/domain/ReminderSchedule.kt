package io.github.aurelbec.potiwotah.domain

import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class ReminderMode(val label: String) {
    INTERVAL("Intervalle"),
    CUSTOM("Heure"),
    INTAKE("Prise"),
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
    /** Les horaires d'une journée sans prise. */
    val times: List<LocalTime> get() = timesAfter(null)

    /** Les horaires d'une journée, sachant sa dernière prise [intake] : en mode Prise, elle repousse la suite. */
    private fun timesAfter(intake: LocalTime?): List<LocalTime> {
        if (mode == ReminderMode.CUSTOM) return customTimes.distinct().sorted()
        val start = intervalStart.toSecondOfDay() / 60
        val end = intervalEnd.toSecondOfDay() / 60
        val step = intervalMinutes.coerceAtLeast(MIN_INTERVAL_MINUTES)
        val first = if (mode == ReminderMode.INTAKE && intake != null) {
            (intake.toSecondOfDay() / 60 + step).coerceAtLeast(start)
        } else {
            start
        }
        return (first..end step step).map { LocalTime.of(it / 60, it % 60) }
    }

    private fun timesOn(day: LocalDate, lastIntakeAt: LocalDateTime?): List<LocalTime> =
        timesAfter(lastIntakeAt?.takeIf { it.toLocalDate() == day }?.toLocalTime())

    /** Le prochain rappel strictement après [now], un jour actif ; null si aucun n'est programmé. */
    fun nextAfter(now: ZonedDateTime, lastIntakeAt: LocalDateTime?): ZonedDateTime? {
        if (!enabled) return null
        return (0L..7L).asSequence()
            .map { now.toLocalDate().plusDays(it) }
            .filter { it.dayOfWeek in days }
            .flatMap { day -> timesOn(day, lastIntakeAt).asSequence().map { day.atTime(it).atZone(now.zone) } }
            // Comparer les instants : à l'heure d'hiver, une même heure locale passe deux fois.
            .firstOrNull { it.toInstant().isAfter(now.toInstant()) }
    }

    /**
     * L'instant où poser l'alarme. Android peut livrer une alarme en retard : un rappel [armed]
     * tout juste passé et toujours au programme reste dû, au lieu de céder sa place au suivant.
     */
    fun alarmAt(now: ZonedDateTime, armed: Instant?, lastIntakeAt: LocalDateTime?): Instant? {
        if (enabled && armed != null && !armed.isAfter(now.toInstant()) &&
            Duration.between(armed, now) < MAX_DELAY
        ) {
            val slot = armed.atZone(now.zone)
            if (slot.dayOfWeek in days && slot.toLocalTime() in timesOn(slot.toLocalDate(), lastIntakeAt)) return armed
        }
        return nextAfter(now, lastIntakeAt)?.toInstant()
    }

    /** Quand l'alarme sonne : faut-il vraiment déranger, vu la journée [today] et la dernière prise ? */
    fun shouldNotify(today: DayProgress, lastIntakeAt: LocalDateTime?, now: LocalDateTime): Boolean {
        if (quietOnceGoalReached && today.goalReached) return false
        val quiet = when {
            // Même si l'alarme n'a pas pu être repoussée à temps. Les horaires sont à la minute près.
            mode == ReminderMode.INTAKE -> Duration.ofMinutes(intervalMinutes.toLong())
            skipAfterRecentIntake -> RECENT_INTAKE
            else -> return true
        }
        val last = lastIntakeAt?.truncatedTo(ChronoUnit.MINUTES) ?: return true
        return last.isAfter(now) || Duration.between(last, now) >= quiet
    }

    companion object {
        val INTERVAL_CHOICES = listOf(90, 120, 180)
        const val MIN_INTERVAL_MINUTES = 30
        /** Android retarde une alarme inexacte d'une heure au plus, hors veille profonde. */
        val MAX_DELAY: Duration = Duration.ofMinutes(90)
        val RECENT_INTAKE: Duration = Duration.ofMinutes(30)
    }
}
