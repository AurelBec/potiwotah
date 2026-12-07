package io.github.aurelbec.potiwotah.domain

import java.time.LocalDateTime
import java.time.LocalTime

enum class ReminderMode { DEFAULT, CUSTOM }

/** Le programme des rappels « Bois de l'eau » (spec § Onglet 3). */
data class ReminderSchedule(
    val enabled: Boolean = false,
    val mode: ReminderMode = ReminderMode.DEFAULT,
    val customTimes: List<LocalTime> = emptyList(),
) {
    val times: List<LocalTime>
        get() = when (mode) {
            ReminderMode.DEFAULT -> DEFAULT_TIMES
            ReminderMode.CUSTOM -> customTimes.distinct().sorted()
        }

    /** Le prochain rappel strictement après [now], ou null si aucun n'est programmé. */
    fun nextAfter(now: LocalDateTime): LocalDateTime? {
        val slots = times
        if (!enabled || slots.isEmpty()) return null
        val today = now.toLocalDate()
        return slots.map { today.atTime(it) }.firstOrNull { it.isAfter(now) }
            ?: today.plusDays(1).atTime(slots.first())
    }

    companion object {
        val DEFAULT_TIMES: List<LocalTime> = listOf(10, 12, 14, 16, 18).map { LocalTime.of(it, 0) }
    }
}
