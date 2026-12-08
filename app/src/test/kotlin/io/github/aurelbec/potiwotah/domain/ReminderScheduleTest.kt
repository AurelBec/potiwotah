package io.github.aurelbec.potiwotah.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderScheduleTest {
    private fun at(hour: Int, minute: Int = 0) = LocalDateTime.of(2026, 12, 7, hour, minute)

    @Test
    fun `desactives, aucun rappel n'est programme`() {
        assertNull(ReminderSchedule(enabled = false).nextAfter(at(9)))
    }

    @Test
    fun `mode par defaut, toutes les deux heures de 10h a 18h`() {
        val schedule = ReminderSchedule(enabled = true)
        assertEquals(at(10), schedule.nextAfter(at(9, 59)))
        assertEquals(at(12), schedule.nextAfter(at(10))) // strictement après
        assertEquals(at(18), schedule.nextAfter(at(17, 30)))
    }

    @Test
    fun `apres le dernier rappel, on passe au lendemain`() {
        val schedule = ReminderSchedule(enabled = true)
        assertEquals(at(10).plusDays(1), schedule.nextAfter(at(18)))
    }

    @Test
    fun `mode personnalise, horaires tries et dedoublonnes`() {
        val schedule = ReminderSchedule(
            enabled = true,
            mode = ReminderMode.CUSTOM,
            customTimes = listOf(LocalTime.of(15, 15), LocalTime.of(10, 30), LocalTime.of(15, 15)),
        )
        assertEquals(listOf(LocalTime.of(10, 30), LocalTime.of(15, 15)), schedule.times)
        assertEquals(at(15, 15), schedule.nextAfter(at(11)))
    }

    @Test
    fun `mode personnalise sans horaire, aucun rappel`() {
        assertNull(ReminderSchedule(enabled = true, mode = ReminderMode.CUSTOM).nextAfter(at(9)))
    }

    @Test
    fun `mode intervalle, de la premiere heure a la derniere incluse`() {
        val schedule = ReminderSchedule(
            enabled = true,
            mode = ReminderMode.INTERVAL,
            intervalStart = LocalTime.of(9, 0),
            intervalEnd = LocalTime.of(13, 0),
            intervalMinutes = 90,
        )
        assertEquals(listOf(LocalTime.of(9, 0), LocalTime.of(10, 30), LocalTime.of(12, 0)), schedule.times)
    }

    @Test
    fun `mode intervalle a l'envers, aucun rappel`() {
        val schedule = ReminderSchedule(
            enabled = true,
            mode = ReminderMode.INTERVAL,
            intervalStart = LocalTime.of(19, 0),
            intervalEnd = LocalTime.of(9, 0),
        )
        assertNull(schedule.nextAfter(at(8)))
    }

    @Test
    fun `les jours inactifs sont sautes`() {
        // Le 7 décembre 2026 est un lundi : sans lundi ni mardi, le prochain rappel est mercredi.
        val schedule = ReminderSchedule(enabled = true, days = DayOfWeek.entries.toSet() - DayOfWeek.MONDAY - DayOfWeek.TUESDAY)
        assertEquals(at(10).plusDays(2), schedule.nextAfter(at(9)))
    }

    @Test
    fun `aucun jour actif, aucun rappel`() {
        assertNull(ReminderSchedule(enabled = true, days = emptySet()).nextAfter(at(9)))
    }

    private val day = LocalDate.of(2026, 12, 7)

    @Test
    fun `silence une fois l'objectif atteint`() {
        val reached = DayProgress(day, 1500, 1500)
        assertFalse(ReminderSchedule(quietOnceGoalReached = true).shouldNotify(reached, null, at(16)))
        assertTrue(ReminderSchedule(quietOnceGoalReached = false).shouldNotify(reached, null, at(16)))
    }

    @Test
    fun `pas de rappel juste apres une prise, si demande`() {
        val progress = DayProgress(day, 500, 1500)
        val schedule = ReminderSchedule(skipAfterRecentIntake = true)
        assertFalse(schedule.shouldNotify(progress, at(15, 40), at(16)))
        assertTrue(schedule.shouldNotify(progress, at(15, 30), at(16))) // 30 min pile : on rappelle
        assertTrue(ReminderSchedule().shouldNotify(progress, at(15, 50), at(16)))
    }
}
