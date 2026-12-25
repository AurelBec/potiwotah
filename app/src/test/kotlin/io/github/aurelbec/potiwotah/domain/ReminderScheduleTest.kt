package io.github.aurelbec.potiwotah.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderScheduleTest {
    private val paris = ZoneId.of("Europe/Paris")

    private fun ReminderSchedule.nextAfter(now: LocalDateTime, intake: LocalDateTime? = null) =
        nextAfter(now.atZone(paris), intake)?.toLocalDateTime()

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

    @Test
    fun `un rappel en retard reste du tant qu'il est au programme`() {
        val schedule = ReminderSchedule(enabled = true)
        val noon = at(12).atZone(paris).toInstant()
        fun alarm(schedule: ReminderSchedule, now: LocalDateTime, armed: Instant? = noon) =
            schedule.alarmAt(now.atZone(paris), armed, null)?.atZone(paris)?.toLocalDateTime()
        assertEquals(at(12), alarm(schedule, at(12, 10)))
        assertEquals(at(14), alarm(schedule, at(12, 10), armed = null)) // déjà sonné
        assertEquals(at(14), alarm(schedule, at(13, 30))) // trop vieux
        assertEquals(at(12), alarm(schedule, at(11))) // pas encore passé
        assertEquals(at(15), alarm(schedule.copy(mode = ReminderMode.CUSTOM, customTimes = listOf(LocalTime.of(15, 0))), at(12, 10)))
        assertNull(alarm(schedule.copy(enabled = false), at(12, 10)))
    }

    @Test
    fun `l'heure repetee du passage a l'hiver ne sonne qu'une fois`() {
        val schedule = ReminderSchedule(enabled = true, mode = ReminderMode.CUSTOM, customTimes = listOf(LocalTime.of(2, 30)))
        fun next(utc: String) = schedule.nextAfter(ZonedDateTime.ofInstant(Instant.parse(utc), paris), null)?.toInstant()
        assertEquals(Instant.parse("2027-10-31T00:30:00Z"), next("2027-10-31T00:10:00Z")) // 1er passage
        assertEquals(Instant.parse("2027-11-01T01:30:00Z"), next("2027-10-31T01:10:00Z")) // 2e passage
    }

    private val afterIntake = ReminderSchedule(enabled = true, mode = ReminderMode.INTAKE)

    @Test
    fun `mode prise, chaque prise repousse le rappel, puis il se repete`() {
        val intake = at(11, 50).plusSeconds(40)
        assertEquals(at(13, 50), afterIntake.nextAfter(at(11, 51), intake))
        assertEquals(at(15, 50), afterIntake.nextAfter(at(13, 50), intake))
        assertEquals(at(10).plusDays(1), afterIntake.nextAfter(at(17, 50), intake))
    }

    @Test
    fun `mode prise, les rappels restent dans la plage`() {
        assertEquals(at(10), afterIntake.nextAfter(at(8))) // rien bu aujourd'hui
        assertEquals(at(10), afterIntake.nextAfter(at(8), at(22).minusDays(1)))
        assertEquals(at(10), afterIntake.nextAfter(at(8), at(7))) // bu avant la plage
        assertEquals(at(18), afterIntake.nextAfter(at(16), at(16)))
        assertEquals(at(10).plusDays(1), afterIntake.nextAfter(at(16, 1), at(16, 1)))
        assertEquals(at(10).plusDays(1), afterIntake.nextAfter(at(23, 30), at(23, 30)))
    }

    @Test
    fun `mode prise, un rappel en retard ne survit pas a une nouvelle prise`() {
        val armed = at(12).atZone(paris).toInstant()
        fun alarm(intake: LocalDateTime) =
            afterIntake.alarmAt(at(12, 10).atZone(paris), armed, intake)?.atZone(paris)?.toLocalDateTime()
        assertEquals(at(12), alarm(at(10)))
        assertEquals(at(14, 5), alarm(at(12, 5)))
    }

    @Test
    fun `mode prise, silence tant que le delai n'est pas passe`() {
        val progress = DayProgress(day, 500, 1500)
        val intake = at(11, 50).plusSeconds(40)
        assertFalse(afterIntake.shouldNotify(progress, intake, at(13, 49)))
        assertTrue(afterIntake.shouldNotify(progress, intake, at(13, 50)))
        assertTrue(afterIntake.shouldNotify(progress, null, at(10)))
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
