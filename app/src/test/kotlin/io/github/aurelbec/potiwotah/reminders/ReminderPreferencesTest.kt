package io.github.aurelbec.potiwotah.reminders

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import androidx.datastore.preferences.core.stringPreferencesKey
import io.github.aurelbec.potiwotah.domain.ReminderMode
import io.github.aurelbec.potiwotah.domain.ReminderSchedule
import io.github.aurelbec.potiwotah.reminders.Reminders.Companion.toSchedule
import io.github.aurelbec.potiwotah.reminders.Reminders.Companion.write
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ReminderPreferencesTest {
    private val saved = ReminderSchedule(
        enabled = true,
        customTimes = listOf(LocalTime.of(11, 25), LocalTime.of(16, 45)),
        intervalStart = LocalTime.of(9, 0),
        intervalEnd = LocalTime.of(19, 0),
        intervalMinutes = 90,
        days = setOf(DayOfWeek.TUESDAY),
        quietOnceGoalReached = false,
    )

    @Test
    fun `trois modes et un intervalle de deux heures par defaut`() {
        assertEquals(listOf(ReminderMode.INTERVAL, ReminderMode.CUSTOM, ReminderMode.INTAKE), ReminderMode.entries)
        assertEquals(listOf("Intervalle", "Heure", "Prise"), ReminderMode.entries.map { it.label })
        val schedule = emptyPreferences().toSchedule()
        assertFalse(schedule.enabled)
        assertEquals(ReminderMode.INTERVAL, schedule.mode)
        assertEquals(120, schedule.intervalMinutes)
        assertEquals(listOf(10, 12, 14, 16, 18).map { LocalTime.of(it, 0) }, schedule.times)
    }

    @Test
    fun `le mode fixe conserve ses horaires meme si un ancien intervalle etait memorise`() {
        val prefs = mutablePreferencesOf()
        prefs.write(saved)
        val key = stringPreferencesKey("mode")
        prefs[key] = "DEFAULT"
        val migrated = prefs.toSchedule()
        assertEquals(saved.copy(intervalStart = LocalTime.of(10, 0), intervalEnd = LocalTime.of(18, 0), intervalMinutes = 120), migrated)
        prefs.write(migrated)
        assertEquals("INTERVAL", prefs[key])
    }

    @Test
    fun `les heures et intervalles personnalises sont conserves`() {
        for (mode in ReminderMode.entries) {
            val prefs = mutablePreferencesOf()
            val schedule = saved.copy(mode = mode)
            prefs.write(schedule)
            assertEquals(schedule, prefs.toSchedule())
        }
    }
}
