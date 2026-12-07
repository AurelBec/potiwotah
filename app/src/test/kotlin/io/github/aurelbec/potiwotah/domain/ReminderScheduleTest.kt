package io.github.aurelbec.potiwotah.domain

import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
}
